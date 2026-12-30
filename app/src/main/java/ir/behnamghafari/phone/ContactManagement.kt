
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
    fun save(
        resolver: ContentResolver, contactId: Long?, name: String, numbers: List<String>, photoBytes: ByteArray?,
        emails: List<String>, company: String, jobTitle: String, address: String, note: String
    ) {
        require(name.isNotBlank()) { uiText("نام مخاطب خالی است") }
        val cleanNumbers = numbers.map(String::trim).filter(String::isNotBlank)
            .distinctBy(PhoneNumberMatcher::normalize)
        require(cleanNumbers.isNotEmpty()) { uiText("حداقل یک شماره لازم است") }
        val rawId = contactId?.let { findRawContactId(resolver, it) }
        if (contactId != null && rawId == null) error(uiText("این مخاطب قابل ویرایش نیست؛ احتمالاً متعلق به یک حساب فقط‌خواندنی است."))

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
        val detailTypes = listOf(
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
        )
        if (rawId != null) {
            detailTypes.forEach { mime ->
                operations += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                        arrayOf(rawId.toString(), mime)
                    ).build()
            }
        }
        val targetRawIdBackRef = rawId == null
        emails.map(String::trim).filter(String::isNotBlank).distinct().forEach { email ->
            val op = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email)
                .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
            operations += if (targetRawIdBackRef) op.withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0).build()
                else op.withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId).build()
        }
        if (company.isNotBlank() || jobTitle.isNotBlank()) {
            val op = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, company.trim())
                .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, jobTitle.trim())
                .withValue(ContactsContract.CommonDataKinds.Organization.TYPE, ContactsContract.CommonDataKinds.Organization.TYPE_WORK)
            operations += if (targetRawIdBackRef) op.withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0).build()
                else op.withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId).build()
        }
        if (address.isNotBlank()) {
            val op = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS, address.trim())
                .withValue(ContactsContract.CommonDataKinds.StructuredPostal.TYPE, ContactsContract.CommonDataKinds.StructuredPostal.TYPE_WORK)
            operations += if (targetRawIdBackRef) op.withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0).build()
                else op.withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId).build()
        }
        if (note.isNotBlank()) {
            val op = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Note.NOTE, note.trim())
            operations += if (targetRawIdBackRef) op.withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0).build()
                else op.withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId).build()
        }
        resolver.applyBatch(ContactsContract.AUTHORITY, operations)
    }

    fun delete(resolver: ContentResolver, contactId: Long) {
        resolver.delete(ContactsContract.RawContacts.CONTENT_URI,
            "${ContactsContract.RawContacts.CONTACT_ID}=?", arrayOf(contactId.toString()))
    }

    fun merge(resolver: ContentResolver, firstContactId: Long, secondContactId: Long) {
        require(firstContactId != secondContactId)
        val firstRaw = findRawContactId(resolver, firstContactId) ?: error(uiText("مخاطب اول قابل ادغام نیست"))
        val secondRaw = findRawContactId(resolver, secondContactId) ?: error(uiText("مخاطب دوم قابل ادغام نیست"))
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
fun ContactEditorDialog(contact: PhoneContact?, onDismiss: () -> Unit, onSave: (String, List<String>, String?, List<String>, String, String, String, String, List<String>) -> Unit) {
    var name by remember(contact?.id) { mutableStateOf(contact?.name.orEmpty()) }
    var phones by remember(contact?.id) { mutableStateOf(contact?.numbers?.joinToString("\n").orEmpty()) }
    var photoUri by remember(contact?.id) { mutableStateOf(contact?.photoUri) }
    var emails by remember(contact?.id) { mutableStateOf(contact?.emails?.joinToString("\n").orEmpty()) }
    var company by remember(contact?.id) { mutableStateOf(contact?.company.orEmpty()) }
    var jobTitle by remember(contact?.id) { mutableStateOf(contact?.jobTitle.orEmpty()) }
    var address by remember(contact?.id) { mutableStateOf(contact?.address.orEmpty()) }
    var note by remember(contact?.id) { mutableStateOf(contact?.note.orEmpty()) }
    var categories by remember(contact?.id) { mutableStateOf(contact?.categories?.joinToString(", ").orEmpty()) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }
    val parsedNumbers = remember(phones) {
        phones.split('\n', ',', ';').map(String::trim).filter(String::isNotBlank)
            .distinctBy(PhoneNumberMatcher::normalize)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (contact == null) uiText("مخاطب جدید") else uiText("ویرایش مخاطب")) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("نام مخاطب")) })
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(phones, { phones = it }, Modifier.fillMaxWidth().heightIn(min = 105.dp),
                    label = { Text(uiText("شماره‌ها")) }, placeholder = { Text(uiText("هر شماره در یک خط")) }, minLines = 3)
                Spacer(Modifier.height(8.dp))
                Spacer(Modifier.height(14.dp))
                Text(uiText("اطلاعات تکمیلی"), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(emails, { emails = it }, Modifier.fillMaxWidth(), label = { Text(uiText("ایمیل‌ها")) }, placeholder = { Text(uiText("هر ایمیل در یک خط")) }, minLines = 2)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(company, { company = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("شرکت")) })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(jobTitle, { jobTitle = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("عنوان شغلی")) })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text(uiText("آدرس")) }, minLines = 2)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text(uiText("یادداشت شخصی")) }, minLines = 3)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(categories, { categories = it }, Modifier.fillMaxWidth(), label = { Text(uiText("دسته‌بندی‌ها")) }, placeholder = { Text(uiText("مثلاً خانواده، دوستان، همکاران")) })
                Spacer(Modifier.height(4.dp))
                Text(uiText("چند برچسب را با ویرگول جدا کن."), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { imagePicker.launch("image/*") }) {
                    Text(if (photoUri == null) uiText("انتخاب عکس از گالری") else uiText("تغییر عکس انتخاب‌شده"))
                }
                if (photoUri != null) Text(uiText("عکس برای ذخیره انتخاب شده است."), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && parsedNumbers.isNotEmpty(),
                onClick = { onSave(name.trim(), parsedNumbers, photoUri, emails.split('\n').map(String::trim).filter(String::isNotBlank), company, jobTitle, address, note, categories.split(',', '،').map(String::trim).filter(String::isNotBlank).distinct()) }) { Text(uiText("ذخیره")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(uiText("انصراف")) } }
    )
}

@Composable
fun DuplicateContactsDialog(pairs: List<DuplicateContactPair>, onDismiss: () -> Unit, onMerge: (Long, Long) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(uiText("مخاطبین تکراری")) },
        text = {
            if (pairs.isEmpty()) Text(uiText("مخاطب تکراری با شماره یکسان پیدا نشد."))
            else Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(uiText("موارد زیر شماره مشترک دارند. فقط با تأیید تو ادغام می‌شوند."), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                pairs.forEach { pair ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(pair.first.name + "  +  " + pair.second.name, style = MaterialTheme.typography.titleSmall)
                            Text(pair.sharedNumber, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { onMerge(pair.first.id, pair.second.id) }) { Text(uiText("ادغام این دو مخاطب")) }
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(uiText("بستن")) } }
    )
}
