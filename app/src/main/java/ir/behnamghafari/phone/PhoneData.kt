package ir.behnamghafari.phone

import android.content.ContentResolver
import android.provider.CallLog
import android.provider.ContactsContract
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PhoneContact(
    val id: Long,
    val name: String,
    val number: String,
    val numbers: List<String> = listOf(number),
    val photoUri: String? = null,
    val isFavorite: Boolean = false,
    val emails: List<String> = emptyList(),
    val company: String = "",
    val jobTitle: String = "",
    val address: String = "",
    val note: String = "",
    val categories: List<String> = emptyList()
)
data class RecentCall(
    val id: Long,
    val name: String?,
    val number: String,
    val type: Int,
    val typeLabel: String,
    val dateMillis: Long,
    val dateLabel: String,
    val durationSeconds: Long
)
data class PhoneData(
    val contacts: List<PhoneContact> = emptyList(),
    val calls: List<RecentCall> = emptyList(),
    val canReadContacts: Boolean = false,
    val canReadCalls: Boolean = false
)

object PhoneDataReader {
    fun readContacts(resolver: ContentResolver, favoriteIds: Set<Long> = emptySet(), categoryMap: Map<Long, Set<String>> = emptyMap()): List<PhoneContact> = runCatching {
        data class ContactBase(val id: Long, val name: String, val photo: String?)
        val base = mutableListOf<ContactBase>()
        resolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME, ContactsContract.Contacts.PHOTO_THUMBNAIL_URI),
            null, null,
            ContactsContract.Contacts.DISPLAY_NAME + " COLLATE LOCALIZED ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val name = cursor.getString(1).orEmpty().ifBlank { "بدون نام" }
                base += ContactBase(id, name, cursor.getString(2))
            }
        }
        val numbersById = mutableMapOf<Long, MutableList<String>>()
        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val number = cursor.getString(1).orEmpty()
                if (number.isNotBlank()) numbersById.getOrPut(id) { mutableListOf() }.add(number)
            }
        }
        val detailsById = readContactDetails(resolver)
        base.map { contact ->
            val numbers = numbersById[contact.id].orEmpty().distinctBy { PhoneNumberMatcher.normalize(it) }
            val details = detailsById[contact.id] ?: ContactDetails()
            PhoneContact(
                contact.id, contact.name, numbers.firstOrNull().orEmpty(), numbers, contact.photo,
                favoriteIds.contains(contact.id), details.emails, details.company, details.jobTitle,
                details.address, details.note, categoryMap[contact.id].orEmpty().toList()
            )
        }
    }.getOrDefault(emptyList())

    private data class ContactDetails(
        val emails: List<String> = emptyList(),
        val company: String = "",
        val jobTitle: String = "",
        val address: String = "",
        val note: String = ""
    )

    private fun readContactDetails(resolver: ContentResolver): Map<Long, ContactDetails> {
        val result = mutableMapOf<Long, ContactDetails>()
        val emails = mutableMapOf<Long, MutableList<String>>()
        val mutableDetails = mutableMapOf<Long, MutableList<String>>()
        val mimeTypes = arrayOf(
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
        )
        val placeholders = mimeTypes.joinToString(",") { "?" }
        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.MIMETYPE,
            ContactsContract.Data.DATA1,
            ContactsContract.Data.DATA4
        )
        resolver.query(
            ContactsContract.Data.CONTENT_URI,
            projection,
            "${ContactsContract.Data.MIMETYPE} IN ($placeholders)",
            mimeTypes,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val mime = cursor.getString(1)
                val first = cursor.getString(2).orEmpty()
                val fourth = cursor.getString(3).orEmpty()
                val values = mutableDetails.getOrPut(id) { mutableListOf("", "", "", "") }
                when (mime) {
                    ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE ->
                        if (first.isNotBlank()) emails.getOrPut(id) { mutableListOf() }.add(first)
                    ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                        if (values[0].isBlank()) values[0] = first
                        if (values[1].isBlank()) values[1] = fourth
                    }
                    ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE ->
                        if (values[2].isBlank()) values[2] = first
                    ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE ->
                        if (values[3].isBlank()) values[3] = first
                }
            }
        }
        (mutableDetails.keys + emails.keys).forEach { id ->
            val values = mutableDetails[id] ?: mutableListOf("", "", "", "")
            result[id] = ContactDetails(
                emails[id].orEmpty().distinct(), values[0], values[1], values[2], values[3]
            )
        }
        return result
    }

    fun readCalls(resolver: ContentResolver): List<RecentCall> = runCatching {
        val result = mutableListOf<RecentCall>()
        val projection = arrayOf(
            CallLog.Calls._ID, CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION
        )
        resolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, CallLog.Calls.DATE + " DESC")?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val name = cursor.getString(1)?.takeIf { it.isNotBlank() }
                val number = cursor.getString(2).orEmpty()
                val type = cursor.getInt(3)
                val typeLabel = when (type) {
                    CallLog.Calls.INCOMING_TYPE -> "ورودی"
                    CallLog.Calls.OUTGOING_TYPE -> "خروجی"
                    CallLog.Calls.MISSED_TYPE -> "از دست‌رفته"
                    CallLog.Calls.REJECTED_TYPE -> "ردشده"
                    CallLog.Calls.BLOCKED_TYPE -> "مسدودشده"
                    else -> "تماس"
                }
                val dateMillis = cursor.getLong(4)
                val dateLabel = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.getDefault()).format(Date(dateMillis))
                val durationSeconds = cursor.getLong(5)
                result += RecentCall(id, name, number, type, typeLabel, dateMillis, dateLabel, durationSeconds)
            }
        }
        result
    }.getOrDefault(emptyList())
}

object ContactSearch {
    fun matches(contact: PhoneContact, query: String): Boolean {
        val normalizedQuery = query.trim()
            .replace(Regex("^0098[\\s-]*"), "0")
            .replace(Regex("^\\+?98[\\s-]*"), "0")
        val terms = normalizedQuery.split(Regex("\\s+")).filter(String::isNotBlank)
        if (terms.isEmpty()) return true
        val fields = buildList {
            add(contact.name)
            addAll(contact.numbers)
            add(contact.number)
            addAll(contact.emails)
            add(contact.company)
            add(contact.jobTitle)
            add(contact.address)
            add(contact.note)
            addAll(contact.categories)
        }.filter(String::isNotBlank)
        return terms.all { term ->
            val normalizedTerm = PhoneNumberMatcher.normalize(term)
            fields.any { field ->
                field.contains(term, ignoreCase = true) ||
                    (normalizedTerm.isNotEmpty() &&
                        PhoneNumberMatcher.normalize(field).contains(normalizedTerm))
            }
        }
    }
}

object PhoneNumberMatcher {
    fun normalize(value: String): String {
        val digits = buildString {
            value.forEach { char ->
                when (char) {
                    in '۰'..'۹' -> append(('0'.code + (char - '۰')).toChar())
                    in '٠'..'٩' -> append(('0'.code + (char - '٠')).toChar())
                    else -> if (char.isDigit()) append(char)
                }
            }
        }
        // Normalize Iranian international notation (+98 / 0098) to the
        // same national form used by many Android call logs (0...).
        return when {
            digits.startsWith("0098") && digits.length == 14 -> "0" + digits.drop(4)
            digits.startsWith("98") && digits.length == 12 -> "0" + digits.drop(2)
            else -> digits
        }
    }

    fun matches(name: String, number: String, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        val normalizedQuery = normalize(q)
        return name.contains(q, ignoreCase = true) ||
            (normalizedQuery.isNotEmpty() && normalize(number).contains(normalizedQuery)) ||
            number.contains(q, ignoreCase = true)
    }
}
