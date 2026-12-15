package ir.behnamghafari.phone

import android.provider.CallLog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

enum class CallStatsPeriod(val label: String) {
    TODAY("امروز"),
    WEEK("این هفته"),
    MONTH("این ماه"),
    ALL("همه")
}

data class CallStatsContact(
    val number: String,
    val name: String,
    val count: Int
)

data class CallStatistics(
    val total: Int = 0,
    val incoming: Int = 0,
    val outgoing: Int = 0,
    val missed: Int = 0,
    val answered: Int = 0,
    val durationSeconds: Long = 0,
    val averageDurationSeconds: Long = 0,
    val busiestHour: Int? = null,
    val frequentContacts: List<CallStatsContact> = emptyList()
)

fun callStatsStartMillis(period: CallStatsPeriod, nowMillis: Long = System.currentTimeMillis()): Long = when (period) {
        CallStatsPeriod.ALL -> Long.MIN_VALUE
        CallStatsPeriod.TODAY -> Calendar.getInstance().run {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            timeInMillis
        }
        CallStatsPeriod.WEEK -> Calendar.getInstance().run {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val firstDay = firstDayOfWeek
            val daysSinceWeekStart = (get(Calendar.DAY_OF_WEEK) - firstDay + 7) % 7
            add(Calendar.DAY_OF_YEAR, -daysSinceWeekStart)
            timeInMillis
        }
        CallStatsPeriod.MONTH -> Calendar.getInstance().run {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            timeInMillis
        }
    }

fun calculateCallStatistics(
    calls: List<RecentCall>,
    period: CallStatsPeriod,
    nowMillis: Long = System.currentTimeMillis()
): CallStatistics {
    val start = callStatsStartMillis(period, nowMillis)
    val selected = calls.filter { it.dateMillis >= start && it.dateMillis <= nowMillis }
    val incoming = selected.count { it.type == CallLog.Calls.INCOMING_TYPE }
    val outgoing = selected.count { it.type == CallLog.Calls.OUTGOING_TYPE }
    val missed = selected.count { it.type == CallLog.Calls.MISSED_TYPE }
    val answeredCalls = selected.filter {
        it.durationSeconds > 0 &&
            (it.type == CallLog.Calls.INCOMING_TYPE || it.type == CallLog.Calls.OUTGOING_TYPE)
    }
    val duration = answeredCalls.sumOf { it.durationSeconds }
    val busiest = selected.groupingBy {
        Calendar.getInstance().run {
            timeInMillis = it.dateMillis
            get(Calendar.HOUR_OF_DAY)
        }
    }.eachCount().maxByOrNull { it.value }?.key
    val frequent = selected.filter { it.number.isNotBlank() }
        .groupBy { PhoneNumberMatcher.normalize(it.number) }
        .map { (number, entries) ->
            CallStatsContact(
                number = number,
                name = entries.firstNotNullOfOrNull { it.name?.takeIf(String::isNotBlank) } ?: number,
                count = entries.size
            )
        }
        .sortedWith(compareByDescending<CallStatsContact> { it.count }.thenBy { it.name })
        .take(3)
    return CallStatistics(
        total = selected.size,
        incoming = incoming,
        outgoing = outgoing,
        missed = missed,
        answered = answeredCalls.size,
        durationSeconds = duration,
        averageDurationSeconds = if (answeredCalls.isEmpty()) 0 else duration / answeredCalls.size,
        busiestHour = busiest,
        frequentContacts = frequent
    )
}

fun formatCallDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    return when {
        hours > 0 -> uiText("${hours} ساعت و ${minutes} دقیقه")
        minutes > 0 -> uiText("${minutes} دقیقه")
        else -> uiText("${safe} ثانیه")
    }
}

@androidx.compose.runtime.Composable
fun CallStatisticsPanel(
    stats: CallStatistics,
    period: CallStatsPeriod,
    onPeriodChange: (CallStatsPeriod) -> Unit,
    onShowAll: () -> Unit,
    onShowIncoming: () -> Unit,
    onShowOutgoing: () -> Unit,
    onShowMissed: () -> Unit,
    onSelectNumber: (CallStatsContact) -> Unit
) {
    var detailsExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            androidx.compose.material3.Text(
                uiText("خلاصه تماس‌ها"),
                fontSize = 15.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            androidx.compose.material3.Text(
                uiText("${stats.answered} پاسخ‌داده‌شده"),
                fontSize = 10.sp,
                color = Color(0xFFB7BEC8)
            )
            androidx.compose.material3.TextButton(onClick = { detailsExpanded = !detailsExpanded }) {
                androidx.compose.material3.Text(if (detailsExpanded) uiText("جزئیات کمتر") else uiText("جزئیات بیشتر"), fontSize = 10.sp)
            }
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)
        ) {
            CallStatsPeriod.entries.forEach { item ->
                androidx.compose.material3.FilterChip(
                    selected = period == item,
                    onClick = { onPeriodChange(item) },
                    label = { androidx.compose.material3.Text(uiText(item.label), fontSize = 10.sp) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.dp)
        ) {
            StatTile(uiText("کل تماس‌ها"), stats.total.toString(), Color(0xFF75C995), Modifier.weight(1f), onShowAll)
            StatTile(uiText("ورودی"), stats.incoming.toString(), Color(0xFF2878C8), Modifier.weight(1f), onShowIncoming)
            StatTile(uiText("خروجی"), stats.outgoing.toString(), Color(0xFF7B61B5), Modifier.weight(1f), onShowOutgoing)
            StatTile(uiText("ازدست‌رفته"), stats.missed.toString(), Color(0xFFD04B4B), Modifier.weight(1f), onShowMissed)
        }
        if (detailsExpanded) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.dp)
        ) {
            androidx.compose.material3.Surface(
                modifier = Modifier.weight(1f),
                color = Color(0xFF262C33),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp)
            ) {
                androidx.compose.foundation.layout.Column(Modifier.padding(10.dp)) {
                    androidx.compose.material3.Text(uiText("مدت مکالمه"), fontSize = 10.sp, color = Color(0xFF9CA5B1))
                    androidx.compose.material3.Text(formatCallDuration(stats.durationSeconds), fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            }
            androidx.compose.material3.Surface(
                modifier = Modifier.weight(1f),
                color = Color(0xFF262C33),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp)
            ) {
                androidx.compose.foundation.layout.Column(Modifier.padding(10.dp)) {
                    androidx.compose.material3.Text(uiText("میانگین هر تماس پاسخ‌داده‌شده"), fontSize = 10.sp, color = Color(0xFF9CA5B1))
                    androidx.compose.material3.Text(formatCallDuration(stats.averageDurationSeconds), fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            }
            androidx.compose.material3.Surface(
                modifier = Modifier.weight(1f),
                color = Color(0xFF262C33),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp)
            ) {
                androidx.compose.foundation.layout.Column(Modifier.padding(10.dp)) {
                    androidx.compose.material3.Text(uiText("ساعت پرتردد"), fontSize = 10.sp, color = Color(0xFF9CA5B1))
                    androidx.compose.material3.Text(stats.busiestHour?.let { "${it.toString().padStart(2, '0')}:00" } ?: "—", fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            }
        }
        if (stats.frequentContacts.isNotEmpty()) {
            androidx.compose.material3.Surface(
                color = Color(0xFF262C33),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
            ) {
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)
                ) {
                    androidx.compose.material3.Text(uiText("پرتکرارترین مخاطبین"), fontSize = 11.sp, color = Color(0xFF9CA5B1))
                    stats.frequentContacts.forEachIndexed { index, contact ->
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onSelectNumber(contact) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Text("${index + 1}", fontSize = 11.sp, color = Color(0xFF75C995))
                            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                            androidx.compose.material3.Text(contact.name, Modifier.weight(1f), fontSize = 12.sp, maxLines = 1)
                            androidx.compose.material3.Text(uiText("${contact.count} تماس"), fontSize = 10.sp, color = Color(0xFF9CA5B1))
                        }
                    }
                }
            }
        }
        }
    }
}

@androidx.compose.runtime.Composable
private fun StatTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = Color(0xFF262C33),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp)
    ) {
        androidx.compose.foundation.layout.Column(
            Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)
        ) {
            androidx.compose.material3.Text(title, fontSize = 9.sp, color = Color(0xFF9CA5B1), maxLines = 1)
            androidx.compose.material3.Text(value, fontSize = 19.sp, color = accent, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
}
