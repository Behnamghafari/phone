package ir.behnamghafari.phone

import android.icu.util.PersianCalendar
import java.util.Calendar

private val jalaliMonthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

fun formatJalaliDateTime(timestampMillis: Long, includeTime: Boolean = true): String {
    val calendar = PersianCalendar().apply { timeInMillis = timestampMillis }
    val year = calendar.get(Calendar.YEAR).toString().padStart(4, '0')
    val month = (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
    val day = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    val hour = calendar.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
    val minute = calendar.get(Calendar.MINUTE).toString().padStart(2, '0')
    val value = if (includeTime) "$year/$month/$day  $hour:$minute" else "$year/$month/$day"
    return if (useEnglishUi) value else value.map { if (it in '0'..'9') ('۰'.code + it.code - '0'.code).toChar() else it }.joinToString("")
}

fun jalaliDateInputFor(timestampMillis: Long): String {
    val calendar = PersianCalendar().apply { timeInMillis = timestampMillis }
    return "%04d/%02d/%02d".format(
        java.util.Locale.ROOT,
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH)
    )
}

fun parseJalaliDateTime(dateInput: String, hour: Int, minute: Int): Long? {
    val normalized = dateInput.map { ch -> when (ch) { in '۰'..'۹' -> ('0'.code + ch.code - '۰'.code).toChar(); in '٠'..'٩' -> ('0'.code + ch.code - '٠'.code).toChar(); else -> ch } }.joinToString("").trim()
    val parts = normalized.split('/')
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (year !in 1200..1600 || month !in 1..12 || day !in 1..31) return null
    val calendar = PersianCalendar().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (calendar.get(Calendar.YEAR) != year ||
        calendar.get(Calendar.MONTH) + 1 != month ||
        calendar.get(Calendar.DAY_OF_MONTH) != day
    ) return null
    return calendar.timeInMillis
}

fun jalaliMonthName(monthZeroBased: Int): String =
    jalaliMonthNames.getOrElse(monthZeroBased) { "" }
