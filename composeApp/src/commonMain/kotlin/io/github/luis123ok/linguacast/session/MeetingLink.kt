package io.github.luis123ok.linguacast.session

import io.ktor.http.decodeURLQueryComponent

/** What a shared meeting link (or a typed code) points to. */
data class MeetingLink(
    val code: String,
    /** Start time of a scheduled meeting, if the link has one. */
    val startMillis: Long? = null,
    val title: String = "",
) {
    companion object {
        /** Accepts a code ("K7Q-M2X") or a link such as `…/?room=K7QM2X&at=1765300000000&title=Team%20sync`. */
        fun parse(input: String): MeetingLink? {
            val code = RoomCode.parse(input) ?: return null
            return MeetingLink(
                code = code,
                startMillis = queryValue(input, "at")?.toLongOrNull(),
                title = queryValue(input, "title")?.let {
                    runCatching { it.decodeURLQueryComponent(plusIsSpace = true) }.getOrNull()
                }.orEmpty(),
            )
        }

        private fun queryValue(input: String, name: String): String? = Regex("[?&]$name=([^&#]*)").find(input)?.groupValues?.get(1)
    }
}
