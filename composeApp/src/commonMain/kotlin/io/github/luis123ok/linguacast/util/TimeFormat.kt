package io.github.luis123ok.linguacast.util

import io.github.luis123ok.linguacast.utcOffsetMinutes

/** A wall-clock date and time in the device's time zone. */
data class LocalDateTimeParts(val year: Int, val month: Int, val day: Int, val hour: Int, val minute: Int, val dayOfWeek: Int)

/**
 * Small date helpers written once for every platform: only the time-zone offset comes from the platform,
 * the calendar math (days ↔ civil dates) lives here.
 */
object TimeFormat {
    private const val MINUTE = 60_000L
    private const val DAY = 86_400_000L
    private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun toLocal(epochMillis: Long): LocalDateTimeParts = toParts(epochMillis + utcOffsetMinutes(epochMillis) * MINUTE)

    fun toUtc(epochMillis: Long): LocalDateTimeParts = toParts(epochMillis)

    /** Local wall-clock time → epoch milliseconds. */
    fun fromLocal(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val wall = daysFromCivil(year, month, day) * DAY + (hour * 60L + minute) * MINUTE
        val guess = wall - utcOffsetMinutes(wall) * MINUTE
        return wall - utcOffsetMinutes(guess) * MINUTE
    }

    /** Midnight UTC of a calendar date, the value Material's date picker works with. */
    fun utcDateMillis(year: Int, month: Int, day: Int): Long = daysFromCivil(year, month, day) * DAY

    /** "Tue, Dec 9 · 15:30" */
    fun dateTime(epochMillis: Long): String = toLocal(epochMillis).let { "${date(it)} · ${time(it)}" }

    fun date(parts: LocalDateTimeParts): String = "${weekdays[parts.dayOfWeek]}, ${months[parts.month - 1]} ${parts.day}"

    fun time(parts: LocalDateTimeParts): String = "${pad(parts.hour)}:${pad(parts.minute)}"

    /** "Starts in 2 h 05 min", "Starts in 3 days", "Started". */
    fun countdown(untilMillis: Long, nowMillis: Long): String {
        val minutes = (untilMillis - nowMillis + MINUTE - 1) / MINUTE
        return when {
            minutes <= 0 -> "Starting now"
            minutes < 60 -> "Starts in $minutes min"
            minutes < 48 * 60 -> "Starts in ${minutes / 60} h ${pad((minutes % 60).toInt())} min"
            else -> "Starts in ${minutes / (24 * 60)} days"
        }
    }

    /** "20261209T203000Z", the format calendar links expect. */
    fun utcStamp(epochMillis: Long): String = toUtc(epochMillis).let {
        "${it.year}${pad(it.month)}${pad(it.day)}T${pad(it.hour)}${pad(it.minute)}00Z"
    }

    private fun pad(value: Int) = value.toString().padStart(2, '0')

    private fun toParts(shiftedMillis: Long): LocalDateTimeParts {
        val days = floorDiv(shiftedMillis, DAY)
        val minuteOfDay = ((shiftedMillis - days * DAY) / MINUTE).toInt()
        val (y, m, d) = civilFromDays(days)
        // 1970-01-01 was a Thursday (index 3 with Monday = 0).
        val dayOfWeek = ((days % 7 + 7 + 3) % 7).toInt()
        return LocalDateTimeParts(y, m, d, minuteOfDay / 60, minuteOfDay % 60, dayOfWeek)
    }

    private fun floorDiv(a: Long, b: Long): Long = if (a >= 0) a / b else -((-a + b - 1) / b)

    // Howard Hinnant's civil-date algorithms.
    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1L else year.toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    private fun civilFromDays(days: Long): Triple<Int, Int, Int> {
        val z = days + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
        val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
        val year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
        return Triple(year, month, day)
    }
}
