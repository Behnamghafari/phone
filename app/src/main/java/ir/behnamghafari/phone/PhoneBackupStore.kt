package ir.behnamghafari.phone

import android.content.Context
import android.net.Uri
import android.provider.CallLog
import org.json.JSONArray
import org.json.JSONObject

/**
 * Portable backup of app-owned data. Android contacts themselves remain in the
 * system Contacts provider; references are restored by normalized phone number.
 */
object PhoneBackupStore {
    private const val FORMAT = "phone-app-backup"
    private const val VERSION = 1

    fun export(context: Context, data: PhoneData): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", System.currentTimeMillis())

        val local = context.getSharedPreferences("phone_local", Context.MODE_PRIVATE)
        val favorites = JSONArray()
        data.contacts.filter { it.isFavorite }.forEach { contact ->
            favorites.put(JSONObject().put("numbers", JSONArray(contact.numbers.map(PhoneNumberMatcher::normalize).filter(String::isNotBlank).distinct()))
                .put("name", contact.name))
        }
        root.put("favorites", favorites)

        val categories = JSONArray()
        data.contacts.filter { it.categories.isNotEmpty() }.forEach { contact ->
            categories.put(JSONObject()
                .put("numbers", JSONArray(contact.numbers.map(PhoneNumberMatcher::normalize).filter(String::isNotBlank).distinct()))
                .put("values", JSONArray(contact.categories)))
        }
        root.put("categories", categories)
        root.put("spamNumbers", stringSet(local.getStringSet("reported_spam_numbers", emptySet())))
        root.put("blockedNumbers", stringSet(context.getSharedPreferences("phone_blocking", Context.MODE_PRIVATE)
            .getStringSet("blocked_numbers", emptySet())))

        val reminders = JSONArray()
        CallReminderStore.read(context).forEach {
            reminders.put(JSONObject().put("number", it.number).put("name", it.displayName).put("at", it.triggerAt))
        }
        root.put("reminders", reminders)

        val privateNotes = context.getSharedPreferences("phone_private_notes", Context.MODE_PRIVATE)
        val contactNotes = JSONArray()
        data.contacts.forEach { contact ->
            val note = privateNotes.getString("contact_notes", null)?.let { raw ->
                runCatching { JSONObject(raw).optString(contact.id.toString()) }.getOrNull()
            }.orEmpty()
            if (note.isNotBlank()) contactNotes.put(JSONObject()
                .put("numbers", JSONArray(contact.numbers.map(PhoneNumberMatcher::normalize).filter(String::isNotBlank).distinct()))
                .put("note", note))
        }
        root.put("contactNotes", contactNotes)

        val callNotesObject = runCatching {
            JSONObject(privateNotes.getString("call_notes", null).orEmpty().ifBlank { "{}" })
        }.getOrDefault(JSONObject())
        val callNotes = JSONArray()
        data.calls.forEach { call ->
            val note = callNotesObject.optString(call.id.toString())
            if (note.isNotBlank()) callNotes.put(JSONObject()
                .put("number", PhoneNumberMatcher.normalize(call.number))
                .put("date", call.dateMillis)
                .put("type", call.type)
                .put("note", note))
        }
        root.put("callNotes", callNotes)
        return root.toString(2)
    }

    fun restore(context: Context, raw: String, currentData: PhoneData): RestoreSummary {
        val root = JSONObject(raw)
        require(root.optString("format") == FORMAT) { "این فایل پشتیبان برنامه تلفن نیست." }
        require(root.optInt("version", -1) == VERSION) { "نسخه فایل پشتیبان پشتیبانی نمی‌شود." }

        val prefs = context.getSharedPreferences("phone_local", Context.MODE_PRIVATE)
        val blockingPrefs = context.getSharedPreferences("phone_blocking", Context.MODE_PRIVATE)
        val notesPrefs = context.getSharedPreferences("phone_private_notes", Context.MODE_PRIVATE)

        val favoriteIds = mutableSetOf<Long>()
        val categoryMap = mutableMapOf<Long, MutableSet<String>>()
        val contactNoteMap = mutableMapOf<String, String>()
        val currentByNumber = currentData.contacts.flatMap { contact ->
            contact.numbers.map { PhoneNumberMatcher.normalize(it) to contact }
        }.filter { it.first.isNotBlank() }.groupBy({ it.first }, { it.second })

        val favorites = root.optJSONArray("favorites") ?: JSONArray()
        for (i in 0 until favorites.length()) {
            val item = favorites.optJSONObject(i) ?: continue
            matchingContacts(item.optJSONArray("numbers"), currentByNumber).forEach { favoriteIds.add(it.id) }
        }
        val categories = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until categories.length()) {
            val item = categories.optJSONObject(i) ?: continue
            val values = item.optJSONArray("values") ?: JSONArray()
            val tags = (0 until values.length()).mapNotNull { values.optString(it).takeIf(String::isNotBlank) }.toSet()
            matchingContacts(item.optJSONArray("numbers"), currentByNumber).forEach { categoryMap.getOrPut(it.id) { mutableSetOf() }.addAll(tags) }
        }
        val contactNotes = root.optJSONArray("contactNotes") ?: JSONArray()
        for (i in 0 until contactNotes.length()) {
            val item = contactNotes.optJSONObject(i) ?: continue
            val note = item.optString("note").trim()
            if (note.isNotBlank()) matchingContacts(item.optJSONArray("numbers"), currentByNumber).forEach {
                contactNoteMap[it.id.toString()] = note
            }
        }

        val localEditor = prefs.edit().putStringSet("favorite_contact_ids", favoriteIds.map(Long::toString).toSet())
            .putStringSet("reported_spam_numbers", readStringSet(root.optJSONArray("spamNumbers")))
        prefs.all.keys.filter { it.startsWith("contact_categories_") }.forEach(localEditor::remove)
        categoryMap.forEach { (id, tags) -> localEditor.putStringSet("contact_categories_$id", tags) }
        check(localEditor.commit()) { "ذخیره تنظیمات انجام نشد." }

        val blocked = readStringSet(root.optJSONArray("blockedNumbers"))
        check(blockingPrefs.edit().putStringSet("blocked_numbers", blocked).commit()) { "ذخیره فهرست مسدودها انجام نشد." }

        val oldReminders = CallReminderStore.read(context)
        oldReminders.forEach { CallReminderStore.cancel(context, it.id) }
        val reminders = root.optJSONArray("reminders") ?: JSONArray()
        var restoredReminders = 0
        for (i in 0 until reminders.length()) {
            val item = reminders.optJSONObject(i) ?: continue
            val number = item.optString("number")
            val at = item.optLong("at")
            if (number.isNotBlank() && at > System.currentTimeMillis()) {
                CallReminderStore.schedule(context, number, item.optString("name"), at)
                restoredReminders++
            }
        }

        val oldCallNotes = runCatching { JSONObject(notesPrefs.getString("call_notes", null).orEmpty().ifBlank { "{}" }) }.getOrDefault(JSONObject())
        val restoredCallNotes = JSONObject()
        val callNotes = root.optJSONArray("callNotes") ?: JSONArray()
        var callNotesCount = 0
        for (i in 0 until callNotes.length()) {
            val item = callNotes.optJSONObject(i) ?: continue
            val number = item.optString("number")
            val date = item.optLong("date")
            val type = item.optInt("type", -1)
            val match = currentData.calls.minByOrNull { call ->
                if (PhoneNumberMatcher.normalize(call.number) == number && call.type == type) kotlin.math.abs(call.dateMillis - date) else Long.MAX_VALUE
            }?.takeIf { PhoneNumberMatcher.normalize(it.number) == number && it.type == type && kotlin.math.abs(it.dateMillis - date) <= 60_000L }
            if (match != null) {
                restoredCallNotes.put(match.id.toString(), item.optString("note"))
                callNotesCount++
            }
        }
        val contactsJson = JSONObject()
        contactNoteMap.forEach { (id, note) -> contactsJson.put(id, note) }
        check(notesPrefs.edit().putString("contact_notes", contactsJson.toString())
            .putString("call_notes", restoredCallNotes.toString()).commit()) { "ذخیره یادداشت‌ها انجام نشد." }

        return RestoreSummary(favoriteIds.size, categoryMap.size, blocked.size, remindersCount = restoredReminders,
            contactNotes = contactNoteMap.size, callNotes = callNotesCount)
    }

    private fun matchingContacts(numbers: JSONArray?, byNumber: Map<String, List<PhoneContact>>): List<PhoneContact> {
        if (numbers == null) return emptyList()
        return (0 until numbers.length()).flatMap { byNumber[numbers.optString(it)].orEmpty() }.distinctBy { it.id }
    }

    private fun stringSet(values: Set<String>) = JSONArray(values.sorted())
    private fun readStringSet(values: JSONArray?): Set<String> =
        if (values == null) emptySet() else (0 until values.length()).map { PhoneNumberMatcher.normalize(values.optString(it)) }
            .filter(String::isNotBlank).toSet()
}

data class RestoreSummary(
    val favorites: Int,
    val categories: Int,
    val blocked: Int,
    val remindersCount: Int,
    val contactNotes: Int,
    val callNotes: Int
)
