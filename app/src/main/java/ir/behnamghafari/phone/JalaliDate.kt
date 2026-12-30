package ir.behnamghafari.phone

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

private data class JalaliDateParts(val year: Int, val month: Int, val day: Int)

private fun gregorianToJalali(date: LocalDate): JalaliDateParts {
    var gy = date.year
    val gm = date.monthValue
    val gd = date.dayOfMonth
    var jy = 0
    if (gy > 1600) { jy = 979; gy -= 1600 } else { gy -= 621 }
    val monthDays = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 +
        (gy2 + 399) / 400 - 80 + gd + monthDays[gm - 1]
    jy += 33 * (days / 12053)
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
        jm = 1 + days / 31
        jd = 1 + days % 31
    } else {
        jm = 7 + (days - 186) / 30
        jd = 1 + (days - 186) % 30
    }
    return JalaliDateParts(jy, jm, jd)
}

private fun jalaliToGregorian(year: Int, month: Int, day: Int): LocalDate? {
    if (year !in 1200..1600 || month !in 1..12 || day !in 1..31) return null
    var jy = year + 1595
    var days = -355668 + 365 * jy + (jy / 33) * 8 + ((jy % 33 + 3) / 4) + day
    days += if (month <= 7) (month - 1) * 31 else (month - 7) * 30 + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
        gy += 100 * ((--days) / 36524)
        days %= 36524
        if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        gy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val gd = days + 1
    val leap = gy % 4 == 0 && (gy % 100 != 0 || gy % 400 == 0)
    val monthLengths = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var gm = 1
    var remaining = gd
    while (gm <= 12 && remaining > monthLengths[gm - 1]) {
        remaining -= monthLengths[gm - 1]
        gm++
    }
    return runCatching { LocalDate.of(gy, gm, remaining) }.getOrNull()
}

private fun localizedDigits(value: String): String =
    if (useEnglishUi) value else value.map {
        if (it in '0'..'9') ('۰'.code + it.code - '0'.code).toChar() else it
    }.joinToString("")

fun formatJalaliDateTime(timestampMillis: Long, includeTime: Boolean = true): String {
    val zone = ZoneId.systemDefault()
    val instant = Instant.ofEpochMilli(timestampMillis).atZone(zone)
    val date = gregorianToJalali(instant.toLocalDate())
    val value = if (includeTime) {
        "%04d/%02d/%02d  %02d:%02d".format(
            java.util.Locale.ROOT, date.year, date.month, date.day,
            instant.hour, instant.minute
        )
    } else {
        "%04d/%02d/%02d".format(java.util.Locale.ROOT, date.year, date.month, date.day)
    }
    return localizedDigits(value)
}

fun jalaliDateInputFor(timestampMillis: Long): String {
    val date = gregorianToJalali(Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault()).toLocalDate())
    return "%04d/%02d/%02d".format(java.util.Locale.ROOT, date.year, date.month, date.day)
}

fun parseJalaliDateTime(dateInput: String, hour: Int, minute: Int): Long? {
    val normalized = dateInput.map { ch ->
        when (ch) {
            in '۰'..'۹' -> ('0'.code + ch.code - '۰'.code).toChar()
            in '٠'..'٩' -> ('0'.code + ch.code - '٠'.code).toChar()
            else -> ch
        }
    }.joinToString("").trim()
    val parts = normalized.split('/')
    if (parts.size != 3 || hour !in 0..23 || minute !in 0..59) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    val date = jalaliToGregorian(year, month, day) ?: return null
    return date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

fun jalaliMonthStartMillis(timestampMillis: Long): Long {
    val zone = ZoneId.systemDefault()
    val local = Instant.ofEpochMilli(timestampMillis).atZone(zone)
    val jalali = gregorianToJalali(local.toLocalDate())
    val firstDay = jalaliToGregorian(jalali.year, jalali.month, 1) ?: local.toLocalDate().withDayOfMonth(1)
    return firstDay.atStartOfDay(zone).toInstant().toEpochMilli()
}

fun jalaliWeekStartMillis(timestampMillis: Long): Long {
    val zone = ZoneId.systemDefault()
    val localDate = Instant.ofEpochMilli(timestampMillis).atZone(zone).toLocalDate()
    val daysSinceSaturday = (localDate.dayOfWeek.value + 1) % 7
    return localDate.minusDays(daysSinceSaturday.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
}
