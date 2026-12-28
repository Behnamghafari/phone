package ir.behnamghafari.phone

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

@Composable
fun CallReminderDialog(number: String, displayName: String, onDismiss: () -> Unit, onSchedule: (Long) -> Unit) {
    val context = LocalContext.current
    var dateInput by remember { mutableStateOf(jalaliDateInputFor(System.currentTimeMillis() + 86_400_000L)) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(uiText("یادآوری تماس")) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(uiText("برای تماس با $displayName یادآوری تنظیم کن."), fontSize = 13.sp, color = Color(0xFF777780))
            OutlinedButton(onClick = { onSchedule(System.currentTimeMillis() + 3600000L) }, modifier = Modifier.fillMaxWidth()) { Text(uiText("یک ساعت دیگر")) }
            OutlinedButton(onClick = {
                val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }
                onSchedule(c.timeInMillis)
            }, modifier = Modifier.fillMaxWidth()) { Text(uiText("فردا ساعت ۹ صبح")) }
            OutlinedTextField(
                value = dateInput,
                onValueChange = { dateInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(uiText("تاریخ شمسی")) },
                placeholder = { Text("۱۴۰۵/۱۰/۰۸") },
                singleLine = true
            )
            OutlinedButton(onClick = {
                val now = Calendar.getInstance()
                TimePickerDialog(context, { _, hour, minute ->
                    val chosen = parseJalaliDateTime(dateInput, hour, minute)
                    if (chosen != null && chosen > System.currentTimeMillis()) onSchedule(chosen)
                    else android.widget.Toast.makeText(context, uiText("تاریخ یا زمان معتبر نیست یا در گذشته است"), android.widget.Toast.LENGTH_SHORT).show()
                }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
            }, modifier = Modifier.fillMaxWidth()) { Text(uiText("انتخاب ساعت و ثبت یادآوری")) }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text(uiText("بستن")) } })
}

@Composable
fun CallReminderListDialog(reminders: List<CallReminder>, onDismiss: () -> Unit, onCancel: (Long) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(uiText("یادآوری‌های تماس")) }, text = {
        if (reminders.isEmpty()) Text(uiText("یادآوری فعالی نداری."), color = Color(0xFF85858E))
        else Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            reminders.sortedBy { it.triggerAt }.forEach { reminder ->
                Surface(color = Color(0xFFF5F7F6), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(reminder.displayName.ifBlank { reminder.number }, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(formatJalaliDateTime(reminder.triggerAt), color = Color(0xFF85858E), fontSize = 11.sp)
                        }
                        TextButton(onClick = { onCancel(reminder.id) }) { Text(uiText("لغو"), color = Color(0xFFD34B4B), fontSize = 12.sp) }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text(uiText("بستن")) } })
}
