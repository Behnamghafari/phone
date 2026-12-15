package ir.behnamghafari.phone

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CallReminderDialog(number: String, displayName: String, onDismiss: () -> Unit, onSchedule: (Long) -> Unit) {
    val context = LocalContext.current
    AlertDialog(onDismissRequest = onDismiss, title = { Text(uiText("یادآوری تماس")) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(uiText("برای تماس با $displayName یادآوری تنظیم کن."), fontSize = 13.sp, color = Color(0xFF777780))
            OutlinedButton(onClick = { onSchedule(System.currentTimeMillis() + 3600000L) }, modifier = Modifier.fillMaxWidth()) { Text(uiText("یک ساعت دیگر")) }
            OutlinedButton(onClick = {
                val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }
                onSchedule(c.timeInMillis)
            }, modifier = Modifier.fillMaxWidth()) { Text(uiText("فردا ساعت ۹ صبح")) }
            OutlinedButton(onClick = {
                val now = Calendar.getInstance()
                DatePickerDialog(context, { _, year, month, day ->
                    val chosen = Calendar.getInstance().apply { set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, day) }
                    TimePickerDialog(context, { _, hour, minute ->
                        chosen.set(Calendar.HOUR_OF_DAY, hour); chosen.set(Calendar.MINUTE, minute); chosen.set(Calendar.SECOND, 0)
                        if (chosen.timeInMillis > System.currentTimeMillis()) onSchedule(chosen.timeInMillis)
                        else android.widget.Toast.makeText(context, uiText("زمان باید در آینده باشد"), android.widget.Toast.LENGTH_SHORT).show()
                    }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
                }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).apply { datePicker.minDate = System.currentTimeMillis() }.show()
            }, modifier = Modifier.fillMaxWidth()) { Text(uiText("انتخاب تاریخ و ساعت")) }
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
                            Text(SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale("fa")).format(Date(reminder.triggerAt)), color = Color(0xFF85858E), fontSize = 11.sp)
                        }
                        TextButton(onClick = { onCancel(reminder.id) }) { Text(uiText("لغو"), color = Color(0xFFD34B4B), fontSize = 12.sp) }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text(uiText("بستن")) } })
}
