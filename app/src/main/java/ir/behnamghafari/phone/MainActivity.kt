package ir.behnamghafari.phone

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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

class MainActivity : ComponentActivity() {
    private val dialerRoleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestDefaultDialerRole()
        setContent {
            MaterialTheme {
                PhoneHome(
                    onDial = { number ->
                        startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
                    }
                )
            }
        }
    }

    private fun requestDefaultDialerRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            ) {
                dialerRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
            }
        }
    }
}

private enum class PhoneTab(val title: String) {
    KEYPAD("صفحه‌کلید"),
    RECENTS("اخیر"),
    CONTACTS("مخاطبین")
}

@Composable
private fun PhoneHome(onDial: (String) -> Unit) {
    var selectedTab by remember { mutableStateOf(PhoneTab.KEYPAD) }
    var number by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color(0xFFF7F7F9),
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = selectedTab == PhoneTab.KEYPAD,
                    onClick = { selectedTab = PhoneTab.KEYPAD },
                    icon = { androidx.compose.material3.Icon(Icons.Default.Call, contentDescription = null) },
                    label = { Text("شماره‌گیر") }
                )
                NavigationBarItem(
                    selected = selectedTab == PhoneTab.RECENTS,
                    onClick = { selectedTab = PhoneTab.RECENTS },
                    icon = { androidx.compose.material3.Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text("تماس‌ها") }
                )
                NavigationBarItem(
                    selected = selectedTab == PhoneTab.CONTACTS,
                    onClick = { selectedTab = PhoneTab.CONTACTS },
                    icon = { androidx.compose.material3.Icon(Icons.Default.Contacts, contentDescription = null) },
                    label = { Text("مخاطبین") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("تلفن", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17171B))
                Surface(shape = CircleShape, color = Color.White) {
                    androidx.compose.material3.Icon(
                        Icons.Default.Search,
                        contentDescription = "جستجو",
                        modifier = Modifier.padding(12.dp),
                        tint = Color(0xFF45454D)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            when (selectedTab) {
                PhoneTab.KEYPAD -> {
                    Text(
                        text = number.ifEmpty { "شماره را وارد کنید" },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        textAlign = TextAlign.Center,
                        fontSize = if (number.isEmpty()) 17.sp else 28.sp,
                        color = if (number.isEmpty()) Color(0xFF9999A2) else Color(0xFF202027),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    val keys = listOf(
                        listOf("۱", "۲", "۳"),
                        listOf("۴", "۵", "۶"),
                        listOf("۷", "۸", "۹"),
                        listOf("*", "۰", "#")
                    )
                    keys.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 5.dp)
                                        .size(72.dp)
                                        .background(Color.White, CircleShape)
                                        .clickable {
                                            val latin = when (key) {
                                                "۱" -> "1"; "۲" -> "2"; "۳" -> "3"
                                                "۴" -> "4"; "۵" -> "5"; "۶" -> "6"
                                                "۷" -> "7"; "۸" -> "8"; "۹" -> "9"
                                                "۰" -> "0"; else -> key
                                            }
                                            number += latin
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(key, fontSize = 27.sp, color = Color(0xFF222229))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { if (number.isNotBlank()) onDial(number) },
                            modifier = Modifier.size(66.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20B66A))
                        ) {
                            androidx.compose.material3.Icon(
                                Icons.Default.Call,
                                contentDescription = "تماس",
                                tint = Color.White
                            )
                        }
                    }
                    Text(
                        "برای حذف شماره، روی متن شماره لمس طولانی کنید",
                        modifier = Modifier.padding(top = 14.dp),
                        color = Color(0xFF92929A),
                        fontSize = 12.sp
                    )
                }
                PhoneTab.RECENTS -> EmptySection("تماس‌های اخیر", "تاریخچه تماس‌ها در گام بعدی متصل می‌شود.")
                PhoneTab.CONTACTS -> EmptySection("مخاطبین", "دفترچه تلفن در گام بعدی متصل می‌شود.")
            }
        }
    }
}

@Composable
private fun EmptySection(title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = Color(0xFF888891), textAlign = TextAlign.Center)
    }
}
