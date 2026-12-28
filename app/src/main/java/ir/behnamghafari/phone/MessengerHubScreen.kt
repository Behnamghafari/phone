package ir.behnamghafari.phone

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun MessengerHubScreen(
    contacts: List<PhoneContact>,
    onOpenMessenger: (String, MessengerApp) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<MessengerApp?>(null) }
    var selectedContact by remember { mutableStateOf<PhoneContact?>(null) }
    val installedByApp = remember(context) {
        MessengerApp.entries.associateWith { app -> app.isInstalled(context) }
    }
    fun closeConversationForm() {
        selected = null
        selectedContact = null
        query = ""
    }
    BackHandler(enabled = selected != null) { closeConversationForm() }
    val filtered = remember(contacts, query) {
        if (query.isBlank()) emptyList() else contacts.filter { contact ->
            contact.name.contains(query.trim(), ignoreCase = true) ||
                contact.numbers.any { it.contains(query.trim(), ignoreCase = true) }
        }.take(30)
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مرکز پیام‌رسان‌ها", color = Color(0xFFE4E8EE), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "ابتدا پیام‌رسان را انتخاب کن؛ سپس شماره یا شناسه فرد را وارد کن. انتخاب پیام‌رسان هیچ برنامه‌ای را باز نمی‌کند.",
            color = Color(0xFF9CA5B1), fontSize = 12.sp, lineHeight = 19.sp
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MessengerApp.entries.toList(), key = { it.name }) { app ->
                val installed = installedByApp[app] == true
                val icon = remember(app, installed) {
                    if (installed) runCatching {
                        drawableToBitmap(context.packageManager.getApplicationIcon(app.packageName))
                    }.getOrNull() else null
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected == app) Color(0xFF354454) else Color(0xFF262C33))
                        .clickable {
                            selected = app
                            selectedContact = null
                        }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (icon != null) {
                        Image(icon.asImageBitmap(), contentDescription = app.title,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)))
                    } else {
                        Box(Modifier.size(42.dp).background(app.tint.copy(alpha = 0.18f), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Text(app.glyph, color = app.tint, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(app.title, color = Color(0xFFE4E8EE), fontSize = 10.sp,
                        fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
                    Text(if (installed) "نصب‌شده" else "نصب نیست",
                        color = if (installed) Color(0xFF75C99A) else Color(0xFF89929E), fontSize = 8.sp)
                }
            }
        }

        if (selected != null) {
            val app = selected!!
            Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("گفت‌وگوی جدید در ${app.title}", color = Color(0xFFE4E8EE),
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { closeConversationForm() }) {
                            Text("بستن", color = Color(0xFF9FC7FF), fontSize = 11.sp)
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it; selectedContact = null },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("شماره موبایل یا نام کاربری") },
                        placeholder = { Text("مثلاً 0912… یا @username") }
                    )
                    if (filtered.isNotEmpty()) {
                        Text("انتخاب از مخاطبین", color = Color(0xFF9FC7FF), fontSize = 12.sp)
                        filtered.take(5).forEach { contact ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(if (selectedContact?.id == contact.id) Color(0xFF354454) else Color.Transparent)
                                    .clickable {
                                        selectedContact = contact
                                        query = contact.numbers.firstOrNull().orEmpty()
                                    }.padding(vertical = 9.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(contact.name, Modifier.weight(1f), color = Color(0xFFE4E8EE), fontSize = 12.sp)
                                Text(contact.numbers.firstOrNull().orEmpty(), color = Color(0xFF9CA5B1), fontSize = 10.sp)
                            }
                        }
                    }
                    Button(
                        onClick = { onOpenMessenger(query.trim(), app) },
                        enabled = query.isNotBlank() && installedByApp[app] == true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF287A68))
                    ) {
                        Text("بازکردن گفت‌وگوی مخاطب", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        if (installedByApp[app] != true) "این پیام‌رسان روی گوشی نصب نیست."
                        else "اگر این پیام‌رسان لینک مستقیم چت را پشتیبانی کند، مستقیماً وارد گفت‌وگو می‌شوی.",
                        color = Color(0xFF9CA5B1), fontSize = 10.sp, lineHeight = 16.sp
                    )
                }
            }
        } else {
            Spacer(Modifier.height(2.dp))
            Text("یک پیام‌رسان را انتخاب کن تا فرم شروع گفت‌وگو نمایش داده شود.",
                Modifier.fillMaxWidth(), color = Color(0xFF9CA5B1), fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val width = drawable.intrinsicWidth.coerceAtLeast(1).coerceAtMost(192)
    val height = drawable.intrinsicHeight.coerceAtLeast(1).coerceAtMost(192)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, width, height)
    drawable.draw(canvas)
    return bitmap
}
