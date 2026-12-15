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
    val isFavorite: Boolean = false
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
    fun readContacts(resolver: ContentResolver, favoriteIds: Set<Long> = emptySet()): List<PhoneContact> = runCatching {
        data class ContactParts(val id: Long, val name: String, val number: String, val photo: String?)
        val rows = mutableListOf<ContactParts>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
        )
        resolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC")?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val name = cursor.getString(1).orEmpty().ifBlank { "بدون نام" }
                val number = cursor.getString(2).orEmpty()
                if (number.isNotBlank()) rows += ContactParts(id, name, number, cursor.getString(3))
            }
        }
        rows.groupBy { it.id }.map { (_, items) ->
            val first = items.first()
            val numbers = items.map { it.number }.distinctBy { PhoneNumberMatcher.normalize(it) }
            PhoneContact(first.id, first.name, numbers.first(), numbers, first.photo, favoriteIds.contains(first.id))
        }
    }.getOrDefault(emptyList())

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
                val dateLabel = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale("fa")).format(Date(dateMillis))
                val durationSeconds = cursor.getLong(5)
                result += RecentCall(id, name, number, type, typeLabel, dateMillis, dateLabel, durationSeconds)
            }
        }
        result
    }.getOrDefault(emptyList())
}

object PhoneNumberMatcher {
    fun normalize(value: String): String = buildString {
        value.forEach { char ->
            when (char) {
                in '۰'..'۹' -> append(('0'.code + (char - '۰')).toChar())
                in '٠'..'٩' -> append(('0'.code + (char - '٠')).toChar())
                else -> if (char.isDigit()) append(char)
            }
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
