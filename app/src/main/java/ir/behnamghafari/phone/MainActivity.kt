package ir.behnamghafari.phone

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import java.io.ByteArrayOutputStream
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import android.telecom.TelecomManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

internal var useEnglishUi: Boolean = false

private val phoneTranslations = mapOf(
    "همه" to "All",
    "نمایش" to "Show",
    "بستن" to "Hide",
    "تماس" to "Call",
    "یادداشت" to "Note",
    "شرکت" to "Company",
    "ویرایش" to "Edit",
    "تماس مجدد" to "Call back",
    "آخرین تماس" to "Last call",
    "بیشترین تماس" to "Most calls",
    "نام" to "Name",
    "انصراف" to "Cancel",
    "فایل برای نوشتن باز نشد." to "Could not open the file for writing.",
    "نسخه پشتیبان رمزگذاری‌شده ذخیره شد." to "Encrypted backup saved.",
    "ساخت پشتیبان انجام نشد." to "Could not create backup.",
    "ذخیره پشتیبان لغو شد." to "Backup saving cancelled.",
    "فایل پشتیبان خوانده نشد." to "Could not read the backup file.",
    "بازیابی انجام نشد؛ رمز یا فایل را بررسی کن." to "Restore failed. Check the password or file.",
    "بازیابی لغو شد." to "Restore cancelled.",
    "یادداشت مخاطب ذخیره شد" to "Contact note saved",
    "یادداشت تماس ذخیره شد" to "Call note saved",
    "مخاطب ذخیره شد" to "Contact saved",
    "ذخیره مخاطب انجام نشد" to "Could not save contact",
    "حذف مخاطب انجام نشد" to "Could not delete contact",
    "ادغام مخاطبین انجام نشد" to "Could not merge contacts",
    "یادآوری تماس تنظیم شد" to "Call reminder set",
    "تنظیم یادآوری انجام نشد" to "Could not set reminder",
    "مسدودسازی خودکار به نسخه جدیدتر اندروید نیاز دارد." to "Automatic call blocking requires a newer Android version.",
    "مسدودسازی شماره لغو شد" to "Number unblocked",
    "شماره به فهرست مسدودها اضافه شد" to "Number added to blocked list",
    "شماره از فهرست مسدودها خارج شد" to "Number removed from blocked list",
    "شماره به فهرست مزاحم‌ها اضافه شد" to "Number reported as spam",
    "گزارش مزاحمت لغو شد" to "Spam report removed",
    "از دست‌رفته" to "Missed",
    "ورودی" to "Incoming",
    "خروجی" to "Outgoing",
    "شماره‌گیر" to "Keypad",
    "تماس‌ها" to "Calls",
    "تلفن" to "Phone",
    "به‌روزرسانی" to "Refresh",
    "برای نمایش مخاطبین و تماس‌ها، دسترسی‌های لازم را فعال کنید." to "Allow access to display contacts and calls.",
    "فعال‌سازی" to "Enable",
    "شماره را وارد کنید" to "Enter a number",
    "پرتکرارها" to "Frequent",
    "بر اساس تاریخچه تماس" to "Based on call history",
    "مخاطبی با این شماره پیدا نشد" to "No contact found for this number",
    "پاک کردن" to "Clear",
    "نگه‌داشتن صفر برای واردکردن +" to "Long-press 0 to enter +",
    "تماس‌های اخیر" to "Recent calls",
    "امکانات تماس" to "Call tools",
    "بستن امکانات" to "Hide tools",
    "ضبط مکالمات" to "Call recordings",
    "هنوز ضبطی برای این مخاطب وجود ندارد." to "No recordings for this contact yet.",
    "ضبط تماس" to "Call recording",
    "پخش" to "Play",
    "توقف" to "Stop",
    "یادآوری‌ها" to "Reminders",
    "پشتیبان‌گیری و بازیابی" to "Backup & restore",
    "ساخت نسخه پشتیبان" to "Create backup",
    "بازیابی نسخه پشتیبان" to "Restore backup",
    "حذف فیلتر" to "Clear filter",
    "برای دیدن تاریخچه تماس‌ها، دسترسی تماس‌ها را فعال کنید." to "Allow call-log access to view call history.",
    "تماسی پیدا نشد" to "No calls found",
    "در این دسته‌بندی تماسی ثبت نشده است." to "No calls in this category.",
    "شماره ناشناس" to "Unknown number",
    "شماره در فهرست مسدودهاست" to "This number is blocked",
    "⚠ شماره گزارش‌شده به‌عنوان مزاحم" to "⚠ Reported as spam",
    "یادآوری" to "Reminder",
    "ویرایش یادداشت" to "Edit note",
    "رفع مسدودی" to "Unblock",
    "مسدود" to "Block",
    "لغو گزارش" to "Undo report",
    "گزارش مزاحم" to "Report spam",
    "ادغام تکراری‌ها" to "Merge duplicates",
    "مخاطب جدید" to "New contact",
    "علاقه‌مندی‌ها" to "Favorites",
    "بدون شماره" to "No number",
    "بدون اطلاعات تکمیلی" to "No extra information",
    "پاک کردن جست‌وجو" to "Clear search",
    "همه برچسب‌ها" to "All labels",
    "فهرست مخاطبین" to "Contacts",
    "نتایج مخاطبین" to "Contact results",
    "برای دیدن دفترچه تلفن، دسترسی مخاطبین را فعال کنید." to "Allow contacts access to view your address book.",
    "مخاطب محبوبی نداری" to "No favorite contacts yet",
    "مخاطبی پیدا نشد" to "No contacts found",
    "حذف مخاطب؟" to "Delete contact?",
    "حذف" to "Delete",
    "یادداشت خصوصی مخاطب" to "Private contact note",
    "یادداشت این تماس" to "Call note",
    "ساخت پشتیبان رمزگذاری‌شده" to "Create encrypted backup",
    "بازیابی پشتیبان" to "Restore backup",
    "رمز پشتیبان" to "Backup password",
    "تکرار رمز" to "Confirm password",
    "رمز باید حداقل ۸ نویسه باشد." to "Password must be at least 8 characters.",
    "تکرار رمز با رمز اصلی یکسان نیست." to "Passwords do not match.",
    "انتخاب محل ذخیره" to "Choose save location",
    "انتخاب فایل" to "Choose file",
    "شماره‌ای ثبت نشده" to "No number saved",
    "علاقه‌مندی" to "Favorite",
    "مخاطب شخصی" to "Personal contact",
    "علاقه‌مند" to "Favorited",
    "افزودن به محبوب‌ها" to "Add to favorites",
    "رفع مسدودی این شماره" to "Unblock this number",
    "مسدود کردن این شماره" to "Block this number",
    "جزئیات تماس" to "Call details",
    "تماس با شماره" to "Call number",
    "تماس ورودی" to "Incoming call",
    "تماس خروجی" to "Outgoing call",
    "تماس ازدست‌رفته" to "Missed call",
    "مدت تماس" to "Call duration",
    "زمان تماس" to "Call time",
    "وضعیت تماس" to "Call status",
    "برای این تماس یادداشتی ثبت نشده است." to "No note saved for this call.",
    "راه‌های ارتباطی" to "Ways to contact",
    "پیامک" to "Message",
    "واتساپ" to "WhatsApp",
    "تلگرام" to "Telegram",
    "برای این مخاطب هنوز شماره‌ای ثبت نشده است." to "No number saved for this contact yet.",
    "شماره‌های تلفن" to "Phone numbers",
    "شماره اصلی" to "Primary number",
    "تماس با این شماره" to "Call this number",
    "یادداشت خصوصی" to "Private note",
    "فقط در همین برنامه ذخیره می‌شود" to "Saved only in this app",
    "افزودن" to "Add",
    "برای این مخاطب هنوز یادداشت خصوصی ثبت نشده است." to "No private note for this contact yet.",
    "عنوان شغلی" to "Job title",
    "ایمیل" to "Email",
    "آدرس" to "Address",
    "یادداشت شخصی" to "Personal note",
    "اطلاعات بیشتر" to "More information",
    "دسته‌بندی" to "Category",
    "تاریخچه ارتباط" to "Interaction history",
    "۵ مورد اخیر" to "Last 5 items",
    "هنوز تماسی با این مخاطب ثبت نشده است." to "No calls with this contact yet.",
    "درخواست دسترسی" to "Grant access"
,
    "بازیابی انجام شد" to "Restore complete",
    "علاقه‌مندی‌ها" to "Favorites",
    "مسدودها" to "Blocked",
    "یادآوری‌ها" to "Reminders",
    "شماره‌گیر" to "Keypad",
    "تماس‌ها" to "Calls",
    "مخاطبین" to "Contacts",
    "تلفن" to "Phone",
    "به‌روزرسانی" to "Refresh",
    "فعال‌سازی" to "Enable",
    "شماره را وارد کنید" to "Enter a number",
    "پرتکرارها" to "Frequent",
    "بر اساس تاریخچه تماس" to "Based on call history",
    "مخاطبی با این شماره پیدا نشد" to "No contact found for this number",
    "پاک کردن" to "Clear",
    "نگه‌داشتن صفر برای واردکردن +" to "Long-press 0 to enter +",
    "تماس‌های اخیر" to "Recent calls",
    "پشتیبان‌گیری و بازیابی" to "Backup & restore",
    "ساخت نسخه پشتیبان" to "Create backup",
    "بازیابی نسخه پشتیبان" to "Restore backup",
    "حذف فیلتر" to "Clear filter",
    "تماسی پیدا نشد" to "No calls found",
    "در این دسته‌بندی تماسی ثبت نشده است." to "No calls in this category.",
    "شماره ناشناس" to "Unknown number",
    "تماس مجدد" to "Call back",
    "یادداشت" to "Note",
    "ویرایش یادداشت" to "Edit note",
    "مسدود" to "Block",
    "لغو گزارش" to "Undo report",
    "گزارش مزاحم" to "Report spam",
    "همه برچسب‌ها" to "All labels",
    "فهرست مخاطبین" to "Contacts",
    "نتایج مخاطبین" to "Contact results",
    "\${visibleContacts.size} مخاطب" to "\${visibleContacts.size} contacts",
    "با ستاره‌دار کردن مخاطبین، آن‌ها را اینجا نگه دار." to "Star contacts to keep them here.",
    "عبارت جست‌وجو یا دسته‌بندی دیگری را امتحان کن." to "Try another search or category.",
    "«\${contact.name}» از دفترچه تلفن دستگاه حذف شود؟ این کار قابل بازگشت نیست." to "Delete “\${contact.name}” from your device contacts? This cannot be undone.",
    "یادداشت این تماس" to "Call note",
    "این فایل شامل علاقه‌مندی‌ها، برچسب‌ها، شماره‌های مزاحم و مسدود، یادآوری‌ها و یادداشت‌های خصوصی است. رمز حداقل ۸ نویسه‌ای انتخاب کن و آن را فراموش نکن. مخاطبین و تاریخچه تماس خود اندروید داخل فایل نیستند." to "This file includes favorites, labels, spam and blocked numbers, reminders, and private notes. Choose a password of at least 8 characters and keep it safe. Android contacts and call history are not included.",
    "رمز ساخت این فایل را وارد کن. بازیابی، تنظیمات و یادداشت‌های فعلی برنامه را جایگزین می‌کند. مخاطبین و تاریخچه تماس اندروید داخل فایل نیستند؛ اطلاعات مرتبط با مخاطبین و تماس‌های موجود بر اساس شماره و زمان تطبیق داده می‌شود." to "Enter the password for this backup. Restoring replaces the app's current settings and notes. Android contacts and call history are not included; related data is matched to existing contacts and calls by number and time.",
    "برای پشتیبان‌گیری از علاقه‌مندی‌ها، برچسب‌ها و یادداشت مخاطبین، دسترسی مخاطبین را فعال کن." to "Allow contacts access to back up favorites, labels, and contact notes.",
    "برای پشتیبان‌گیری از یادداشت تماس‌ها، دسترسی گزارش تماس را فعال کن." to "Allow call-log access to back up call notes.",
    "رمز باید حداقل ۸ نویسه باشد." to "Password must be at least 8 characters.",
    "تکرار رمز با رمز اصلی یکسان نیست." to "Passwords do not match.",
    "انتخاب محل ذخیره" to "Choose save location",
    "انتخاب فایل" to "Choose file",
    "شماره‌ای ثبت نشده" to "No number saved",
    "علاقه‌مندی" to "Favorite",
    "مخاطب شخصی" to "Personal contact",
    "علاقه‌مند" to "Favorited",
    "افزودن به محبوب‌ها" to "Add to favorites",
    "ویرایش" to "Edit",
    "رفع مسدودی این شماره" to "Unblock this number",
    "مسدود کردن این شماره" to "Block this number",
    "حذف مخاطب" to "Delete contact",
    "راه‌های ارتباطی" to "Ways to contact",
    "پیامک" to "Message",
    "واتساپ" to "WhatsApp",
    "تلگرام" to "Telegram",
    "برای این مخاطب هنوز شماره‌ای ثبت نشده است." to "No number saved for this contact yet.",
    "شماره‌های تلفن" to "Phone numbers",
    "شماره اصلی" to "Primary number",
    "تماس با این شماره" to "Call this number",
    "یادداشت خصوصی" to "Private note",
    "فقط در همین برنامه ذخیره می‌شود" to "Saved only in this app",
    "افزودن" to "Add",
    "برای این مخاطب هنوز یادداشت خصوصی ثبت نشده است." to "No private note for this contact yet.",
    "عنوان شغلی" to "Job title",
    "ایمیل" to "Email",
    "آدرس" to "Address",
    "یادداشت شخصی" to "Personal note",
    "اطلاعات بیشتر" to "More information",
    "دسته‌بندی" to "Category",
    "تاریخچه ارتباط" to "Interaction history",
    "۵ مورد اخیر" to "Last 5 items",
    "هنوز تماسی با این مخاطب ثبت نشده است." to "No calls with this contact yet.",
    "درخواست دسترسی" to "Grant access",
    "مسدودها · \${blockedNumbers.size}" to "Blocked · \${blockedNumbers.size}",
    "یادآوری‌ها · " to "Reminders · ",
    "فیلتر مخاطب: " to "Contact filter: ",
    " تماس" to " calls",
    "شماره \${index + 1}" to "Number \${index + 1}",
    "\${contact.numbers.size} شماره" to "\${contact.numbers.size} numbers",
    "\${contact.numbers.size} شماره ثبت‌شده" to "\${contact.numbers.size} saved numbers",
    "شماره " to "Number ",
    "؟" to "?",
    " ساعت و " to " hr ",
    " دقیقه" to " min",
    " ثانیه" to " sec",
    " مخاطب" to " contacts",
    " شماره" to " numbers",
    "مسدودها · " to "Blocked · ",
    "یادآوری‌ها · " to "Reminders · ",
    "فیلتر مخاطب: " to "Contact filter: ",
    " مخاطب " to " contact ",
    "ردشده" to "Rejected",
    "مسدودشده" to "Blocked",
    "تماس سریع و آسان" to "Quick and easy calling",
    "دفترچه تلفن" to "Address book",
    "جست‌وجو" to "Search",
    "منو" to "Menu",
    "شماره‌های مسدود" to "Blocked numbers",
    "خانه" to "Home",
    "پیشنهادها" to "Suggested",
    "موبایل" to "Mobile",
    "کل تماس‌ها" to "Total calls",
    "موفق" to "Successful",
    "ناموفق" to "Unsuccessful",
    "دریافتی" to "Incoming",
    "ارسالی" to "Outgoing",
    "مدت مکالمه" to "Talk time",
    "پاسخ‌داده‌شده" to "Answered",
    "تماس‌های مخاطب" to "Contact calls",
    "نمایش همه تماس‌ها" to "Show all calls",
    "آمار ارتباط با این فرد" to "Contact statistics",
    "تمام تماس‌های قبلی" to "All previous calls",
    "ازدست‌رفته" to "Missed",
    "تماسی در این فیلتر وجود ندارد." to "No calls in this filter."
)

internal fun uiText(value: String): String = if (useEnglishUi) {
    phoneTranslations.entries.sortedByDescending { it.key.length }
        .fold(value) { result, entry -> result.replace(entry.key, entry.value) }
} else value

internal fun String.toEnglishDigits(): String = buildString {
    this@toEnglishDigits.forEach { digit ->
        append(when (digit) {
            '۰' -> '0'; '۱' -> '1'; '۲' -> '2'; '۳' -> '3'; '۴' -> '4'
            '۵' -> '5'; '۶' -> '6'; '۷' -> '7'; '۸' -> '8'; '۹' -> '9'
            else -> digit
        })
    }
}

class MainActivity : ComponentActivity() {
    var phoneData by mutableStateOf(PhoneData())
    private var phoneDataRefreshJob: Job? = null
    private var favoriteIds: Set<Long> = emptySet()
        private set
    private var contactCategories: Map<Long, Set<String>> = emptyMap()
    private var spamNumbers by mutableStateOf<Set<String>>(emptySet())
    private var blockedNumbers by mutableStateOf<Set<String>>(emptySet())
    private var screeningRoleHeld by mutableStateOf(false)
    private var callReminders by mutableStateOf(emptyList<CallReminder>())
    private var privateContactNotes by mutableStateOf(emptyMap<Long, String>())
    private var callNotes by mutableStateOf(emptyMap<Long, String>())
    private var pendingBackupPassword: CharArray? = null
    private val backupExportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val password = pendingBackupPassword
        pendingBackupPassword = null
        if (uri != null && password != null) runCatching {
            val bytes = PhoneBackupStore.exportEncrypted(this, phoneData, password)
            contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error(uiText("فایل برای نوشتن باز نشد."))
            Toast.makeText(this, uiText("نسخه پشتیبان رمزگذاری‌شده ذخیره شد."), Toast.LENGTH_LONG).show()
        }.onFailure { Toast.makeText(this, it.message ?: uiText("ساخت پشتیبان انجام نشد."), Toast.LENGTH_LONG).show() }
        else if (uri == null) Toast.makeText(this, uiText("ذخیره پشتیبان لغو شد."), Toast.LENGTH_SHORT).show()
        password?.fill(Char.MIN_VALUE)
    }
    private val backupImportLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val password = pendingBackupPassword
        pendingBackupPassword = null
        if (uri != null && password != null) runCatching {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error(uiText("فایل پشتیبان خوانده نشد."))
            val summary = PhoneBackupStore.restoreEncrypted(this, bytes, password, phoneData)
            refreshPhoneData()
            callReminders = CallReminderStore.read(this)
            loadNotes()
            Toast.makeText(this, uiText("بازیابی انجام شد؛ علاقه‌مندی‌ها ${summary.favorites}، مسدودها ${summary.blocked}، یادآوری‌ها ${summary.remindersCount}"), Toast.LENGTH_LONG).show()
        }.onFailure { Toast.makeText(this, it.message ?: uiText("بازیابی انجام نشد؛ رمز یا فایل را بررسی کن."), Toast.LENGTH_LONG).show() }
        else if (uri == null) Toast.makeText(this, uiText("بازیابی لغو شد."), Toast.LENGTH_SHORT).show()
        password?.fill(Char.MIN_VALUE)
    }
    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val permissionsLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshPhoneData() }
    private var pendingWriteAction: (() -> Unit)? = null
    private val writeContactsLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingWriteAction?.invoke()
        pendingWriteAction = null
    }
    private val screeningRoleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refreshBlockingState() }
    private fun exportBackup(password: String) {
        pendingBackupPassword?.fill(Char.MIN_VALUE)
        pendingBackupPassword = password.toCharArray()
        backupExportLauncher.launch("Phone-Backup.phonebackup")
    }

    private fun importBackup(password: String) {
        pendingBackupPassword?.fill(Char.MIN_VALUE)
        pendingBackupPassword = password.toCharArray()
        backupImportLauncher.launch(arrayOf("application/octet-stream", "application/*", "*/*"))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val systemLanguage = resources.configuration.locales[0].language.lowercase()
        useEnglishUi = systemLanguage != "fa"
        refreshPhoneData()
        callReminders = CallReminderStore.read(this)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (useEnglishUi) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF9FC7FF), onPrimary = Color(0xFF14202D), secondary = Color(0xFF9FC7FF), background = Color(0xFF1D2228), onBackground = Color(0xFFE4E8EE), surface = Color(0xFF262C33), onSurface = Color(0xFFE4E8EE), surfaceVariant = Color(0xFF303740), onSurfaceVariant = Color(0xFFB7BEC8))) {
                    PhoneHome(phoneData, spamNumbers, blockedNumbers, screeningRoleHeld, callReminders, privateContactNotes, callNotes, ::exportBackup, ::importBackup, ::toggleSpamNumber, ::toggleBlockedNumber, ::addBlockedNumber, ::removeBlockedNumber, ::requestCallScreeningRole, ::scheduleCallReminder, ::cancelCallReminder, ::savePrivateContactNote, ::saveCallNote, ::refreshPhoneData, ::requestPhonePermissions, ::dialNumber, ::sendSms, ::openMessenger, ::toggleFavorite, ::saveContact, ::deleteContact, ::mergeContacts)
                }
            }
        }
    }

    override fun onResume() { super.onResume(); refreshPhoneData(); callReminders = CallReminderStore.read(this); loadNotes(); refreshBlockingState() }

    private fun loadNotes() {
        privateContactNotes = CallNotesStore.readContactNotes(this)
        callNotes = CallNotesStore.readCallNotes(this)
    }
    private fun savePrivateContactNote(contactId: Long, note: String) {
        CallNotesStore.writeContactNote(this, contactId, note)
        privateContactNotes = CallNotesStore.readContactNotes(this)
        Toast.makeText(this, uiText("یادداشت مخاطب ذخیره شد"), Toast.LENGTH_SHORT).show()
    }

    private fun saveCallNote(callId: Long, note: String) {
        CallNotesStore.writeCallNote(this, callId, note)
        callNotes = CallNotesStore.readCallNotes(this)
        Toast.makeText(this, uiText("یادداشت تماس ذخیره شد"), Toast.LENGTH_SHORT).show()
    }

    private fun dialNumber(number: String) {
        if (number.isNotBlank()) startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
    }

    private fun sendSms(number: String) {
        if (number.isNotBlank()) startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)))
    }
    private fun internationalNumber(number: String): String {
        val digits = PhoneNumberMatcher.normalize(number)
        return when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> "98" + digits.drop(1)
            else -> digits
        }
    }
    private fun openMessenger(number: String, messenger: MessengerApp) {
        val value = number.trim()
        if (value.isBlank()) {
            val launchIntent = packageManager.getLaunchIntentForPackage(messenger.packageName)
            if (launchIntent != null) runCatching { startActivity(launchIntent) }
            else Toast.makeText(this, "${messenger.title}: این برنامه نصب نیست", Toast.LENGTH_SHORT).show()
            return
        }
        if (value.startsWith("__hub_search__:")) {
            val searchValue = value.removePrefix("__hub_search__:").trim()
            val launchIntent = packageManager.getLaunchIntentForPackage(messenger.packageName)
            if (launchIntent == null) {
                Toast.makeText(this, "${messenger.title}: این برنامه نصب نیست", Toast.LENGTH_SHORT).show()
                return
            }
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Messenger search", searchValue))
            Toast.makeText(this, "عبارت جست‌وجو کپی شد؛ آن را در جست‌وجوی ${messenger.title} جای‌گذاری کن.", Toast.LENGTH_LONG).show()
            runCatching { startActivity(launchIntent) }
            return
        }
        val installed = runCatching { packageManager.getPackageInfo(messenger.packageName, 0) }.isSuccess
        if (!installed) {
            Toast.makeText(this, "${messenger.title}: این برنامه نصب نیست", Toast.LENGTH_SHORT).show()
            return
        }
        val digits = internationalNumber(value)
        val isUsername = value.startsWith("@") || Regex("^[A-Za-z0-9_]{3,}$").matches(value)
        val directUri = when (messenger) {
            MessengerApp.WHATSAPP -> if (!isUsername) "https://wa.me/$digits" else null
            MessengerApp.TELEGRAM -> if (!isUsername) "tg://resolve?phone=$digits" else "https://t.me/${value.removePrefix("@")}"
            MessengerApp.EITAA -> if (isUsername) "https://eitaa.com/${value.removePrefix("@")}" else null
            MessengerApp.BALE -> if (isUsername) "https://ble.ir/${value.removePrefix("@")}" else null
            MessengerApp.RUBIKA -> if (isUsername) "https://rubika.ir/${value.removePrefix("@")}" else null
            MessengerApp.SOROUSH -> if (isUsername) "https://splus.ir/${value.removePrefix("@")}" else null
            else -> null
        }
        if (directUri != null) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(directUri)).setPackage(messenger.packageName)
            if (intent.resolveActivity(packageManager) != null) {
                runCatching { startActivity(intent) }.onFailure {
                    Toast.makeText(this, "بازکردن گفت‌وگو در ${messenger.title} ممکن نشد.", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "این نسخه از ${messenger.title} لینک مستقیم چت را نمی‌پذیرد.", Toast.LENGTH_LONG).show()
            }
            return
        }
        if (messenger == MessengerApp.WHATSAPP || messenger == MessengerApp.TELEGRAM) {
            Toast.makeText(this, "شماره یا شناسه کاربری معتبر وارد کن.", Toast.LENGTH_SHORT).show()
            return
        }

        // Other messengers do not expose a verified public deep link here.
        // Never recurse with a username when no direct URI exists.
        val supportsUsernameDeepLink = messenger == MessengerApp.EITAA ||
            messenger == MessengerApp.BALE ||
            messenger == MessengerApp.RUBIKA ||
            messenger == MessengerApp.SOROUSH
        if (!supportsUsernameDeepLink) {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Messenger contact", value))
            val launchIntent = packageManager.getLaunchIntentForPackage(messenger.packageName)
            if (launchIntent != null) runCatching { startActivity(launchIntent) }
            Toast.makeText(this, "شناسه کپی شد؛ برنامه باز شد. این پیام‌رسان فعلاً لینک مستقیم چت ندارد.", Toast.LENGTH_LONG).show()
            return
        }

        val key = "messenger_username_${messenger.name}_${PhoneNumberMatcher.normalize(value)}"
        val prefs = getSharedPreferences("phone_local", Context.MODE_PRIVATE)
        val savedUsername = prefs.getString(key, null)
        if (!savedUsername.isNullOrBlank()) {
            openMessenger(savedUsername, messenger)
            return
        }
        val input = android.widget.EditText(this).apply {
            hint = "شناسه کاربری بدون @"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("شناسه ${messenger.title}")
            .setMessage("برای ورود مستقیم به چت، شناسه کاربری این مخاطب را وارد کن. این شناسه فقط روی همین گوشی ذخیره می‌شود.")
            .setView(input)
            .setNegativeButton("بعداً", null)
            .setPositiveButton("ذخیره و بازکردن") { _, _ ->
                val username = input.text.toString().trim().removePrefix("@")
                if (username.isNotBlank()) {
                    prefs.edit().putString(key, username).apply()
                    openMessenger(username, messenger)
                } else {
                    Toast.makeText(this, "شناسه کاربری وارد نشده است.", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }
    private fun requestPhonePermissions() {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.READ_CONTACTS)
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.READ_CALL_LOG)
        }
        if (needed.isNotEmpty()) permissionsLauncher.launch(needed.toTypedArray())
    }


    private fun withWriteContacts(action: () -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) action()
        else {
            pendingWriteAction = action
            writeContactsLauncher.launch(Manifest.permission.WRITE_CONTACTS)
        }
    }

    private fun saveContact(contactId: Long?, name: String, numbers: List<String>, photoUri: String?, emails: List<String>, company: String, jobTitle: String, address: String, note: String, categories: List<String>) {
        withWriteContacts {
            runCatching {
                val photo = photoUri?.let { uri -> contentResolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() } }
                    ?.let(::compressContactPhoto)
                ContactWriter.save(contentResolver, contactId, name, numbers, photo, emails, company, jobTitle, address, note)
                refreshPhoneData()
                val savedId = contactId ?: phoneData.contacts.firstOrNull { it.name == name && it.numbers.any { n -> numbers.any { candidate -> PhoneNumberMatcher.normalize(candidate) == PhoneNumberMatcher.normalize(n) } } }?.id
                if (savedId != null) {
                    getSharedPreferences("phone_local", Context.MODE_PRIVATE).edit()
                        .putStringSet("contact_categories_$savedId", categories.toSet()).apply()
                }
                refreshPhoneData()
                Toast.makeText(this, uiText("مخاطب ذخیره شد"), Toast.LENGTH_SHORT).show()
            }.onFailure { Toast.makeText(this, uiText("ذخیره مخاطب انجام نشد"), Toast.LENGTH_LONG).show() }
        }
    }

    private fun compressContactPhoto(bytes: ByteArray): ByteArray? = runCatching {
        val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val maxSide = 640
        val scale = minOf(1f, maxSide.toFloat() / maxOf(source.width, source.height))
        val bitmap = if (scale < 1f) Bitmap.createScaledBitmap(source, (source.width * scale).toInt().coerceAtLeast(1), (source.height * scale).toInt().coerceAtLeast(1), true) else source
        ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output)
            if (bitmap !== source) bitmap.recycle()
            source.recycle()
            output.toByteArray()
        }
    }.getOrNull()

    private fun deleteContact(contactId: Long) {
        withWriteContacts {
            runCatching {
                ContactWriter.delete(contentResolver, contactId)
                CallNotesStore.deleteContactNote(this, contactId)
                privateContactNotes = CallNotesStore.readContactNotes(this)
                favoriteIds = favoriteIds - contactId
                getSharedPreferences("phone_local", Context.MODE_PRIVATE).edit()
                    .remove("contact_categories_$contactId")
                    .putStringSet("favorite_contact_ids", favoriteIds.map { it.toString() }.toSet()).apply()
                refreshPhoneData()
            }
                .onFailure { Toast.makeText(this, uiText("حذف مخاطب انجام نشد"), Toast.LENGTH_LONG).show() }
        }
    }

    private fun mergeContacts(firstId: Long, secondId: Long) {
        withWriteContacts {
            runCatching {
                ContactWriter.merge(contentResolver, firstId, secondId)
                CallNotesStore.mergeContactNotes(this, firstId, secondId)
                privateContactNotes = CallNotesStore.readContactNotes(this)
                val updated = favoriteIds.toMutableSet()
                if (updated.remove(secondId)) updated.add(firstId)
                val prefs = getSharedPreferences("phone_local", Context.MODE_PRIVATE)
                val mergedCategories = (prefs.getStringSet("contact_categories_$firstId", emptySet()).orEmpty() +
                    prefs.getStringSet("contact_categories_$secondId", emptySet()).orEmpty()).toSet()
                prefs.edit().remove("contact_categories_$secondId")
                    .putStringSet("contact_categories_$firstId", mergedCategories).apply()
                favoriteIds = updated
                getSharedPreferences("phone_local", Context.MODE_PRIVATE).edit()
                    .putStringSet("favorite_contact_ids", updated.map { it.toString() }.toSet()).apply()
                refreshPhoneData()
            }
                .onFailure { Toast.makeText(this, uiText("ادغام مخاطبین انجام نشد"), Toast.LENGTH_LONG).show() }
        }
    }

    private fun toggleFavorite(contactId: Long) {
        val updated = favoriteIds.toMutableSet().apply { if (!add(contactId)) remove(contactId) }
        favoriteIds = updated
        getSharedPreferences("phone_local", Context.MODE_PRIVATE).edit()
            .putStringSet("favorite_contact_ids", updated.map { it.toString() }.toSet()).apply()
        refreshPhoneData()
    }

    private fun scheduleCallReminder(number: String, name: String, triggerAt: Long) {
        if (number.isBlank() || triggerAt <= System.currentTimeMillis()) return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        runCatching {
            CallReminderStore.schedule(this, number, name, triggerAt)
            callReminders = CallReminderStore.read(this)
            Toast.makeText(this, uiText("یادآوری تماس تنظیم شد"), Toast.LENGTH_SHORT).show()
        }.onFailure { Toast.makeText(this, uiText("تنظیم یادآوری انجام نشد"), Toast.LENGTH_LONG).show() }
    }

    private fun cancelCallReminder(id: Long) {
        CallReminderStore.cancel(this, id)
        callReminders = CallReminderStore.read(this)
    }

    private fun refreshBlockingState() {
        blockedNumbers = BlockedNumberStore.read(this)
        screeningRoleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        } else false
    }

    private fun requestCallScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                screeningRoleLauncher.launch(manager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
            }
        } else {
            Toast.makeText(this, uiText("مسدودسازی خودکار به نسخه جدیدتر اندروید نیاز دارد."), Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleBlockedNumber(number: String) {
        val normalized = PhoneNumberMatcher.normalize(number)
        if (normalized.isBlank()) return
        val wasBlocked = normalized in blockedNumbers
        blockedNumbers = if (wasBlocked) BlockedNumberStore.remove(this, normalized) else BlockedNumberStore.add(this, normalized)
        Toast.makeText(this, if (wasBlocked) uiText("مسدودسازی شماره لغو شد") else uiText("شماره به فهرست مسدودها اضافه شد"), Toast.LENGTH_SHORT).show()
    }

    private fun addBlockedNumber(number: String) {
        val normalized = PhoneNumberMatcher.normalize(number)
        if (normalized.isBlank()) return
        blockedNumbers = BlockedNumberStore.add(this, normalized)
        Toast.makeText(this, uiText("شماره به فهرست مسدودها اضافه شد"), Toast.LENGTH_SHORT).show()
    }

    private fun removeBlockedNumber(number: String) {
        blockedNumbers = BlockedNumberStore.remove(this, number)
        Toast.makeText(this, uiText("شماره از فهرست مسدودها خارج شد"), Toast.LENGTH_SHORT).show()
    }

    private fun toggleSpamNumber(number: String) {
        val normalized = PhoneNumberMatcher.normalize(number)
        if (normalized.isBlank()) return
        spamNumbers = SpamNumberStore.toggle(this, normalized)
        Toast.makeText(this, if (normalized in spamNumbers) uiText("شماره به فهرست مزاحم‌ها اضافه شد") else uiText("گزارش مزاحمت لغو شد"), Toast.LENGTH_SHORT).show()
    }

    private fun refreshPhoneData() {
        spamNumbers = SpamNumberStore.read(this)
        refreshBlockingState()
        loadNotes()
        favoriteIds = getSharedPreferences("phone_local", Context.MODE_PRIVATE)
            .getStringSet("favorite_contact_ids", emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }.toSet()
        contactCategories = getSharedPreferences("phone_local", Context.MODE_PRIVATE).all
            .filterKeys { it.startsWith("contact_categories_") }
            .mapNotNull { (key, value) -> key.removePrefix("contact_categories_").toLongOrNull()?.let { id ->
                id to (value as? Set<*>)?.filterIsInstance<String>()?.toSet().orEmpty()
            } }.toMap()
        val contactsAllowed = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val callsAllowed = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
        val savedFavorites = favoriteIds
        val savedCategories = contactCategories
        phoneDataRefreshJob?.cancel()
        phoneDataRefreshJob = lifecycleScope.launch {
            val refreshed = withContext(Dispatchers.IO) {
                PhoneData(
                    contacts = if (contactsAllowed) PhoneDataReader.readContacts(contentResolver, savedFavorites, savedCategories) else emptyList(),
                    calls = if (callsAllowed) PhoneDataReader.readCalls(contentResolver) else emptyList(),
                    canReadContacts = contactsAllowed,
                    canReadCalls = callsAllowed
                )
            }
            if (!isFinishing && !isDestroyed) phoneData = refreshed
        }
    }

}

private enum class PhoneTab { KEYPAD, RECENTS, CONTACTS, MESSENGERS, DISCOVERY }
private enum class CallFilter(val title: String, val type: Int?) {
    ALL("همه", null),
    MISSED("از دست‌رفته", android.provider.CallLog.Calls.MISSED_TYPE),
    INCOMING("ورودی", android.provider.CallLog.Calls.INCOMING_TYPE),
    OUTGOING("خروجی", android.provider.CallLog.Calls.OUTGOING_TYPE)
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PhoneHome(data: PhoneData, spamNumbers: Set<String>, blockedNumbers: Set<String>, screeningRoleHeld: Boolean, callReminders: List<CallReminder>, privateContactNotes: Map<Long, String>, callNotes: Map<Long, String>, onExportBackup: (String) -> Unit, onImportBackup: (String) -> Unit, onToggleSpam: (String) -> Unit, onToggleBlocked: (String) -> Unit, onAddBlocked: (String) -> Unit, onRemoveBlocked: (String) -> Unit, onRequestScreeningRole: () -> Unit, onScheduleReminder: (String, String, Long) -> Unit, onCancelReminder: (Long) -> Unit, onSaveContactNote: (Long, String) -> Unit, onSaveCallNote: (Long, String) -> Unit, onRefresh: () -> Unit, onRequestPermissions: () -> Unit, onDial: (String) -> Unit, onSms: (String) -> Unit, onOpenMessenger: (String, MessengerApp) -> Unit, onToggleFavorite: (Long) -> Unit, onSaveContact: (Long?, String, List<String>, String?, List<String>, String, String, String, String, List<String>) -> Unit, onDeleteContact: (Long) -> Unit, onMergeContacts: (Long, Long) -> Unit) {
    val context = LocalContext.current
    val recordingRevision = CallRecordingManager.revision
    var tab by remember { mutableStateOf(PhoneTab.RECENTS) }
    var number by remember { mutableStateOf("") }
    var contactQuery by remember { mutableStateOf("") }
    var recentFiltersExpanded by remember { mutableStateOf(false) }
    var recentCallsExpanded by remember { mutableStateOf(false) }
    var contactSearchExpanded by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(CallFilter.ALL) }
    var expandedGroup by remember { mutableStateOf<String?>(null) }
    var statsPeriod by remember { mutableStateOf(CallStatsPeriod.TODAY) }
    var statsNumberFilter by remember { mutableStateOf<CallStatsContact?>(null) }
    var statsScopeActive by remember { mutableStateOf(false) }
    var selectedContact by remember { mutableStateOf<PhoneContact?>(null) }
    var selectedCall by remember { mutableStateOf<RecentCall?>(null) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var contactFilter by remember { mutableStateOf("all") }
    var contactSort by remember { mutableStateOf("name") }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var editorContact by remember { mutableStateOf<PhoneContact?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var deleteConfirmation by remember { mutableStateOf<PhoneContact?>(null) }
    var showDuplicates by remember { mutableStateOf(false) }
    var reminderTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showReminders by remember { mutableStateOf(false) }
    var showBlockedNumbers by remember { mutableStateOf(false) }
    var backupMenuExpanded by remember { mutableStateOf(false) }
    var topMenuExpanded by remember { mutableStateOf(false) }
    var backupDialogMode by remember { mutableStateOf<String?>(null) }
    var backupPassword by remember { mutableStateOf("") }
    var backupConfirmPassword by remember { mutableStateOf("") }
    var backupDialogError by remember { mutableStateOf<String?>(null) }
    var noteTarget by remember { mutableStateOf<PhoneNoteTarget?>(null) }

    BackHandler(enabled = true) {
        when {
            selectedCall != null -> selectedCall = null
            selectedContact != null -> selectedContact = null
            tab == PhoneTab.CONTACTS && contactSearchExpanded -> { contactSearchExpanded = false; contactQuery = "" }
            tab != PhoneTab.RECENTS -> { tab = PhoneTab.RECENTS; filter = CallFilter.ALL; statsNumberFilter = null; statsScopeActive = false }
            else -> { /* Stay on Home instead of exiting the dialer. */ }
        }
    }

    val matches = remember(data.contacts, number) {
        if (number.isBlank()) emptyList() else data.contacts.filter { PhoneNumberMatcher.matches(it.name, it.numbers.joinToString(" "), number) }.take(5)
    }
    val frequent = remember(data.contacts, data.calls) {
        val counts = data.calls.groupingBy { PhoneNumberMatcher.normalize(it.number) }.eachCount()
        data.contacts.filter { contact -> contact.numbers.any { (counts[PhoneNumberMatcher.normalize(it)] ?: 0) > 0 } }
            .sortedByDescending { contact -> contact.numbers.sumOf { counts[PhoneNumberMatcher.normalize(it)] ?: 0 } }.take(4)
    }
    val availableCategories = remember(data.contacts) {
        data.contacts.flatMap { it.categories }.distinct().sorted()
    }
    val callStats = remember(data.calls) {
        val counts = mutableMapOf<String, Int>()
        val latest = mutableMapOf<String, Long>()
        data.calls.forEach { call ->
            val key = PhoneNumberMatcher.normalize(call.number)
            if (key.isNotBlank()) {
                counts[key] = (counts[key] ?: 0) + 1
                latest[key] = maxOf(latest[key] ?: 0L, call.dateMillis)
            }
        }
        counts to latest
    }
    val contacts = remember(data.contacts, contactQuery, selectedCategory, contactFilter, contactSort, showFavoritesOnly, callStats) {
        val filtered = data.contacts.filter { contact ->
            val matchesQuery = ContactSearch.matches(contact, contactQuery)
            val hasExtraInfo = contact.emails.isNotEmpty() || contact.company.isNotBlank() ||
                contact.jobTitle.isNotBlank() || contact.address.isNotBlank() || contact.note.isNotBlank() ||
                contact.categories.isNotEmpty()
            matchesQuery &&
                (selectedCategory == null || contact.categories.any { it.equals(selectedCategory, ignoreCase = true) }) &&
                (!showFavoritesOnly || contact.isFavorite) &&
                when (contactFilter) {
                    "no_phone" -> contact.numbers.isEmpty()
                    "incomplete" -> !hasExtraInfo
                    else -> true
                }
        }
        val counts = callStats.first
        val latest = callStats.second
        when (contactSort) {
            "company" -> filtered.sortedWith(compareBy<PhoneContact> { it.company.isBlank() }.thenBy { it.company.lowercase() }.thenBy { it.name.lowercase() })
            "last_call" -> filtered.sortedByDescending { contact -> contact.numbers.maxOfOrNull { latest[PhoneNumberMatcher.normalize(it)] ?: 0L } ?: 0L }
            "most_calls" -> filtered.sortedByDescending { contact -> contact.numbers.sumOf { counts[PhoneNumberMatcher.normalize(it)] ?: 0 } }
            else -> filtered.sortedBy { it.name.lowercase() }
        }
    }
    val stats = remember(data.calls, statsPeriod) { calculateCallStatistics(data.calls, statsPeriod) }
    val statsStart = callStatsStartMillis(statsPeriod)
    val groups = remember(data.calls, filter, statsNumberFilter, statsScopeActive, statsStart) {
        data.calls.filter { (filter.type == null || it.type == filter.type) &&
            (!statsScopeActive || (it.dateMillis >= statsStart && it.dateMillis <= System.currentTimeMillis())) &&
            (statsNumberFilter == null || PhoneNumberMatcher.normalize(it.number) == statsNumberFilter?.number) }
            .groupBy { PhoneNumberMatcher.normalize(it.number).ifBlank { "unknown-" + it.id } }
            .map { entry -> entry.key to entry.value.sortedByDescending { it.dateMillis } }
            .sortedByDescending { it.second.firstOrNull()?.dateMillis ?: 0L }
    }

    Scaffold(
        containerColor = if (tab == PhoneTab.KEYPAD && selectedContact == null && selectedCall == null) Color(0xFF1D2228) else Color(0xFF1D2228),
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF171C22), contentColor = Color(0xFFD8DDE5)) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFFE6EDF7), selectedTextColor = Color(0xFFE6EDF7),
                    indicatorColor = Color(0xFF3B4B5D), unselectedIconColor = Color(0xFFBBC3CE),
                    unselectedTextColor = Color(0xFFBBC3CE)
                )
                NavigationBarItem(tab == PhoneTab.RECENTS && selectedContact == null && selectedCall == null,
                    { tab = PhoneTab.RECENTS; selectedContact = null; selectedCall = null },
                    icon = { Icon(Icons.Default.History, null) }, label = { Text(uiText("خانه")) }, colors = navColors)
                NavigationBarItem(tab == PhoneTab.CONTACTS || selectedContact != null,
                    { tab = PhoneTab.CONTACTS; selectedContact = null; selectedCall = null },
                    icon = { Icon(Icons.Default.Contacts, null) }, label = { Text(uiText("مخاطبین")) }, colors = navColors)
                NavigationBarItem(tab == PhoneTab.MESSENGERS && selectedContact == null && selectedCall == null,
                    { tab = PhoneTab.MESSENGERS; selectedContact = null; selectedCall = null },
                    icon = { Text("✉", fontSize = 18.sp) }, label = { Text("پیام‌رسان‌ها") }, colors = navColors)

            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)
            .then(if (tab == PhoneTab.KEYPAD && selectedContact == null && selectedCall == null) Modifier else Modifier.padding(horizontal = 20.dp, vertical = 14.dp))) {
            if (!(tab == PhoneTab.KEYPAD && selectedContact == null && selectedCall == null)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        selectedCall?.let { it.name ?: it.number.toEnglishDigits().ifBlank { uiText("شماره ناشناس") } } ?: selectedContact?.name ?: uiText("تلفن"),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE4E8EE),
                        maxLines = 1
                    )
                    if (selectedContact == null && selectedCall == null) {
                        Text(
                            if (tab == PhoneTab.KEYPAD) uiText("تماس سریع و آسان") else if (tab == PhoneTab.RECENTS) uiText("تماس‌های اخیر") else if (tab == PhoneTab.DISCOVERY) uiText("جست‌وجوی افراد و کسب‌وکارها") else if (tab == PhoneTab.MESSENGERS) uiText("ارتباط در پیام‌رسان‌ها") else uiText("دفترچه تلفن"),
                            fontSize = 11.sp,
                            color = Color(0xFF9CA5B1)
                        )
                    }
                }
                if (tab != PhoneTab.DISCOVERY && (tab != PhoneTab.CONTACTS || selectedContact != null || selectedCall != null)) {
                    Surface(shape = CircleShape, color = Color(0xFF262C33), onClick = {
                        when {
                            selectedCall != null -> selectedCall = null
                            selectedContact != null -> selectedContact = null
                            tab == PhoneTab.CONTACTS -> { contactSearchExpanded = !contactSearchExpanded; if (!contactSearchExpanded) contactQuery = "" }
                            else -> tab = PhoneTab.CONTACTS
                        }
                    }) {
                        Icon(if (selectedCall != null || selectedContact != null) Icons.Default.ArrowBack else Icons.Default.Search, uiText(if (selectedCall != null || selectedContact != null) "بازگشت" else "جست‌وجو"), Modifier.padding(11.dp), tint = Color(0xFFB7BEC8))
                    }
                    Spacer(Modifier.width(7.dp))
                }
                Box {
                    Surface(shape = CircleShape, color = Color(0xFF262C33), onClick = { topMenuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, uiText("منو"), Modifier.padding(11.dp), tint = Color(0xFFB7BEC8))
                    }
                    DropdownMenu(expanded = topMenuExpanded, onDismissRequest = { topMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text(uiText("به‌روزرسانی")) }, onClick = { topMenuExpanded = false; onRefresh() })
                        DropdownMenuItem(text = { Text(uiText("یادآوری‌ها")) }, onClick = { topMenuExpanded = false; showReminders = true })
                        DropdownMenuItem(text = { Text(uiText("شماره‌های مسدود")) }, onClick = { topMenuExpanded = false; showBlockedNumbers = true })
                        DropdownMenuItem(text = { Text(uiText("ساخت نسخه پشتیبان")) }, onClick = { topMenuExpanded = false; backupDialogMode = "export"; backupPassword = ""; backupConfirmPassword = ""; backupDialogError = null })
                        DropdownMenuItem(text = { Text(uiText("بازیابی نسخه پشتیبان")) }, onClick = { topMenuExpanded = false; backupDialogMode = "import"; backupPassword = ""; backupConfirmPassword = ""; backupDialogError = null })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            }
            if (!(tab == PhoneTab.KEYPAD && selectedContact == null && selectedCall == null) && (!data.canReadContacts || !data.canReadCalls)) {
                Surface(color = Color(0xFF303F3A), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().clickable(onClick = onRequestPermissions).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(uiText("برای نمایش مخاطبین و تماس‌ها، دسترسی‌های لازم را فعال کنید."), Modifier.weight(1f), fontSize = 12.sp)
                        Text(uiText("فعال‌سازی"), color = Color(0xFF176B50), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (selectedCall != null) {
                val currentCall = selectedCall!!
                CallDetails(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    call = currentCall,
                    contact = data.contacts.firstOrNull { contact -> contact.numbers.any { PhoneNumberMatcher.normalize(it) == PhoneNumberMatcher.normalize(currentCall.number) } },
                    recordings = remember(currentCall.number, recordingRevision) {
                        val matched = data.contacts.firstOrNull { contact -> contact.numbers.any { PhoneNumberMatcher.normalize(it) == PhoneNumberMatcher.normalize(currentCall.number) } }
                        CallRecordingManager.recordingsFor(context, matched?.numbers ?: listOf(currentCall.number))
                    },
                    note = callNotes[currentCall.id].orEmpty(),
                    contactCalls = data.calls.filter { PhoneNumberMatcher.normalize(it.number) == PhoneNumberMatcher.normalize(currentCall.number) }.sortedByDescending { it.dateMillis },
                    isBlocked = PhoneNumberMatcher.normalize(currentCall.number) in blockedNumbers,
                    isSpam = PhoneNumberMatcher.normalize(currentCall.number) in spamNumbers,
                    onCall = onDial, onSms = onSms, onOpenMessenger = onOpenMessenger,
                    onEditNote = { noteTarget = PhoneNoteTarget(false, currentCall.id, uiText(currentCall.typeLabel) + " · " + currentCall.dateLabel.toEnglishDigits(), callNotes[currentCall.id].orEmpty()) },
                    onReminder = { reminderTarget = currentCall.number to (currentCall.name ?: currentCall.number) },
                    onToggleBlocked = { onToggleBlocked(currentCall.number) },
                    onToggleSpam = { onToggleSpam(currentCall.number) }
                )
            } else if (selectedContact != null) {
                val currentContact = selectedContact!!
                val normalizedContactNumbers = remember(currentContact.id, currentContact.numbers) {
                    currentContact.numbers.map(PhoneNumberMatcher::normalize).filter(String::isNotBlank).toSet()
                }
                val contactCalls = remember(data.calls, normalizedContactNumbers) {
                    data.calls.filter { PhoneNumberMatcher.normalize(it.number) in normalizedContactNumbers }
                        .sortedByDescending { it.dateMillis }
                }
                val contactRecordings by produceState(
                    initialValue = emptyList<CallRecording>(),
                    currentContact.id,
                    recordingRevision
                ) {
                    value = withContext(Dispatchers.IO) {
                        CallRecordingManager.recordingsFor(context, currentContact.numbers)
                    }
                }
                ContactDetails(
                    contact = currentContact,
                    calls = contactCalls,
                    recordings = contactRecordings,
                    blockedNumbers = blockedNumbers,
                    onToggleBlocked = onToggleBlocked,
                    onCall = onDial,
                    onSms = onSms,
                    onOpenMessenger = onOpenMessenger,
                    privateNote = privateContactNotes[currentContact.id].orEmpty(),
                    callNotes = callNotes,
                    onEditPrivateNote = { noteTarget = PhoneNoteTarget(true, currentContact.id, currentContact.name, privateContactNotes[currentContact.id].orEmpty()) },
                    onEditCallNote = { call -> noteTarget = PhoneNoteTarget(false, call.id, uiText(call.typeLabel) + " · " + call.dateLabel.toEnglishDigits(), callNotes[call.id].orEmpty()) },
                    onToggleFavorite = {
                        onToggleFavorite(currentContact.id)
                        selectedContact = currentContact.copy(isFavorite = !currentContact.isFavorite)
                    },
                    onEdit = { editorContact = currentContact; editorOpen = true },
                    onDelete = { deleteConfirmation = currentContact }
                )
            } else when (tab) {
                PhoneTab.MESSENGERS -> MessengerHubScreen(data.contacts, onOpenMessenger)
                PhoneTab.DISCOVERY -> {
                    PhoneDiscoveryScreen { name, numbers, emails, company, jobTitle, sourceUrl ->
                        onSaveContact(null, name, numbers, null, emails, company, jobTitle, "", "منبع عمومی: " + sourceUrl, listOf("کشف هوشمند"))
                    }
                }
                PhoneTab.KEYPAD -> BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val panelHeight = (maxHeight * 0.60f).coerceIn(360.dp, 500.dp)
                    val suggestions = if (number.isBlank()) frequent else matches
                    Column(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 8.dp)) {
                            Text(uiText("پیشنهادها"), Modifier.padding(start = 16.dp, bottom = 12.dp), color = Color(0xFF9FC7FF), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            if (suggestions.isNotEmpty()) {
                                LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp), contentPadding = PaddingValues(bottom = 6.dp)) {
                                    items(suggestions, key = { it.id }) { contact ->
                                        Surface(onClick = { selectedContact = contact }, modifier = Modifier.fillMaxWidth().height(78.dp), color = Color(0xFF262C33), shape = RoundedCornerShape(15.dp)) {
                                            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                val avatarColors = listOf(Color(0xFF9C075C), Color(0xFF854000), Color(0xFF006B79), Color(0xFF6550A5))
                                                Box(Modifier.size(52.dp).background(avatarColors[contact.name.hashCode().ushr(1) % avatarColors.size], CircleShape), contentAlignment = Alignment.Center) {
                                                    Text(contact.name.firstOrNull()?.toString() ?: "?", color = Color(0xFF262C33), fontSize = 25.sp)
                                                }
                                                Spacer(Modifier.width(15.dp))
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Text(contact.name, color = Color(0xFFE4E8EE), fontSize = 16.sp, maxLines = 1)
                                                    Text(uiText("موبایل") + " " + (contact.numbers.firstOrNull() ?: "").toEnglishDigits(), color = Color(0xFFB7BEC8), fontSize = 13.sp, maxLines = 1)
                                                }
                                                IconButton(onClick = { onDial(contact.numbers.firstOrNull().orEmpty()) }) {
                                                    Icon(Icons.Default.Call, uiText("تماس"), tint = Color(0xFFBFC7D2), modifier = Modifier.size(23.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (number.isNotBlank()) {
                                Text(uiText("مخاطبی با این شماره پیدا نشد"), Modifier.fillMaxWidth().padding(top = 24.dp), color = Color(0xFF9CA5B1), fontSize = 13.sp, textAlign = TextAlign.Center)
                            } else Spacer(Modifier.weight(1f))
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Surface(Modifier.fillMaxWidth().height(panelHeight), color = Color(0xFF252B32), shape = RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp), shadowElevation = 8.dp) {
                                Column(Modifier.fillMaxSize().padding(horizontal = 13.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.weight(1f))
                                        Text(number.toEnglishDigits(), Modifier.weight(7f), textAlign = TextAlign.Center, color = Color(0xFFE9EDF2), fontSize = if (number.isEmpty()) 22.sp else 26.sp, maxLines = 1)
                                        IconButton(onClick = { if (number.isNotEmpty()) number = number.dropLast(1) }, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Backspace, uiText("پاک کردن"), tint = Color(0xFF8F98A4))
                                        }
                                    }
                                    val keys = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#"))
                                    val letters = mapOf("1" to "•", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "0" to "+")
                                    keys.forEach { row ->
                                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                            row.forEach { key ->
                                                Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 3.dp).background(Color(0xFF101419), RoundedCornerShape(50))
                                                    .combinedClickable(onClick = { number += key }, onLongClick = { if (key == "0") number += "+" }),
                                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                                    Text(key, color = Color(0xFFE5E9EF), fontSize = 27.sp)
                                                    letters[key]?.let { Text(it, color = Color(0xFFC0C6CE), fontSize = 10.sp, letterSpacing = 0.5.sp) }
                                                }
                                            }
                                        }
                                    }
                                    Button(onClick = { onDial(number) }, enabled = number.isNotBlank(), modifier = Modifier.padding(top = 7.dp).width(150.dp).height(66.dp), shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF59BC79), contentColor = Color(0xFF14251B), disabledContainerColor = Color(0xFF3B7750), disabledContentColor = Color(0xFFB7C9BC))) {
                                        Icon(Icons.Default.Call, uiText("تماس"), modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Text(uiText("تماس"), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
                PhoneTab.RECENTS -> {
                    Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(uiText("تماس‌های اخیر"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                                    Text(uiText("مرور تماس‌ها و ارتباطات"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                                }
                                TextButton(onClick = { recentFiltersExpanded = !recentFiltersExpanded }) {
                                    Text(if (recentFiltersExpanded) uiText("بستن فیلتر") else uiText("فیلتر"), fontSize = 11.sp)
                                }
                                TextButton(onClick = {
                                    recentCallsExpanded = !recentCallsExpanded
                                    if (!recentCallsExpanded) recentFiltersExpanded = false
                                }) {
                                    Text(if (recentCallsExpanded) "⌃ " + uiText("بستن امکانات") else "⌄ " + uiText("امکانات تماس"), fontSize = 11.sp)
                                }
                                Box {
                                    Surface(shape = CircleShape, color = Color(0xFF303740), onClick = { backupMenuExpanded = true }) {
                                        Icon(Icons.Default.MoreVert, uiText("پشتیبان‌گیری و بازیابی"), Modifier.padding(9.dp), tint = Color(0xFFB7BEC8))
                                    }
                                    DropdownMenu(expanded = backupMenuExpanded, onDismissRequest = { backupMenuExpanded = false }) {
                                        DropdownMenuItem(text = { Text(uiText("ساخت نسخه پشتیبان")) }, onClick = { backupMenuExpanded = false; backupDialogMode = "export"; backupPassword = ""; backupConfirmPassword = ""; backupDialogError = null })
                                        DropdownMenuItem(text = { Text(uiText("بازیابی نسخه پشتیبان")) }, onClick = { backupMenuExpanded = false; backupDialogMode = "import"; backupPassword = ""; backupConfirmPassword = ""; backupDialogError = null })
                                    }
                                }
                            }
                            if (recentCallsExpanded) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(Modifier.weight(1f).clickable { showReminders = true }, color = Color(0xFF303740), shape = RoundedCornerShape(13.dp)) {
                                    Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("◷", color = Color(0xFF9FC7FF), fontSize = 17.sp)
                                        Spacer(Modifier.width(7.dp))
                                        Text(uiText("یادآوری‌ها") + " · " + callReminders.size, color = Color(0xFFD8DDE5), fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                                Surface(Modifier.weight(1f).clickable { showBlockedNumbers = true }, color = Color(0xFF303740), shape = RoundedCornerShape(13.dp)) {
                                    Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("⊘", color = Color(0xFFFF8585), fontSize = 17.sp)
                                        Spacer(Modifier.width(7.dp))
                                        Text(uiText("مسدودها") + " · " + blockedNumbers.size, color = Color(0xFFD8DDE5), fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (data.canReadCalls) CallStatisticsPanel(
                        stats = stats,
                        period = statsPeriod,
                        onPeriodChange = { statsPeriod = it },
                        onShowAll = { filter = CallFilter.ALL; statsNumberFilter = null; statsScopeActive = true; expandedGroup = null },
                        onShowIncoming = { filter = CallFilter.INCOMING; statsNumberFilter = null; statsScopeActive = true; expandedGroup = null },
                        onShowOutgoing = { filter = CallFilter.OUTGOING; statsNumberFilter = null; statsScopeActive = true; expandedGroup = null },
                        onShowMissed = { filter = CallFilter.MISSED; statsNumberFilter = null; statsScopeActive = true; expandedGroup = null },
                        onSelectNumber = { statsNumberFilter = it; filter = CallFilter.ALL; statsScopeActive = true; expandedGroup = null }
                    )
                    statsNumberFilter?.let { selected ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(uiText("فیلتر مخاطب: ${selected.name}"), Modifier.weight(1f), fontSize = 11.sp, color = Color(0xFF176B50), maxLines = 1)
                            TextButton(onClick = { statsNumberFilter = null }) { Text(uiText("حذف فیلتر"), fontSize = 10.sp) }
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    if (recentFiltersExpanded) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            CallFilter.entries.forEach { item ->
                                FilterChip(selected = filter == item, onClick = { filter = item; statsNumberFilter = null; statsScopeActive = true; expandedGroup = null },
                                    label = { Text(uiText(item.title), fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (!data.canReadCalls) PermissionEmpty(uiText("برای دیدن تاریخچه تماس‌ها، دسترسی تماس‌ها را فعال کنید."), onRequestPermissions)
                    else if (groups.isEmpty()) EmptySection(uiText("تماسی پیدا نشد"), uiText("در این دسته‌بندی تماسی ثبت نشده است."))
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(groups, key = { it.first }) { entry ->
                            val key = entry.first
                            val calls = entry.second
                            val latest = calls.first()
                            Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(16.dp)) {
                                Column {
                                    val recentContact = data.contacts.firstOrNull { contact ->
                                        contact.numbers.any { PhoneNumberMatcher.normalize(it) == PhoneNumberMatcher.normalize(latest.number) }
                                    }
                                    var actionsExpanded by remember(key) { mutableStateOf(false) }
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable { selectedCall = latest; expandedGroup = null }
                                            .padding(horizontal = 13.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ContactAvatar(recentContact?.photoUri, latest.name ?: latest.number, 46)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                latest.name ?: latest.number.toEnglishDigits().ifBlank { uiText("شماره ناشناس") },
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFE4E8EE),
                                                maxLines = 1
                                            )
                                            Text(
                                                uiText(latest.typeLabel) + "  •  " + latest.dateLabel.toEnglishDigits() +
                                                    if (calls.size > 1) "  •  " + calls.size + uiText(" تماس") else "",
                                                color = Color(0xFF9CA5B1), fontSize = 11.sp, maxLines = 1
                                            )
                                            if (latest.name != null) Text(latest.number.toEnglishDigits(), color = Color(0xFF9CA5B1), fontSize = 11.sp)
                                            if (PhoneNumberMatcher.normalize(latest.number) in blockedNumbers) {
                                                Text(uiText("شماره در فهرست مسدودهاست"), color = Color(0xFFD04B4B), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            if (PhoneNumberMatcher.normalize(latest.number) in spamNumbers) {
                                                Text(uiText("⚠ شماره گزارش‌شده به‌عنوان مزاحم"), color = Color(0xFFD64545), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        IconButton(onClick = { onDial(latest.number) }) {
                                            Icon(Icons.Default.Call, uiText("تماس مجدد"), tint = Color(0xFF20A66A))
                                        }
                                        Box {
                                            IconButton(onClick = { actionsExpanded = true }) {
                                                Icon(Icons.Default.MoreVert, uiText("منو"), tint = Color(0xFFB7BEC8))
                                            }
                                            DropdownMenu(expanded = actionsExpanded, onDismissRequest = { actionsExpanded = false }) {
                                                DropdownMenuItem(
                                                    text = { Text(uiText("یادآوری")) },
                                                    onClick = { actionsExpanded = false; reminderTarget = latest.number to (latest.name ?: latest.number) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (callNotes[latest.id].isNullOrBlank()) uiText("یادداشت") else uiText("ویرایش یادداشت")) },
                                                    onClick = { actionsExpanded = false; noteTarget = PhoneNoteTarget(false, latest.id, latest.typeLabel + " · " + latest.dateLabel, callNotes[latest.id].orEmpty()) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (PhoneNumberMatcher.normalize(latest.number) in blockedNumbers) uiText("رفع مسدودی") else uiText("مسدود")) },
                                                    onClick = { actionsExpanded = false; onToggleBlocked(latest.number) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (PhoneNumberMatcher.normalize(latest.number) in spamNumbers) uiText("لغو گزارش") else uiText("گزارش مزاحم")) },
                                                    onClick = { actionsExpanded = false; onToggleSpam(latest.number) }
                                                )
                                            }
                                        }
                                    }
                                    if (expandedGroup == key && calls.size > 1) {
                                        HorizontalDivider(color = Color(0xFF3B424B))
                                        calls.drop(1).forEach { old ->
                                            Row(Modifier.fillMaxWidth().clickable { selectedCall = old }.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(uiText(old.typeLabel), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                                    Text(old.dateLabel.toEnglishDigits(), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                                                }
                                                TextButton(onClick = { noteTarget = PhoneNoteTarget(false, old.id, old.typeLabel + " · " + old.dateLabel, callNotes[old.id].orEmpty()) }, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)) { Text(uiText("یادداشت"), fontSize = 10.sp) }
                                                IconButton(onClick = { onDial(old.number) }) { Icon(Icons.Default.Call, uiText("تماس مجدد"), tint = Color(0xFF20A66A)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                PhoneTab.DISCOVERY -> {
                    PhoneDiscoveryScreen { name, numbers, emails, company, jobTitle, sourceUrl ->
                        onSaveContact(null, name, numbers, null, emails, company, jobTitle, "", "منبع عمومی: " + sourceUrl, listOf("کشف هوشمند"))
                    }
                }
                PhoneTab.CONTACTS -> {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(uiText("مخاطبین"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                                    Text(uiText("دفترچه تلفن"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                                }
                                Surface(shape = CircleShape, color = Color(0xFF303740), onClick = { showDuplicates = true }) {
                                    Icon(Icons.Default.MergeType, uiText("ادغام تکراری‌ها"), Modifier.padding(10.dp), tint = Color(0xFFB7BEC8))
                                }
                                Spacer(Modifier.width(7.dp))
                                Surface(shape = CircleShape, color = Color(0xFF303740), onClick = {
                                    contactSearchExpanded = !contactSearchExpanded
                                    if (!contactSearchExpanded) contactQuery = ""
                                }) {
                                    Icon(Icons.Default.Search, uiText("جست‌وجو"), Modifier.padding(10.dp), tint = Color(0xFF9FC7FF))
                                }
                                Spacer(Modifier.width(7.dp))
                                Surface(shape = CircleShape, color = Color(0xFF30463D), onClick = { editorContact = null; editorOpen = true }) {
                                    Icon(Icons.Default.PersonAdd, uiText("مخاطب جدید"), Modifier.padding(10.dp), tint = Color(0xFF79D49A))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                    if (contactSearchExpanded) Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF262C33),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        OutlinedTextField(
                            value = contactQuery,
                            onValueChange = { contactQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text(uiText("نام، شماره، ایمیل، شرکت، شغل، آدرس یا یادداشت")) },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            trailingIcon = {
                                if (contactQuery.isNotEmpty()) IconButton(onClick = { contactQuery = "" }) {
                                    Icon(Icons.Default.Backspace, uiText("پاک کردن جست‌وجو"))
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFFE4E8EE),
                                unfocusedTextColor = Color(0xFFE4E8EE),
                                focusedBorderColor = Color(0xFF9FC7FF),
                                unfocusedBorderColor = Color(0xFF46505B),
                                focusedLeadingIconColor = Color(0xFF9FC7FF),
                                unfocusedLeadingIconColor = Color(0xFF9CA5B1)
                            )
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                FilterChip(selected = !showFavoritesOnly, onClick = { showFavoritesOnly = false }, label = { Text(uiText("همه")) })
                                FilterChip(selected = showFavoritesOnly, onClick = { showFavoritesOnly = true }, label = { Text(uiText("علاقه‌مندی‌ها")) })
                                Spacer(Modifier.weight(1f))
                                Box {
                            TextButton(onClick = { sortMenuExpanded = true }) {
                                Text(
                                    when (contactSort) {
                                        "company" -> uiText("شرکت")
                                        "last_call" -> uiText("آخرین تماس")
                                        "most_calls" -> uiText("بیشترین تماس")
                                        else -> uiText("نام")
                                    },
                                    fontSize = 11.sp
                                )
                                Text("⌄", fontSize = 17.sp)
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                listOf("name" to uiText("نام"), "company" to uiText("شرکت"), "last_call" to uiText("آخرین تماس"), "most_calls" to uiText("بیشترین تماس")).forEach { (key, title) ->
                                    DropdownMenuItem(
                                        text = { Text(title) },
                                        onClick = { contactSort = key; sortMenuExpanded = false }
                                    )
                                }
                            }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = contactFilter == "all", onClick = { contactFilter = "all" }, label = { Text(uiText("همه"), fontSize = 11.sp) })
                        FilterChip(selected = contactFilter == "no_phone", onClick = { contactFilter = if (contactFilter == "no_phone") "all" else "no_phone" }, label = { Text(uiText("بدون شماره"), fontSize = 11.sp) })
                        FilterChip(selected = contactFilter == "incomplete", onClick = { contactFilter = if (contactFilter == "incomplete") "all" else "incomplete" }, label = { Text(uiText("بدون اطلاعات تکمیلی"), fontSize = 11.sp) })
                    }
                    if (availableCategories.isNotEmpty()) {
                        Spacer(Modifier.height(7.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(uiText("همه برچسب‌ها"), fontSize = 11.sp) }
                            )
                            availableCategories.take(5).forEach { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = if (selectedCategory == category) null else category },
                                    label = { Text(category, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    val visibleContacts = contacts
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (contactQuery.isBlank() && selectedCategory == null && contactFilter == "all") uiText("فهرست مخاطبین") else uiText("نتایج مخاطبین"),
                            fontSize = 11.sp, color = Color(0xFF9CA5B1)
                        )
                        Spacer(Modifier.weight(1f))
                        Text(uiText("${visibleContacts.size} مخاطب"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                    }
                    Spacer(Modifier.height(5.dp))
                    if (!data.canReadContacts) PermissionEmpty(uiText("برای دیدن دفترچه تلفن، دسترسی مخاطبین را فعال کنید."), onRequestPermissions)
                    else if (visibleContacts.isEmpty()) EmptySection(
                        if (showFavoritesOnly) uiText("مخاطب محبوبی نداری") else uiText("مخاطبی پیدا نشد"),
                        if (showFavoritesOnly) uiText("با ستاره‌دار کردن مخاطبین، آن‌ها را اینجا نگه دار.") else uiText("عبارت جست‌وجو یا دسته‌بندی دیگری را امتحان کن.")
                    )
                    else LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(visibleContacts, key = { it.id }) {
                            ContactRow(it, onOpen = { selectedContact = it }, onCall = { onDial(it.number) }, onToggleFavorite = { onToggleFavorite(it.id) })
                        }
                    }
            }
        }
    }

    if (editorOpen) {
        ContactEditorDialog(
            contact = editorContact,
            onDismiss = { editorOpen = false },
            onSave = { name, numbers, photoUri, emails, company, jobTitle, address, note, categories ->
                onSaveContact(editorContact?.id, name, numbers, photoUri, emails, company, jobTitle, address, note, categories)
                editorOpen = false
                selectedContact = null
            }
        )
    }
    deleteConfirmation?.let { contact ->
        AlertDialog(
            onDismissRequest = { deleteConfirmation = null },
            title = { Text(uiText("حذف مخاطب؟")) },
            text = { Text(uiText("«${contact.name}» از دفترچه تلفن دستگاه حذف شود؟ این کار قابل بازگشت نیست.")) },
            confirmButton = { TextButton(onClick = { onDeleteContact(contact.id); deleteConfirmation = null; selectedContact = null }) { Text(uiText("حذف"), color = Color(0xFFCC4545)) } },
            dismissButton = { TextButton(onClick = { deleteConfirmation = null }) { Text(uiText("انصراف")) } }
        )
    }
    reminderTarget?.let { target ->
        CallReminderDialog(
            number = target.first,
            displayName = target.second,
            onDismiss = { reminderTarget = null },
            onSchedule = { time -> onScheduleReminder(target.first, target.second, time); reminderTarget = null }
        )
    }
    noteTarget?.let { target ->
        PhoneNoteDialog(
            title = if (target.isContact) uiText("یادداشت خصوصی مخاطب") else uiText("یادداشت این تماس"),
            subtitle = target.title,
            initialText = target.initialText,
            onDismiss = { noteTarget = null },
            onSave = { value ->
                if (target.isContact) onSaveContactNote(target.id, value) else onSaveCallNote(target.id, value)
                noteTarget = null
            }
        )
    }
    backupDialogMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { backupDialogMode = null; backupPassword = ""; backupConfirmPassword = "" },
            title = { Text(if (mode == "export") uiText("ساخت پشتیبان رمزگذاری‌شده") else uiText("بازیابی پشتیبان")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (mode == "export") uiText("این فایل شامل علاقه‌مندی‌ها، برچسب‌ها، شماره‌های مزاحم و مسدود، یادآوری‌ها و یادداشت‌های خصوصی است. رمز حداقل ۸ نویسه‌ای انتخاب کن و آن را فراموش نکن. مخاطبین و تاریخچه تماس خود اندروید داخل فایل نیستند.") else uiText("رمز ساخت این فایل را وارد کن. بازیابی، تنظیمات و یادداشت‌های فعلی برنامه را جایگزین می‌کند. مخاطبین و تاریخچه تماس اندروید داخل فایل نیستند؛ اطلاعات مرتبط با مخاطبین و تماس‌های موجود بر اساس شماره و زمان تطبیق داده می‌شود."))
                    if (mode == "export" && !data.canReadContacts) Text(uiText("برای پشتیبان‌گیری از علاقه‌مندی‌ها، برچسب‌ها و یادداشت مخاطبین، دسترسی مخاطبین را فعال کن."), color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    if (mode == "export" && !data.canReadCalls) Text(uiText("برای پشتیبان‌گیری از یادداشت تماس‌ها، دسترسی گزارش تماس را فعال کن."), color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    OutlinedTextField(backupPassword, { backupPassword = it; backupDialogError = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("رمز پشتیبان")) }, visualTransformation = PasswordVisualTransformation())
                    if (mode == "export") OutlinedTextField(backupConfirmPassword, { backupConfirmPassword = it; backupDialogError = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("تکرار رمز")) }, visualTransformation = PasswordVisualTransformation())
                    backupDialogError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {                    when {
                        backupPassword.length < 8 -> backupDialogError = uiText("رمز باید حداقل ۸ نویسه باشد.")
                        mode == "export" && backupPassword != backupConfirmPassword -> backupDialogError = uiText("تکرار رمز با رمز اصلی یکسان نیست.")
                        else -> {
                            if (mode == "export") onExportBackup(backupPassword) else onImportBackup(backupPassword)
                            backupDialogMode = null; backupPassword = ""; backupConfirmPassword = ""
                        }
                    }
                }) { Text(if (mode == "export") uiText("انتخاب محل ذخیره") else uiText("انتخاب فایل")) }
            },
            dismissButton = { TextButton(onClick = { backupDialogMode = null; backupPassword = ""; backupConfirmPassword = "" }) { Text(uiText("انصراف")) } }
        )
    }
    if (showBlockedNumbers) {
        BlockedNumbersDialog(
            numbers = blockedNumbers,
            screeningRoleHeld = screeningRoleHeld,
            onRequestScreeningRole = onRequestScreeningRole,
            onAdd = onAddBlocked,
            onRemove = onRemoveBlocked,
            onDismiss = { showBlockedNumbers = false }
        )
    }
    if (showReminders) {
        CallReminderListDialog(
            reminders = callReminders,
            onDismiss = { showReminders = false },
            onCancel = onCancelReminder
        )
    }
    if (showDuplicates) {
        val pairs = remember(data.contacts) { duplicateContactPairs(data.contacts) }
        DuplicateContactsDialog(pairs, onDismiss = { showDuplicates = false }, onMerge = { a, b ->
            onMergeContacts(a, b)
            showDuplicates = false
        })
    }
}

}

@Composable
private fun ContactRow(contact: PhoneContact, onOpen: () -> Unit, onCall: () -> Unit, onToggleFavorite: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF262C33))
            .clickable(onClick = onOpen)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(contact.photoUri, contact.name, 48)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(contact.name, fontWeight = FontWeight.SemiBold, color = Color(0xFFE4E8EE), maxLines = 1)
            val secondary = contact.company.ifBlank { contact.jobTitle }.ifBlank {
                contact.number.toEnglishDigits().ifBlank { uiText("شماره‌ای ثبت نشده") }
            }
            Text(secondary, color = Color(0xFF9CA5B1), fontSize = 11.sp, maxLines = 1)
            if (contact.number.isNotBlank() && secondary != contact.number) {
                Text(contact.number.toEnglishDigits(), color = Color(0xFF9CA5B1), fontSize = 11.sp, maxLines = 1)
            }
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (contact.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                uiText("علاقه‌مندی"),
                tint = if (contact.isFavorite) Color(0xFFE3A329) else Color(0xFFB0B0B7)
            )
        }
        Box(
            Modifier.size(40.dp).background(
                if (contact.number.isNotBlank()) Color(0xFF303F3A) else Color(0xFF303740),
                CircleShape
            ).clickable(enabled = contact.number.isNotBlank(), onClick = onCall),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Call, uiText("تماس"),
                tint = if (contact.number.isNotBlank()) Color(0xFF20A66A) else Color(0xFFBDBDC3),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ContactDetails(
    contact: PhoneContact,
    calls: List<RecentCall>,
    recordings: List<CallRecording>,
    blockedNumbers: Set<String>,
    onToggleBlocked: (String) -> Unit,
    privateNote: String,
    callNotes: Map<Long, String>,
    onEditPrivateNote: () -> Unit,
    onEditCallNote: (RecentCall) -> Unit,
    onCall: (String) -> Unit,
    onSms: (String) -> Unit,
    onOpenMessenger: (String, MessengerApp) -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var selectedNumber by remember(contact.id) { mutableStateOf(contact.number) }
    val totalCalls = calls.size
    val successfulCalls = calls.count { it.durationSeconds > 0 && (it.type == android.provider.CallLog.Calls.INCOMING_TYPE || it.type == android.provider.CallLog.Calls.OUTGOING_TYPE) }
    val unsuccessfulCalls = totalCalls - successfulCalls
    val incomingCalls = calls.count { it.type == android.provider.CallLog.Calls.INCOMING_TYPE }
    val outgoingCalls = calls.count { it.type == android.provider.CallLog.Calls.OUTGOING_TYPE }
    val totalTalkSeconds = calls.filter { it.durationSeconds > 0 }.sumOf { it.durationSeconds }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF262C33),
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 1.dp
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    ContactAvatar(contact.photoUri, contact.name, 104)
                    Surface(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        shape = CircleShape,
                        color = Color(0xFF303F3A)
                    ) {
                        Icon(
                            Icons.Default.Contacts, null,
                            Modifier.padding(7.dp).size(17.dp),
                            tint = Color(0xFF176B50)
                        )
                    }
                }
                Spacer(Modifier.height(13.dp))
                Text(
                    contact.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE4E8EE),
                    textAlign = TextAlign.Center
                )
                Text(
                    if (contact.numbers.size == 1) uiText("مخاطب شخصی") else uiText("${contact.numbers.size} شماره ثبت‌شده"),
                    Modifier.padding(top = 4.dp),
                    fontSize = 12.sp,
                    color = Color(0xFF9CA5B1)
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onToggleFavorite,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (contact.isFavorite) Color(0xFF4A4030) else Color(0xFF303740)
                        )
                    ) {
                        Icon(
                            if (contact.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            null,
                            tint = if (contact.isFavorite) Color(0xFFD99A20) else Color(0xFF66716B)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (contact.isFavorite) uiText("علاقه‌مند") else uiText("افزودن به محبوب‌ها"))
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(uiText("ویرایش"))
                    }
                }
                TextButton(onClick = { onToggleBlocked(selectedNumber) }) {
                    Text(if (PhoneNumberMatcher.normalize(selectedNumber) in blockedNumbers) uiText("رفع مسدودی این شماره") else uiText("مسدود کردن این شماره"), color = Color(0xFFD04B4B), fontSize = 12.sp)
                }
                TextButton(onClick = onDelete) {
                    Text(uiText("حذف مخاطب"), color = Color(0xFFC64B4B), fontSize = 12.sp)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(uiText("خلاصه تماس‌ها"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
            Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContactMetric(uiText("کل تماس‌ها"), totalCalls.toString(), Modifier.weight(1f), Color(0xFF9FC7FF))
                        ContactMetric(uiText("موفق"), successfulCalls.toString(), Modifier.weight(1f), Color(0xFF59BC79))
                        ContactMetric(uiText("ناموفق"), unsuccessfulCalls.toString(), Modifier.weight(1f), Color(0xFFFF8585))
                    }
                    HorizontalDivider(color = Color(0xFF3B424B))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContactMetric(uiText("دریافتی"), incomingCalls.toString(), Modifier.weight(1f), Color(0xFF9FC7FF))
                        ContactMetric(uiText("ارسالی"), outgoingCalls.toString(), Modifier.weight(1f), Color(0xFFC5A8FF))
                        ContactMetric(uiText("مدت مکالمه"), formatCallDuration(totalTalkSeconds), Modifier.weight(1f), Color(0xFF59BC79))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(uiText("راه‌های ارتباطی"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
            if (contact.numbers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        DetailAction(uiText("تماس"), "☎", Modifier.weight(1f)) { onCall(selectedNumber) }
                        DetailAction(uiText("پیامک"), "✉", Modifier.weight(1f)) { onSms(selectedNumber) }
                    }
                    MessengerActions(selectedNumber, onOpenMessenger)
                }
            } else {
                Text(uiText("برای این مخاطب هنوز شماره‌ای ثبت نشده است."), color = Color(0xFF9CA5B1), fontSize = 12.sp)
            }
        }

        if (contact.numbers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(uiText("شماره‌های تلفن"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                    Spacer(Modifier.weight(1f))
                    Text(uiText("${contact.numbers.size} شماره"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                }
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp)) {
                        contact.numbers.forEachIndexed { index, phone ->
                            if (index > 0) HorizontalDivider(color = Color(0xFF3B424B))
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(
                                        if (selectedNumber == phone) Color(0xFF303F3A) else Color.Transparent,
                                        RoundedCornerShape(13.dp)
                                    )
                                    .clickable { selectedNumber = phone }
                                    .padding(start = 11.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (index == 0) uiText("شماره اصلی") else uiText("شماره ${index + 1}"),
                                        fontSize = 10.sp,
                                        color = Color(0xFF9CA5B1)
                                    )
                                    Text(
                                        phone,
                                        fontSize = 15.sp,
                                        fontWeight = if (selectedNumber == phone) FontWeight.Bold else FontWeight.Medium,
                                        color = Color(0xFFE4E8EE)
                                    )
                                }
                                if (selectedNumber == phone) {
                                    Surface(shape = CircleShape, color = Color(0xFF3B5148)) {
                                        Icon(Icons.Default.Star, null, Modifier.padding(7.dp).size(15.dp), tint = Color(0xFF176B50))
                                    }
                                }
                                IconButton(onClick = { onCall(phone) }) {
                                    Icon(Icons.Default.Call, uiText("تماس با این شماره"), tint = Color(0xFF20A66A))
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(uiText("یادداشت خصوصی"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                    Text(uiText("فقط در همین برنامه ذخیره می‌شود"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                }
                TextButton(onClick = onEditPrivateNote) { Text(if (privateNote.isBlank()) uiText("افزودن") else uiText("ویرایش")) }
            }
            Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(18.dp)) {
                Text(
                    privateNote.ifBlank { uiText("برای این مخاطب هنوز یادداشت خصوصی ثبت نشده است.") },
                    Modifier.fillMaxWidth().padding(15.dp),
                    fontSize = 13.sp,
                    color = if (privateNote.isBlank()) Color(0xFF9CA5B1) else Color(0xFFE4E8EE)
                )
            }
        }

        val profileFields = listOf(
            uiText("شرکت") to contact.company,
            uiText("عنوان شغلی") to contact.jobTitle,
            uiText("ایمیل") to contact.emails.joinToString(uiText("، ")),
            uiText("آدرس") to contact.address,
            uiText("یادداشت شخصی") to contact.note
        ).filter { it.second.isNotBlank() }
        if (profileFields.isNotEmpty() || contact.categories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(uiText("اطلاعات بیشتر"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        profileFields.forEach { (label, value) ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(label, fontSize = 11.sp, color = Color(0xFF9CA5B1))
                                Text(value, fontSize = 14.sp, color = Color(0xFFE4E8EE))
                            }
                        }
                        if (contact.categories.isNotEmpty()) {
                            Text(uiText("دسته‌بندی"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                contact.categories.forEach { category ->
                                    Surface(color = Color(0xFF303F3A), shape = RoundedCornerShape(30.dp)) {
                                        Text(category, Modifier.padding(horizontal = 11.dp, vertical = 6.dp), fontSize = 11.sp, color = Color(0xFF176B50))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(uiText("تاریخچه ارتباط"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                Spacer(Modifier.weight(1f))
                Text(uiText("${calls.size} تماس"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
            }
            if (calls.isEmpty()) {
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
                    Text(
                        uiText("هنوز تماسی با این مخاطب ثبت نشده است."),
                        Modifier.fillMaxWidth().padding(18.dp),
                        color = Color(0xFF9CA5B1),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp)) {
                        calls.take(5).forEachIndexed { index, call ->
                            if (index > 0) HorizontalDivider(color = Color(0xFF3B424B))
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(38.dp).background(
                                        if (call.type == android.provider.CallLog.Calls.MISSED_TYPE) Color(0xFF4A3034) else Color(0xFF303F3A),
                                        CircleShape
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Call, null,
                                        tint = if (call.type == android.provider.CallLog.Calls.MISSED_TYPE) Color(0xFFD45A5A) else Color(0xFF23865A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(uiText(call.typeLabel), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE4E8EE))
                                    Text(call.dateLabel.toEnglishDigits(), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (call.durationSeconds > 0) {
                                        Text(
                                        "${call.durationSeconds / 60}:${(call.durationSeconds % 60).toString().padStart(2, '0')}",
                                        fontSize = 12.sp,
                                        color = Color(0xFFB7BEC8)
                                        )
                                    }
                                    TextButton(onClick = { onEditCallNote(call) }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                        Text(if (callNotes[call.id].isNullOrBlank()) uiText("یادداشت") else uiText("ویرایش"), fontSize = 10.sp)
                                    }
                                }
                            }
                            if (!callNotes[call.id].isNullOrBlank()) {
                                Text(callNotes[call.id].orEmpty(), Modifier.fillMaxWidth().padding(start = 49.dp, bottom = 10.dp), fontSize = 11.sp, color = Color(0xFF68736D), maxLines = 3)
                            }
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(uiText("ضبط مکالمات"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                Spacer(Modifier.weight(1f))
                Text(recordings.size.toString(), fontSize = 11.sp, color = Color(0xFF9CA5B1))
            }
            if (recordings.isEmpty()) {
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(18.dp)) {
                    Text(uiText("هنوز ضبطی برای این مخاطب وجود ندارد."), Modifier.fillMaxWidth().padding(16.dp),
                        color = Color(0xFF9CA5B1), fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            } else {
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                        recordings.forEachIndexed { index, recording ->
                            if (index > 0) HorizontalDivider(color = Color(0xFF3B424B))
                            CallRecordingRow(recording)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CallRecordingRow(recording: CallRecording) {
    val context = LocalContext.current
    var playing by remember(recording.id) { mutableStateOf(false) }
    var player by remember(recording.id) { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(recording.id) {
        onDispose { runCatching { player?.release() } }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(formatJalaliDateTime(recording.createdAt),
                color = Color(0xFFE4E8EE), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(formatCallDuration(recording.durationMillis / 1000L), color = Color(0xFF9CA5B1), fontSize = 11.sp)
        }
        IconButton(onClick = {
            if (playing) {
                runCatching { player?.stop() }
                runCatching { player?.release() }
                player = null
                playing = false
            } else {
                runCatching {
                    runCatching { player?.release() }
                    val media = MediaPlayer()
                    media.setDataSource(CallRecordingManager.fileFor(context, recording).absolutePath)
                    media.setOnCompletionListener {
                        playing = false
                        player = null
                        it.release()
                    }
                    media.prepare()
                    media.start()
                    player = media
                    playing = true
                }
            }
        }) {
            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                uiText(if (playing) "توقف" else "پخش"), tint = Color(0xFF79D49A))
        }
    }
}

@Composable
private fun CallDetails(
    modifier: Modifier = Modifier,
    call: RecentCall,
    contact: PhoneContact?,
    recordings: List<CallRecording>,
    note: String,
    contactCalls: List<RecentCall>,
    isBlocked: Boolean,
    isSpam: Boolean,
    onCall: (String) -> Unit,
    onSms: (String) -> Unit,
    onOpenMessenger: (String, MessengerApp) -> Unit,
    onEditNote: () -> Unit,
    onReminder: () -> Unit,
    onToggleBlocked: () -> Unit,
    onToggleSpam: () -> Unit
) {
    val displayName = contact?.name ?: call.name ?: uiText("شماره ناشناس")
    var historyFilter by remember(call.number) { mutableStateOf("all") }
    val incomingCount = contactCalls.count { it.type == android.provider.CallLog.Calls.INCOMING_TYPE }
    val outgoingCount = contactCalls.count { it.type == android.provider.CallLog.Calls.OUTGOING_TYPE }
    val missedCount = contactCalls.count { it.type == android.provider.CallLog.Calls.MISSED_TYPE }
    val rejectedCount = contactCalls.count { it.type == android.provider.CallLog.Calls.REJECTED_TYPE }
    val blockedCount = contactCalls.count { it.type == android.provider.CallLog.Calls.BLOCKED_TYPE }
    val answeredCount = contactCalls.count { it.durationSeconds > 0 }
    val visibleHistory = contactCalls.filter { item -> when(historyFilter) { "incoming" -> item.type == android.provider.CallLog.Calls.INCOMING_TYPE; "outgoing" -> item.type == android.provider.CallLog.Calls.OUTGOING_TYPE; "missed" -> item.type == android.provider.CallLog.Calls.MISSED_TYPE; "rejected" -> item.type == android.provider.CallLog.Calls.REJECTED_TYPE; "blocked" -> item.type == android.provider.CallLog.Calls.BLOCKED_TYPE; else -> true } }
    val status = when (call.type) {
        android.provider.CallLog.Calls.INCOMING_TYPE -> uiText("تماس ورودی")
        android.provider.CallLog.Calls.OUTGOING_TYPE -> uiText("تماس خروجی")
        android.provider.CallLog.Calls.MISSED_TYPE -> uiText("تماس ازدست‌رفته")
        else -> uiText(call.typeLabel)
    }
    Column(modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(Modifier.fillMaxWidth(), color = Color(0xFF262C33), shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ContactAvatar(contact?.photoUri, displayName, 88)
                Spacer(Modifier.height(12.dp))
                Text(displayName, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                Text(call.number.toEnglishDigits(), Modifier.padding(top = 5.dp), fontSize = 17.sp,
                    color = Color(0xFFB7BEC8), textAlign = TextAlign.Center)
                Text(status, Modifier.padding(top = 9.dp),
                    color = if (call.type == android.provider.CallLog.Calls.MISSED_TYPE) Color(0xFFD04B4B) else Color(0xFF168653),
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailAction(uiText("تماس"), "☎", Modifier.weight(1f)) { onCall(call.number) }
                        DetailAction(uiText("پیامک"), "✉", Modifier.weight(1f)) { onSms(call.number) }
                    }
                    MessengerActions(call.number, onOpenMessenger)
                }
            }
        }
                Surface(Modifier.fillMaxWidth(), color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text(uiText("آمار ارتباط با این فرد"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ContactMetric(uiText("کل تماس‌ها"), contactCalls.size.toString(), Modifier.weight(1f), Color(0xFF9FC7FF))
                    ContactMetric(uiText("پاسخ‌داده‌شده"), answeredCount.toString(), Modifier.weight(1f), Color(0xFF59BC79))
                    ContactMetric(uiText("ناموفق"), (contactCalls.size - answeredCount).toString(), Modifier.weight(1f), Color(0xFFFF8585))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ContactMetric(uiText("دریافتی"), incomingCount.toString(), Modifier.weight(1f), Color(0xFF9FC7FF))
                    ContactMetric(uiText("ارسالی"), outgoingCount.toString(), Modifier.weight(1f), Color(0xFFC5A8FF))
                    ContactMetric(uiText("ازدست‌رفته"), missedCount.toString(), Modifier.weight(1f), Color(0xFFFF8585))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ContactMetric(uiText("ردشده"), rejectedCount.toString(), Modifier.weight(1f), Color(0xFFFFB86B))
                    ContactMetric(uiText("مسدودشده"), blockedCount.toString(), Modifier.weight(1f), Color(0xFFFF8585))
                    ContactMetric(uiText("مدت مکالمه"), formatCallDuration(contactCalls.filter { it.durationSeconds > 0 }.sumOf { it.durationSeconds }), Modifier.weight(1f), Color(0xFF59BC79))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(uiText("تمام تماس‌های قبلی"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                Spacer(Modifier.weight(1f))
                Text(visibleHistory.size.toString(), color = Color(0xFF9CA5B1), fontSize = 12.sp)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all" to "همه", "incoming" to "ورودی", "outgoing" to "خروجی", "missed" to "از دست‌رفته", "rejected" to "ردشده", "blocked" to "مسدودشده").forEach { (key, title) ->
                    FilterChip(selected = historyFilter == key, onClick = { historyFilter = key }, label = { Text(uiText(title), fontSize = 11.sp) })
                }
            }
            if (visibleHistory.isEmpty()) {
                Text(uiText("تماسی در این فیلتر وجود ندارد."), Modifier.fillMaxWidth().padding(16.dp), color = Color(0xFF9CA5B1), textAlign = TextAlign.Center)
            } else {
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                        visibleHistory.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider(color = Color(0xFF3B424B))
                            Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(uiText(item.typeLabel), color = Color(0xFFE4E8EE), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                    Text(item.dateLabel.toEnglishDigits(), color = Color(0xFF9CA5B1), fontSize = 11.sp)
                                }
                                Text(if (item.durationSeconds > 0) formatCallDuration(item.durationSeconds) else "—", color = Color(0xFFB7BEC8), fontSize = 12.sp)
                                Spacer(Modifier.width(10.dp))
                                TextButton(onClick = { onCall(item.number) }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text(uiText("تماس"), fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(uiText("ضبط مکالمات"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE4E8EE))
                Spacer(Modifier.weight(1f))
                Text(recordings.size.toString(), fontSize = 11.sp, color = Color(0xFF9CA5B1))
            }
            if (recordings.isEmpty()) {
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(18.dp)) {
                    Text(uiText("هنوز ضبطی برای این مخاطب وجود ندارد."), Modifier.fillMaxWidth().padding(16.dp),
                        color = Color(0xFF9CA5B1), fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            } else {
                Surface(color = Color(0xFF262C33), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                        recordings.forEachIndexed { index, recording ->
                            if (index > 0) HorizontalDivider(color = Color(0xFF3B424B))
                            CallRecordingRow(recording)
                        }
                    }
                }
            }
        }
        Surface(Modifier.fillMaxWidth(), color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(uiText("جزئیات تماس"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                DetailInfoRow(uiText("زمان تماس"), call.dateLabel.toEnglishDigits())
                DetailInfoRow(uiText("مدت تماس"), if (call.durationSeconds > 0) "${call.durationSeconds / 60}:${(call.durationSeconds % 60).toString().padStart(2, '0')}" else "—")
                DetailInfoRow(uiText("وضعیت تماس"), status)
            }
        }
        Surface(onClick = onEditNote, modifier = Modifier.fillMaxWidth(), color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(uiText("یادداشت این تماس"), fontWeight = FontWeight.SemiBold)
                    Text(note.ifBlank { uiText("برای این تماس یادداشتی ثبت نشده است.") },
                        Modifier.padding(top = 5.dp), color = Color(0xFFB7BEC8), fontSize = 12.sp)
                }
                TextButton(onClick = onEditNote) { Text(if (note.isBlank()) uiText("افزودن") else uiText("ویرایش")) }
            }
        }
        Surface(Modifier.fillMaxWidth(), color = Color(0xFF262C33), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                TextButton(onClick = onReminder, modifier = Modifier.fillMaxWidth()) {
                    Text(uiText("یادآوری"), modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                }
                HorizontalDivider(color = Color(0xFF3B424B))
                TextButton(onClick = onToggleBlocked, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isBlocked) uiText("رفع مسدودی") else uiText("مسدود"), modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start, color = Color(0xFFD04B4B))
                }
                HorizontalDivider(color = Color(0xFF3B424B))
                TextButton(onClick = onToggleSpam, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isSpam) uiText("لغو گزارش") else uiText("گزارش مزاحم"), modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start, color = Color(0xFFD04B4B))
                }
            }
        }
    }
}


@Composable
private fun ContactMetric(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color(0xFFE4E8EE)) {
    Column(modifier.background(Color(0xFF303740), RoundedCornerShape(14.dp)).padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = valueColor, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, color = Color(0xFFB7BEC8), fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = Color(0xFF9CA5B1))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE4E8EE))
    }
}

@Composable
private fun DetailAction(title: String, symbol: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).background(Color(0xFF303F3A), CircleShape), contentAlignment = Alignment.Center) {
            Text(symbol, color = Color(0xFF176B50), fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun ContactAvatar(photoUri: String?, name: String, size: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, photoUri) {
        value = if (photoUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap!!.asImageBitmap(), contentDescription = name,
            modifier = modifier.size(size.dp).clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Box(modifier.size(size.dp).background(Color(0xFF303F3A), CircleShape), contentAlignment = Alignment.Center) {
            Text(name.firstOrNull()?.toString() ?: uiText("؟"), fontSize = (size / 2.5).sp, fontWeight = FontWeight.Bold, color = Color(0xFF176B50))
        }
    }
}

@Composable
private fun PermissionEmpty(message: String, onRequest: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 42.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, textAlign = TextAlign.Center, color = Color(0xFFB7BEC8))
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onRequest) { Text(uiText("درخواست دسترسی")) }
    }
}

@Composable
private fun EmptySection(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = Color(0xFF9CA5B1), textAlign = TextAlign.Center, fontSize = 13.sp)
    }
}