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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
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
    val filtered = remember(contacts, query) {
        if (query.isBlank()) emptyList() else contacts.filter { contact ->
            contact.name.contains(query.trim(), ignoreCase = true) ||
                contact.numbers.any { it.contains(query.trim(), ignoreCase = true) }
        }.take(30)
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "همه پیام‌رسان‌ها",
            color = Color(0xFFE4E8EE), fontSize = 18.sp, fontWeight = FontWeight.Bold
        )
        Text(
            "اول پیام‌رسان را انتخاب کن؛ با انتخاب آن، برنامه اصلی باز می‌شود. برای جست‌وجو، شماره یا شناسه را وارد کن تا همراه با بازشدن پیام‌رسان در کلیپ‌بورد آماده باشد.",
            color = Color(0xFF9CA5B1), fontSize = 12.sp, lineHeight = 19.sp
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MessengerApp.entries.toList(), key = { it.name }) { app ->
                val installed = app.isInstalled(context)
                val icon = remember(app, installed) {
                    if (installed) runCatching {
                        val drawable = context.packageManager.getApplicationIcon(app.packageName)
                        drawableToBitmap(drawable)
                    }.getOrNull() else null
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected == app) Color(0xFF354454) else Color(0xFF262C33))
                        .clickable {
                            selected = app
                            onOpenMessenger("", app)
                        }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (icon != null) {
                        Image(icon.asImageBitmap(), contentDescription = app.title,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)))
                    } else {
                        Box(
                            Modifier.size(42.dp).background(app.tint.copy(alpha = 0.18f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(app.glyph, color = app.tint, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(app.title, color = Color(0xFFE4E8EE), fontSize = 10.sp,
                        fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
                    Text(if (installed) "نصب‌شده" else "نصب نیست",
                        color = if (installed) Color(0xFF75C99A) else Color(0xFF89929E),
                        fontSize = 8.sp)
                }
            }
        }
        if (selected != null) {
            Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("جست‌وجو در ${selected!!.title}", color = Color(0xFFE4E8EE),
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("شماره موبایل یا نام کاربری") },
                        placeholder = { Text("مثلاً 0912… یا @username") }
                    )
                    if (query.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onOpenMessenger("__hub_search__:${query.trim()}", selected!!)
                            },
                            color = Color(0xFF354454), shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("بازکردن پیام‌رسان و آماده‌کردن جست‌وجو",
                                Modifier.padding(13.dp), color = Color(0xFF9FC7FF),
                                textAlign = TextAlign.Center, fontSize = 12.sp)
                        }
                    }
                    if (filtered.isNotEmpty()) {
                        Text("مخاطبین گوشی", color = Color(0xFF9FC7FF), fontSize = 12.sp)
                        filtered.take(8).forEach { contact ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val number = contact.numbers.firstOrNull().orEmpty()
                                        onOpenMessenger("__hub_search__:$number", selected!!)
                                    }.padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(contact.name, Modifier.weight(1f), color = Color(0xFFE4E8EE), fontSize = 12.sp)
                                Text(contact.numbers.firstOrNull().orEmpty(), color = Color(0xFF9CA5B1), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(2.dp))
            Text("با انتخاب یکی از آیکون‌ها، پیام‌رسان موردنظر باز می‌شود.",
                Modifier.fillMaxWidth(), color = Color(0xFF9CA5B1), fontSize = 11.sp,
                textAlign = TextAlign.Center)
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
