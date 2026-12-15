package ir.behnamghafari.phone

import android.provider.CallLog
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallStatisticsTest {
    private fun call(
        id: Long,
        number: String,
        type: Int,
        dateMillis: Long,
        durationSeconds: Long = 0,
        name: String? = null
    ) = RecentCall(
        id = id,
        name = name,
        number = number,
        type = type,
        typeLabel = "",
        dateMillis = dateMillis,
        dateLabel = "",
        durationSeconds = durationSeconds
    )

    @Test
    fun countsCallTypesAndCalculatesAnsweredDuration() {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val calls = listOf(
            call(1, "09120000001", CallLog.Calls.INCOMING_TYPE, now - 60_000, 120, "علی"),
            call(2, "09120000002", CallLog.Calls.OUTGOING_TYPE, now - 120_000, 60, "سارا"),
            call(3, "09120000003", CallLog.Calls.MISSED_TYPE, now - 180_000)
        )

        val stats = calculateCallStatistics(calls, CallStatsPeriod.TODAY, now)

        assertEquals(3, stats.total)
        assertEquals(1, stats.incoming)
        assertEquals(1, stats.outgoing)
        assertEquals(1, stats.missed)
        assertEquals(2, stats.answered)
        assertEquals(180L, stats.durationSeconds)
        assertEquals(90L, stats.averageDurationSeconds)
    }

    @Test
    fun excludesCallsOutsideSelectedPeriodAndFindsFrequentNumber() {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterday = now - 2 * 24 * 60 * 60 * 1000L
        val calls = listOf(
            call(1, "09120000001", CallLog.Calls.INCOMING_TYPE, now - 60_000, 30, "علی"),
            call(2, "09120000001", CallLog.Calls.OUTGOING_TYPE, now - 120_000, 40, "علی"),
            call(3, "09120000002", CallLog.Calls.MISSED_TYPE, yesterday)
        )

        val stats = calculateCallStatistics(calls, CallStatsPeriod.TODAY, now)

        assertEquals(2, stats.total)
        assertEquals(1, stats.frequentContacts.size)
        assertEquals("09120000001", stats.frequentContacts.first().number)
        assertEquals(2, stats.frequentContacts.first().count)
        assertTrue(stats.busiestHour != null)
    }

    @Test
    fun missedCallCountRespectsTodayAndExcludesFutureEntries() {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val calls = listOf(
            call(1, "09120000001", CallLog.Calls.MISSED_TYPE, now - 60_000),
            call(2, "09120000002", CallLog.Calls.MISSED_TYPE, now - 120_000),
            call(3, "09120000003", CallLog.Calls.MISSED_TYPE, now - 2 * 24 * 60 * 60 * 1000L),
            call(4, "09120000004", CallLog.Calls.MISSED_TYPE, now + 60_000)
        )

        val stats = calculateCallStatistics(calls, CallStatsPeriod.TODAY, now)

        assertEquals(2, stats.missed)
        assertEquals(2, stats.total)
    }

    @Test
    fun formatsLongCallDurations() {
        assertEquals("2 ساعت و 5 دقیقه", formatCallDuration(7500))
        assertEquals("3 دقیقه", formatCallDuration(180))
        assertEquals("12 ثانیه", formatCallDuration(12))
    }
}
