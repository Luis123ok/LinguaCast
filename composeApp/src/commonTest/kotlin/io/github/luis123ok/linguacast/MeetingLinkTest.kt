package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.model.ScheduledMeeting
import io.github.luis123ok.linguacast.session.MeetingLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeetingLinkTest {

    @Test
    fun aTypedCodeIsALinkWithoutSchedule() {
        assertEquals(MeetingLink("K7QM2X"), MeetingLink.parse("k7q-m2x"))
    }

    @Test
    fun scheduledLinksKeepTheirStartTimeAndTitle() {
        val meeting = ScheduledMeeting(code = "K7QM2X", title = "Team sync & demo", startMillis = 1_796_000_000_000)
        val parsed = MeetingLink.parse(meeting.link)

        assertEquals("K7QM2X", parsed?.code)
        assertEquals(meeting.startMillis, parsed?.startMillis)
        assertEquals("Team sync & demo", parsed?.title)
    }

    @Test
    fun garbageIsRejected() {
        assertNull(MeetingLink.parse("hello world"))
    }

    @Test
    fun theRoomOpensFiveMinutesEarly() {
        val meeting = ScheduledMeeting(code = "K7QM2X", title = "x", startMillis = 10 * 60_000L, durationMinutes = 30)
        assertTrue(!meeting.isOpen(4 * 60_000L))
        assertTrue(meeting.isOpen(5 * 60_000L))
        assertTrue(meeting.isOver(41 * 60_000L))
    }
}
