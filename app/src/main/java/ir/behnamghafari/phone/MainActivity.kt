package ir.behnamghafari.phone

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    var phoneData by mutableStateOf(PhoneData())
        private set
    private val permissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshPhoneData() }
    private val dialerRoleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            requestPhonePermissions()
            refreshPhoneData()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestDefaultDialerRole()
        refreshPhoneData()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = lightColorScheme(
                    primary = Color(0xFF176B50), background = Color(0xFFF6F7F8), surface = Color.White
                )) {
                    PhoneHome(phoneData, ::refreshPhoneData, ::requestPhonePermissions, ::dialNumber)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPhoneData()
    }

    private fun dialNumber(number: String) {
        if (number.isNotBlank()) {
            val uri = Uri.fromParts("tel", number, null)
            val canCall = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
            val action = if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
            startActivity(Intent(action, uri))
        }
    }

    private fun requestPhonePermissions() {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.READ_CONTACTS)
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.READ_CALL_LOG)
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.CALL_PHONE)
        }
        if (needed.isNotEmpty()) permissionsLauncher.launch(needed.toTypedArray())
    }

    private fun refreshPhoneData() {
        val contactsAllowed = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val callsAllowed = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
        phoneData = PhoneData(
            contacts = if (contactsAllowed) PhoneDataReader.readContacts(contentResolver) else emptyList(),
            calls = if (callsAllowed) PhoneDataReader.readCalls(contentResolver) else emptyList(),
            canReadContacts = contactsAllowed, canReadCalls = callsAllowed
        )
    }

    private fun requestDefaultDialerRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (manager.isRoleAvailable(RoleManager.ROLE_DIALER) && !manager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                dialerRoleLauncher.launch(manager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
            }
        } else {
            val telecom = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            if (telecom.defaultDialerPackage != packageName) {
                val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                dialerRoleLauncher.launch(intent)
            }
        }
    }
}

private enum class PhoneTab { KEYPAD, RECENTS, CONTACTS }

@Composable
private fun PhoneHome(data: PhoneData, onRefresh: () -> Unit, onRequestPermissions: () -> Unit, onDial: (String) -> Unit) {
    var selectedTab by remember { mutableStateOf(PhoneTab.KEYPAD) }
    var number by remember { mutableStateOf("") }
    var contactQuery by remember { mutableStateOf("") }
    val matchingContacts = remember(data.contacts, number) {
        if (number.isBlank()) emptyList() else data.contacts.filter { PhoneNumberMatcher.matches(it.name, it.number, number) }.take(4)
    }
    val visibleContacts = remember(data.contacts, contactQuery) {
        if (contactQuery.isBlank()) data.contacts else data.contacts.filter { PhoneNumberMatcher.matches(it.name, it.number, contactQuery) }
    }

    Scaffold(
        containerColor = Color(0xFFF6F7F8),
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(selectedTab == PhoneTab.KEYPAD, { selectedTab = PhoneTab.KEYPAD }, icon = { Icon(Icons.Default.Call, null) }, label = { Text("شماره‌گیر") })
                NavigationBarItem(selectedTab == PhoneTab.RECENTS, { selectedTab = PhoneTab.RECENTS }, icon = { Icon(Icons.Default.History, null) }, label = { Text("تماس‌ها") })
                NavigationBarItem(selectedTab == PhoneTab.CONTACTS, { selectedTab = PhoneTab.CONTACTS }, icon = { Icon(Icons.Default.Contacts, null) }, label = { Text("مخاطبین") })
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("تلفن", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17171B))
                Surface(shape = CircleShape, color = Color.White, onClick = onRefresh) {
                    Icon(Icons.Default.Search, contentDescription = "به‌روزرسانی", modifier = Modifier.padding(12.dp), tint = Color(0xFF45454D))
                }
            }
            Spacer(Modifier.height(18.dp))
            if (!data.canReadContacts || !data.canReadCalls) {
                Surface(color = Color(0xFFEAF2EE), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().clickable(onClick = onRequestPermissions).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("برای نمایش مخاطبین و تماس‌ها، دسترسی‌های لازم را فعال کنید.", Modifier.weight(1f), fontSize = 13.sp)
                        Text("فعال‌سازی", color = Color(0xFF176B50), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            when (selectedTab) {
                PhoneTab.KEYPAD -> {
                    Text(number.ifEmpty { "شماره را وارد کنید" }, Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        textAlign = TextAlign.Center, fontSize = if (number.isEmpty()) 17.sp else 28.sp,
                        color = if (number.isEmpty()) Color(0xFF9999A2) else Color(0xFF202027), fontWeight = FontWeight.Medium, maxLines = 1)
                    if (matchingContacts.isNotEmpty()) {
                        Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                                matchingContacts.forEach { item -> ContactRow(item) { onDial(item.number) } }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    val keys = listOf(listOf("۱", "۲", "۳"), listOf("۴", "۵", "۶"), listOf("۷", "۸", "۹"), listOf("*", "۰", "#"))
                    keys.forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { key ->
                                Box(Modifier.weight(1f).padding(vertical = 4.dp).size(68.dp).background(Color.White, CircleShape).clickable { number += key.toLatinDigit() }, contentAlignment = Alignment.Center) {
                                    Text(key, fontSize = 27.sp, color = Color(0xFF222229))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (number.isNotEmpty()) number = number.dropLast(1) }) { Icon(Icons.Default.Backspace, "پاک کردن", tint = Color(0xFF777780)) }
                        Spacer(Modifier.width(20.dp))
                        Button(onClick = { onDial(number) }, enabled = number.isNotBlank(), modifier = Modifier.size(66.dp), shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20B66A))) {
                            Icon(Icons.Default.Call, "تماس", tint = Color.White)
                        }
                        Spacer(Modifier.width(56.dp))
                    }
                    Text("برای تماس، دکمه سبز را بزنید", Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = TextAlign.Center, color = Color(0xFF92929A), fontSize = 12.sp)
                }
                PhoneTab.RECENTS -> {
                    Text("تماس‌های اخیر", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (!data.canReadCalls) PermissionEmpty("برای دیدن تاریخچه تماس‌ها، دسترسی تماس‌ها را فعال کنید.", onRequestPermissions)
                    else if (data.calls.isEmpty()) EmptySection("هنوز تماسی ثبت نشده", "تماس‌های اخیر گوشی اینجا نمایش داده می‌شوند.")
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(data.calls, key = { it.id }) { call -> CallRow(call, onDial) } }
                }
                PhoneTab.CONTACTS -> {
                    Text("مخاطبین", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(contactQuery, { contactQuery = it }, Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("جست‌وجوی نام یا شماره") }, leadingIcon = { Icon(Icons.Default.Search, null) }, shape = RoundedCornerShape(16.dp))
                    Spacer(Modifier.height(10.dp))
                    if (!data.canReadContacts) PermissionEmpty("برای دیدن دفترچه تلفن، دسترسی مخاطبین را فعال کنید.", onRequestPermissions)
                    else if (visibleContacts.isEmpty()) EmptySection("مخاطبی پیدا نشد", "نام یا شماره دیگری را جست‌وجو کنید.")
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(visibleContacts, key = { it.id }) { item -> ContactRow(item) { onDial(item.number) } } }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(contact: PhoneContact, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 9.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(Color(0xFFE7F1EC), CircleShape), contentAlignment = Alignment.Center) {
            Text(contact.name.firstOrNull()?.toString() ?: "؟", color = Color(0xFF176B50), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(contact.name, fontWeight = FontWeight.SemiBold, color = Color(0xFF222229))
            Text(contact.number, color = Color(0xFF85858E), fontSize = 13.sp)
        }
        Icon(Icons.Default.Call, contentDescription = "تماس با ${contact.name}", tint = Color(0xFF20A66A))
    }
}

@Composable
private fun CallRow(call: RecentCall, onDial: (String) -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(call.name ?: call.number.ifBlank { "شماره ناشناس" }, fontWeight = FontWeight.SemiBold)
                Text("${call.typeLabel}  •  ${call.dateLabel}", color = Color(0xFF85858E), fontSize = 12.sp)
                if (call.name != null) Text(call.number, color = Color(0xFF85858E), fontSize = 12.sp)
            }
            IconButton(onClick = { onDial(call.number) }) { Icon(Icons.Default.Call, "تماس مجدد", tint = Color(0xFF20A66A)) }
        }
    }
}

@Composable
private fun PermissionEmpty(message: String, onRequest: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 42.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, textAlign = TextAlign.Center, color = Color(0xFF777780))
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onRequest) { Text("درخواست دسترسی") }
    }
}

@Composable
private fun EmptySection(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = Color(0xFF888891), textAlign = TextAlign.Center, fontSize = 13.sp)
    }
}

private fun String.toLatinDigit(): String = when (this) {
    "۱" -> "1"; "۲" -> "2"; "۳" -> "3"; "۴" -> "4"; "۵" -> "5"
    "۶" -> "6"; "۷" -> "7"; "۸" -> "8"; "۹" -> "9"; "۰" -> "0"
    else -> this
}
