package ir.behnamghafari.phone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BlockedNumbersDialog(
    numbers: Set<String>,
    screeningRoleHeld: Boolean,
    onRequestScreeningRole: () -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(uiText("مدیریت شماره‌های مسدود")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = if (screeningRoleHeld) Color(0xFFEAF5EF) else Color(0xFFFFF4E5),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(
                            if (screeningRoleHeld) uiText("مسدودسازی خودکار فعال است") else uiText("برای رد خودکار تماس‌ها، دسترسی لازم است"),
                            fontSize = 13.sp,
                            color = if (screeningRoleHeld) Color(0xFF176B50) else Color(0xFF93621C)
                        )
                        Text(
                            uiText("فقط شماره‌هایی که خودت در این فهرست قرار می‌دهی رد می‌شوند. گزارش مزاحمت به‌تنهایی باعث مسدودسازی نمی‌شود."),
                            fontSize = 11.sp,
                            color = Color(0xFF777780),
                            modifier = Modifier.padding(top = 5.dp)
                        )
                        if (!screeningRoleHeld) {
                            TextButton(onClick = onRequestScreeningRole) {
                                Text(uiText("فعال‌سازی مسدودسازی خودکار"))
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(uiText("شماره تلفن")) },
                        placeholder = { Text(uiText("مثلاً 0912…")) }
                    )
                    Button(
                        onClick = {
                            val clean = PhoneNumberMatcher.normalize(input)
                            if (clean.isNotBlank()) {
                                onAdd(clean)
                                input = ""
                            }
                        },
                        enabled = PhoneNumberMatcher.normalize(input).isNotBlank()
                    ) { Text(uiText("افزودن")) }
                }
                Text(uiText("فهرست مسدودها · ${numbers.size}"), fontSize = 12.sp, color = Color(0xFF777780))
                if (numbers.isEmpty()) {
                    Text(uiText("هنوز شماره‌ای مسدود نکرده‌ای."), fontSize = 12.sp, color = Color(0xFF9999A2))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(190.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(numbers.sorted(), key = { it }) { number ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(number, Modifier.weight(1f), fontSize = 14.sp)
                                TextButton(onClick = { onRemove(number) }) {
                                    Text(uiText("رفع مسدودی"), color = Color(0xFFD04B4B), fontSize = 11.sp)
                                }
                            }
                            HorizontalDivider(color = Color(0xFFF0F0F2))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(uiText("بستن")) } }
    )
}
