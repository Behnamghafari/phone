package ir.behnamghafari.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun MessengerHubScreen(
    contacts: List<PhoneContact>,
    onOpenMessenger: (String, MessengerApp) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(MessengerApp.EITAA) }
    val filtered = remember(contacts, query) {
        if (query.isBlank()) emptyList() else contacts.filter { contact ->
            contact.name.contains(query.trim(), ignoreCase = true) ||
                contact.numbers.any { it.contains(query.trim(), ignoreCase = true) }
        }.take(30)
    }
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "ارتباط مستقیم با افراد",
            color = Color(0xFFE4E8EE),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "پیام‌رسان را انتخاب کن؛ سپس مخاطب گوشی را با نام یا شماره پیدا کن، یا شناسه کاربری او را وارد کن.",
            color = Color(0xFF9CA5B1),
            fontSize = 12.sp,
            lineHeight = 19.sp
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf(MessengerApp.EITAA, MessengerApp.BALE, MessengerApp.RUBIKA).forEach { app ->
                FilterChip(
                    selected = selected == app,
                    onClick = { selected = app },
                    label = { Text(app.title, fontSize = 11.sp) }
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf(MessengerApp.SOROUSH, MessengerApp.TELEGRAM, MessengerApp.WHATSAPP).forEach { app ->
                FilterChip(
                    selected = selected == app,
                    onClick = { selected = app },
                    label = { Text(app.title, fontSize = 11.sp) }
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("شماره موبایل، نام یا شناسه کاربری") },
            placeholder = { Text("مثلاً 0912… یا @username") },
            shape = RoundedCornerShape(16.dp)
        )
        if (query.isNotBlank()) {
            Button(
                onClick = { onOpenMessenger(query.trim(), selected) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("بازکردن در ${selected.title}")
            }
        }
        if (filtered.isNotEmpty()) {
            Text("مخاطبین گوشی", color = Color(0xFF9FC7FF), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(filtered, key = { it.id }) { contact ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onOpenMessenger(contact.numbers.firstOrNull().orEmpty(), selected)
                        },
                        color = Color(0xFF262C33),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = Color(0xFF354454), shape = CircleShape, modifier = Modifier.size(42.dp)) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Text(contact.name.firstOrNull()?.toString() ?: "؟", color = Color(0xFFE4E8EE), fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                                Text(contact.name, color = Color(0xFFE4E8EE), fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(contact.numbers.firstOrNull().orEmpty(), color = Color(0xFF9CA5B1), fontSize = 11.sp)
                            }
                            Text("چت", color = Color(0xFF9FC7FF), fontSize = 12.sp)
                        }
                    }
                }
            }
        } else if (query.isBlank()) {
            Spacer(Modifier.height(5.dp))
            Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(16.dp)) {
                Text(
                    "برای شروع، نام یا شماره یکی از مخاطبین را جست‌وجو کن. اگر شناسه کاربری پیام‌رسان را داری، همان را با @ وارد کن.",
                    Modifier.fillMaxWidth().padding(16.dp),
                    color = Color(0xFF9CA5B1),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
            }
        } else {
            Text("مخاطبی در دفترچه تلفن پیدا نشد؛ می‌توانی شناسه کاربری را مستقیم باز کنی.", color = Color(0xFF9CA5B1), fontSize = 11.sp)
        }
    }
}
