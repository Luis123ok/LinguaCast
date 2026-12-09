package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.model.ScheduledMeeting
import io.github.luis123ok.linguacast.util.TimeFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimeFormatTest {

    @Test
    fun utcDatesAreComputedWithoutAnyLibrary() {
        val parts = TimeFormat.toUtc(TimeFormat.utcDateMillis(2028, 2, 29) + (13 * 60 + 5) * 60_000L)
        assertEquals(2028, parts.year)
        assertEquals(2, parts.month)
        assertEquals(29, parts.day)
        assertEquals(13, parts.hour)
        assertEquals(5, parts.minute)
        assertEquals(1, parts.dayOfWeek) // Tuesday
    }

    @Test
    fun calendarLinksUseUtcStamps() {
        val start = TimeFormat.utcDateMillis(2026, 12, 9) + 20 * 3_600_000L
        val meeting = ScheduledMeeting(code = "K7QM2X", title = "Sync", startMillis = start, durationMinutes = 30)
        assertEquals("20261209T200000Z", TimeFormat.utcStamp(start))
        assertTrue("dates=20261209T200000Z/20261209T203000Z" in meeting.googleCalendarUrl)
    }

    @Test
    fun countdownsReadNaturally() {
        assertEquals("Starts in 5 min", TimeFormat.countdown(5 * 60_000L, 0))
        assertEquals("Starts in 2 h 05 min", TimeFormat.countdown(125 * 60_000L, 0))
        assertEquals("Starting now", TimeFormat.countdown(0, 10))
    }

    @Test
    fun localTimesRoundTrip() {
        val millis = TimeFormat.fromLocal(2026, 12, 24, 19, 30)
        val local = TimeFormat.toLocal(millis)
        assertEquals(listOf(2026, 12, 24, 19, 30), listOf(local.year, local.month, local.day, local.hour, local.minute))
    }
}
