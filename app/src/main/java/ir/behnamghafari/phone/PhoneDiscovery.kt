package ir.behnamghafari.phone

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class DiscoveryResult(
    val title: String,
    val description: String,
    val url: String,
    val phones: List<String>,
    val emails: List<String>
)

private fun JSONArray?.asStrings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter(String::isNotBlank).distinct()

internal object PhoneDiscoveryClient {
    fun search(endpoint: String, query: String, kind: String): List<DiscoveryResult> {
        val connection = (URL(endpoint.trimEnd('/') + "/search").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 18_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            connection.outputStream.use {
                it.write(JSONObject().put("query", query).put("kind", kind).toString().toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                error(message.ifBlank { "خطای سرویس جست‌وجو: $code" })
            }
            val array = JSONObject(body).optJSONArray("results") ?: JSONArray()
            return (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val link = item.optString("url")
                if (!link.startsWith("https://") && !link.startsWith("http://")) return@mapNotNull null
                DiscoveryResult(
                    item.optString("title").ifBlank { "بدون عنوان" },
                    item.optString("description"),
                    link,
                    item.optJSONArray("phones").asStrings(),
                    item.optJSONArray("emails").asStrings()
                )
            }
        } finally {
            connection.disconnect()
        }
    }
}

internal object BusinessDirectoryStore {
    fun read(context: Context): List<JSONObject> {
        val raw = context.getSharedPreferences("phone_discovery", Context.MODE_PRIVATE)
            .getString("businesses", "[]")
        val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    fun save(context: Context, item: DiscoveryResult) {
        val prefs = context.getSharedPreferences("phone_discovery", Context.MODE_PRIVATE)
        val array = JSONArray(prefs.getString("businesses", "[]"))
        if ((0 until array.length()).any { array.optJSONObject(it)?.optString("url") == item.url }) return
        array.put(
            JSONObject()
                .put("name", item.title)
                .put("description", item.description)
                .put("url", item.url)
                .put("phones", JSONArray(item.phones))
                .put("emails", JSONArray(item.emails))
        )
        prefs.edit().putString("businesses", array.toString()).apply()
    }
}

@Composable
internal fun PhoneDiscoveryScreen(
    onSavePerson: (String, List<String>, List<String>, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("phone_discovery", Context.MODE_PRIVATE) }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "").orEmpty()) }
    var endpointDraft by remember { mutableStateOf(endpoint) }
    var showSettings by remember { mutableStateOf(endpoint.isBlank()) }
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("people") }
    var results by remember { mutableStateOf<List<DiscoveryResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var businesses by remember { mutableStateOf(BusinessDirectoryStore.read(context)) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("کشف هوشمند", color = Color(0xFFE4E8EE), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("جست‌وجوی افراد و کسب‌وکارها در منابع عمومی وب", color = Color(0xFF9CA5B1), fontSize = 11.sp)
                    }
                    TextButton(onClick = { endpointDraft = endpoint; showSettings = true }) { Text("تنظیم سرویس") }
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(kind == "people", { kind = "people" }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("افراد") }
                    SegmentedButton(kind == "businesses", { kind = "businesses" }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("کسب‌وکارها") }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("نام، ایمیل، شماره، شهر، شغل یا شرکت…") },
                    minLines = 2,
                    maxLines = 4
                )
                Button(
                    onClick = {
                        if (query.isBlank()) {
                            error = "عبارت جست‌وجو را وارد کن."
                            return@Button
                        }
                        if (endpoint.isBlank()) {
                            showSettings = true
                            error = "ابتدا سرویس جست‌وجو را تنظیم کن."
                            return@Button
                        }
                        loading = true
                        error = null
                        results = emptyList()
                        scope.launch {
                            try {
                                results = withContext(Dispatchers.IO) {
                                    PhoneDiscoveryClient.search(endpoint, query.trim(), kind)
                                }
                                if (results.isEmpty()) error = "نتیجه‌ای از صفحات عمومی وب پیدا نشد."
                            } catch (t: Throwable) {
                                error = t.message ?: "ارتباط با سرویس برقرار نشد."
                            } finally {
                                loading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !loading
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Search, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (loading) "در حال جست‌وجو…" else "جست‌وجو در اینترنت")
                }
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 12.sp) }
                Text(
                    "رایگان و بدون کلید پولی؛ فقط اطلاعات صفحات عمومی بررسی می‌شود. شماره‌های پیدا‌شده تا بررسی منبع، تأییدنشده‌اند.",
                    color = Color(0xFF9CA5B1),
                    fontSize = 10.sp
                )
            }
        }

        if (results.isNotEmpty()) {
            Text("${results.size} نتیجه از وب", color = Color(0xFF9FC7FF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(results, key = { it.url }) { item ->
                    Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(17.dp)) {
                        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(item.title, color = Color(0xFFE4E8EE), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            if (item.description.isNotBlank()) Text(item.description, color = Color(0xFFB7BEC8), fontSize = 11.sp)
                            item.phones.forEach { phone ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(phone, color = Color(0xFF79D49A), fontWeight = FontWeight.Bold)
                                        Text("شماره پیدا‌شده در نتیجه جست‌وجو · تأییدنشده", color = Color(0xFFFFC46B), fontSize = 9.sp)
                                    }
                                    TextButton(onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
                                    }) { Text("تماس") }
                                }
                            }
                            item.emails.forEach { Text(it, color = Color(0xFF9FC7FF), fontSize = 11.sp) }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                                }) { Text("مشاهده منبع") }
                                Spacer(Modifier.weight(1f))
                                if (kind == "people") {
                                    TextButton(onClick = {
                                        onSavePerson(item.title, item.phones, item.emails, "", "", item.url)
                                    }) { Text("ذخیره مخاطب") }
                                } else {
                                    TextButton(onClick = {
                                        BusinessDirectoryStore.save(context, item)
                                        businesses = BusinessDirectoryStore.read(context)
                                    }) { Text("ذخیره کسب‌وکار") }
                                }
                            }
                        }
                    }
                }
            }
        } else if (kind == "businesses" && businesses.isNotEmpty()) {
            Text("کسب‌وکارهای ذخیره‌شده · ${businesses.size}", color = Color(0xFF9FC7FF), fontSize = 12.sp)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(businesses, key = { it.optString("url") }) { item ->
                    Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(14.dp)) {
                        Column(
                            Modifier.fillMaxWidth().clickable {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.optString("url"))))
                            }.padding(13.dp)
                        ) {
                            Text(item.optString("name"), color = Color(0xFFE4E8EE), fontWeight = FontWeight.SemiBold)
                            Text(item.optJSONArray("phones").asStrings().joinToString(" · "), color = Color(0xFF79D49A), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showSettings) AlertDialog(
        onDismissRequest = { showSettings = false },
        title = { Text("اتصال سرویس رایگان جست‌وجو") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نشانی HTTPS سرویس واسط رایگان را وارد کن. هیچ کلید API یا اشتراک پولی لازم نیست.", fontSize = 12.sp)
                OutlinedTextField(
                    value = endpointDraft,
                    onValueChange = { endpointDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("https://your-worker.example.workers.dev") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = endpointDraft.trim().trimEnd('/')
                if (value.startsWith("https://")) {
                    endpoint = value
                    prefs.edit().putString("endpoint", value).apply()
                    showSettings = false
                    error = null
                } else error = "نشانی باید با https:// شروع شود."
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = { showSettings = false }) { Text("انصراف") } }
    )
}
