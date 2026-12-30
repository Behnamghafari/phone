package ir.behnamghafari.phone

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.json.JSONObject

/**
 * Notes stay private to this app and are keyed by stable Android contact/call-log IDs.
 * They are deliberately separate from ContactsContract's shared contact note field.
 */
object CallNotesStore {
    private const val PREFS = "phone_private_notes"
    private const val CONTACT_NOTES = "contact_notes"
    private const val CALL_NOTES = "call_notes"

    fun readContactNotes(context: Context): Map<Long, String> = read(context, CONTACT_NOTES)
    fun readCallNotes(context: Context): Map<Long, String> = read(context, CALL_NOTES)

    fun writeContactNote(context: Context, contactId: Long, note: String) =
        write(context, CONTACT_NOTES, contactId, note)

    fun writeCallNote(context: Context, callId: Long, note: String) =
        write(context, CALL_NOTES, callId, note)

    fun deleteContactNote(context: Context, contactId: Long) =
        write(context, CONTACT_NOTES, contactId, "")

    fun mergeContactNotes(context: Context, keepId: Long, mergeId: Long) {
        val notes = readContactNotes(context)
        val kept = notes[keepId].orEmpty().trim()
        val merged = notes[mergeId].orEmpty().trim()
        val combined = when {
            kept.isBlank() -> merged
            merged.isBlank() || kept == merged -> kept
            else -> "$kept\\n\\n$merged"
        }
        writeContactNote(context, keepId, combined)
        deleteContactNote(context, mergeId)
    }

    private fun read(context: Context, key: String): Map<Long, String> {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null)
            ?: return emptyMap()
        return runCatching {
            val objectValue = JSONObject(json)
            buildMap {
                val keys = objectValue.keys()
                while (keys.hasNext()) {
                    val rawKey = keys.next()
                    val id = rawKey.toLongOrNull() ?: continue
                    val value = objectValue.optString(rawKey).trim()
                    if (value.isNotEmpty()) put(id, value)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun write(context: Context, key: String, id: Long, note: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = runCatching {
            JSONObject(prefs.getString(key, null).orEmpty().ifBlank { "{}" })
        }.getOrDefault(JSONObject())
        val clean = note.trim()
        if (clean.isBlank()) current.remove(id.toString())
        else current.put(id.toString(), clean)
        prefs.edit().putString(key, current.toString()).apply()
    }
}

data class PhoneNoteTarget(
    val isContact: Boolean,
    val id: Long,
    val title: String,
    val initialText: String
)

@Composable
fun PhoneNoteDialog(
    title: String,
    subtitle: String,
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by androidx.compose.runtime.remember(subtitle, initialText) {
        androidx.compose.runtime.mutableStateOf(initialText)
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text(title) },
        text = {
            androidx.compose.foundation.layout.Column {
                androidx.compose.material3.Text(
                    subtitle,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    placeholder = { androidx.compose.material3.Text(uiText("یادداشتت را اینجا بنویس…")) }
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onSave(text) }) {
                androidx.compose.material3.Text(uiText("ذخیره"))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                androidx.compose.material3.Text(uiText("انصراف"))
            }
        }
    )
}
