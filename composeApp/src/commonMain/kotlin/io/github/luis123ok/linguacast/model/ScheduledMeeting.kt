package io.github.luis123ok.linguacast.model

import io.github.luis123ok.linguacast.session.RelayConfig
import io.github.luis123ok.linguacast.session.RoomCode
import io.github.luis123ok.linguacast.util.TimeFormat
import io.ktor.http.encodeURLParameter
import kotlinx.serialization.Serializable

/** A meeting planned for later. Its code is fixed, so the link can be shared right away. */
@Serializable
data class ScheduledMeeting(val code: String, val title: String, val startMillis: Long, val durationMinutes: Int = 60) {
    val endMillis: Long get() = startMillis + durationMinutes * 60_000L

    /** Link that opens the waiting room, which turns into the meeting at the start time. */
    val link: String get() = RelayConfig.shareLink(code) + "&at=$startMillis&title=${title.encodeURLParameter()}"

    val formattedCode: String get() = RoomCode.format(code)

    /** Opens Google Calendar with the event already filled in, link included. */
    val googleCalendarUrl: String get() {
        val details = "Join on LinguaCast: $link\nMeeting code: $formattedCode"
        return "https://calendar.google.com/calendar/render?action=TEMPLATE" +
            "&text=${title.encodeURLParameter()}" +
            "&dates=${TimeFormat.utcStamp(startMillis)}/${TimeFormat.utcStamp(endMillis)}" +
            "&details=${details.encodeURLParameter()}"
    }

    /** The room may be opened a few minutes before the start time. */
    fun isOpen(nowMillis: Long): Boolean = nowMillis >= startMillis - EARLY_ENTRY_MILLIS

    fun isOver(nowMillis: Long): Boolean = nowMillis > endMillis

    companion object {
        const val EARLY_ENTRY_MILLIS = 5 * 60_000L
    }
}
