
package ir.behnamghafari.phone

import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class DuplicateContactPair(
    val first: PhoneContact,
    val second: PhoneContact,
    val sharedNumber: String
)

fun duplicateContactPairs(contacts: List<PhoneContact>): List<DuplicateContactPair> {
    val byNumber = contacts.flatMap { contact ->
        contact.numbers.mapNotNull { number ->
            PhoneNumberMatcher.normalize(number).takeIf { it.isNotBlank() }?.let { it to Pair(contact, number) }
        }
    }.groupBy({ it.first }, { it.second })
    val seen = mutableSetOf<Pair<Long, Long>>()
    val result = mutableListOf<DuplicateContactPair>()
    byNumber.values.forEach { entries ->
        for (i in entries.indices) {
            for (j in i + 1 until entries.size) {
                val first = entries[i].first
                val second = entries[j].first
                if (first.id == second.id) continue
                val key = minOf(first.id, second.id) to maxOf(first.id, second.id)
                if (seen.add(key)) result += DuplicateContactPair(first, second, entries[i].second)
            }
        }
    }
    return result
}

object ContactWriter {
    fun save(resolver: ContentResolver, contactId: Long?, name: String, numbers: List<String>, photoBytes: ByteArray?) {
        require(name.isNotBlank()) { "نام مخاطب خالی است" }
        val cleanNumbers = numbers.map(String::trim).filter(String::isNotBlank)
            .distinctBy(PhoneNumberMatcher::normalize)
        require(cleanNumbers.isNotEmpty()) { "حداقل یک شماره لازم است" }
        val rawId = contactId?.let { findRawContactId(resolver, it) }
        if (contactId != null && rawId == null) error("این مخاطب قابل ویرایش نیست؛ احتمالاً متعلق به یک حساب فقط‌خواندنی است.")

        val operations = ArrayList<ContentProviderOperation>()
        if (rawId == null) {
            operations += ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build()
            operations += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name.trim())
                .build()
            cleanNumbers.forEach { phone ->
                operations += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build()
            }
            if (photoBytes != null) {
                operations += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Photo.PHOTO, photoBytes)
                    .build()
            }
        } else {
            val nameSelection = "${ContactsContract.Data.RAW_CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?"
            val nameArgs = arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
            val hasNameRow = resolver.query(ContactsContract.Data.CONTENT_URI, arrayOf(ContactsContract.Data._ID),
                nameSelection, nameArgs, null)?.use { it.moveToFirst() } == true
            if (hasNameRow) {
                operations += ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection(nameSelection, nameArgs)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name.trim())
                    .build()
            } else {
                operations += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name.trim())
                    .build()
            }
            operations += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                .withSelection(nameSelection, arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE))
                .build()
            cleanNumbers.forEach { phone ->
                operations += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build()
            }
            if (photoBytes != null) {
                operations += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection(nameSelection, arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE))
                    .build()
                operations += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Photo.PHOTO, photoBytes)
                    .build()
            }
        }
        resolver.applyBatch(ContactsContract.AUTHORITY, operations)
    }

    fun delete(resolver: ContentResolver, contactId: Long) {
        resolver.delete(ContactsContract.RawContacts.CONTENT_URI,
            "${ContactsContract.RawContacts.CONTACT_ID}=?", arrayOf(contactId.toString()))
    }

    fun merge(resolver: ContentResolver, firstContactId: Long, secondContactId: Long) {
        require(firstContactId != secondContactId)
        val firstRaw = findRawContactId(resolver, firstContactId) ?: error("مخاطب اول قابل ادغام نیست")
        val secondRaw = findRawContactId(resolver, secondContactId) ?: error("مخاطب دوم قابل ادغام نیست")
        val operation = ContentProviderOperation.newInsert(ContactsContract.AggregationExceptions.CONTENT_URI)
            .withValue(ContactsContract.AggregationExceptions.TYPE, ContactsContract.AggregationExceptions.TYPE_KEEP_TOGETHER)
            .withValue(ContactsContract.AggregationExceptions.RAW_CONTACT_ID1, firstRaw)
            .withValue(ContactsContract.AggregationExceptions.RAW_CONTACT_ID2, secondRaw)
            .build()
        resolver.applyBatch(ContactsContract.AUTHORITY, arrayListOf(operation))
    }

    private fun findRawContactId(resolver: ContentResolver, contactId: Long): Long? {
        resolver.query(ContactsContract.RawContacts.CONTENT_URI, arrayOf(ContactsContract.RawContacts._ID),
            "${ContactsContract.RawContacts.CONTACT_ID}=? AND ${ContactsContract.RawContacts.DELETED}=0",
            arrayOf(contactId.toString()), ContactsContract.RawContacts._ID + " ASC")?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getLong(0)
        }
        return null
    }
}

@Composable
fun ContactEditorDialog(contact: PhoneContact?, onDismiss: () -> Unit, onSave: (String, List<String>, String?) -> Unit) {
    var name by remember(contact?.id) { mutableStateOf(contact?.name.orEmpty()) }
    var phones by remember(contact?.id) { mutableStateOf(contact?.numbers?.joinToString("\n").orEmpty()) }
    var photoUri by remember(contact?.id) { mutableStateOf(contact?.photoUri) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }
    val parsedNumbers = remember(phones) {
        phones.split('\n', ',', ';').map(String::trim).filter(String::isNotBlank)
            .distinctBy(PhoneNumberMatcher::normalize)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (contact == null) "مخاطب جدید" else "ویرایش مخاطب") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("نام مخاطب") })
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(phones, { phones = it }, Modifier.fillMaxWidth().heightIn(min = 105.dp),
                    label = { Text("شماره‌ها") }, placeholder = { Text("هر شماره در یک خط") }, minLines = 3)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { imagePicker.launch("image/*") }) {
                    Text(if (photoUri == null) "انتخاب عکس از گالری" else "تغییر عکس انتخاب‌شده")
                }
                if (photoUri != null) Text("عکس برای ذخیره انتخاب شده است.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && parsedNumbers.isNotEmpty(),
                onClick = { onSave(name.trim(), parsedNumbers, photoUri) }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun DuplicateContactsDialog(pairs: List<DuplicateContactPair>, onDismiss: () -> Unit, onMerge: (Long, Long) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مخاطبین تکراری") },
        text = {
            if (pairs.isEmpty()) Text("مخاطب تکراری با شماره یکسان پیدا نشد.")
            else Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text("موارد زیر شماره مشترک دارند. فقط با تأیید تو ادغام می‌شوند.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                pairs.forEach { pair ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(pair.first.name + "  +  " + pair.second.name, style = MaterialTheme.typography.titleSmall)
                            Text(pair.sharedNumber, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { onMerge(pair.first.id, pair.second.id) }) { Text("ادغام این دو مخاطب") }
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}
