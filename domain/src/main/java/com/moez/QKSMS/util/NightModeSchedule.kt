package dev.octoshrimpy.quik.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Pure schedule math for automatic night mode (start/end times as "H:mm").
 */
object NightModeSchedule {

    fun parseTime(time: String): Calendar {
        return tryOrNull {
            val parsedTime = SimpleDateFormat("H:mm", Locale.US).parse(time)
            Calendar.getInstance().apply { this.time = parsedTime }
        } ?: tryOrNull {
            val parsedTime = SimpleDateFormat("h:mm a", Locale.US).parse(time)
            Calendar.getInstance().apply { this.time = parsedTime }
        } ?: Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 18) }
    }

    fun calendarOnToday(time: String): Calendar {
        val parsed = parseTime(time)
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, parsed.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, parsed.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    /** Most recent calendar instant at [time] that is not after [nowMillis]. */
    fun previousInstanceOfTime(time: String, nowMillis: Long): Calendar {
        val calendar = calendarOnToday(time)
        while (calendar.timeInMillis > nowMillis) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        return calendar
    }

    /** Next calendar instant at [time] strictly after [nowMillis]. */
    fun nextInstanceOfTime(time: String, nowMillis: Long): Calendar {
        val calendar = calendarOnToday(time)
        if (calendar.timeInMillis <= nowMillis) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar
    }

    /**
     * True during the night window between [nightStart] and [nightEnd] (handles midnight span).
     */
    fun isScheduledNight(nightStart: String, nightEnd: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val nightStartTime = previousInstanceOfTime(nightStart, nowMillis).timeInMillis
        val nightEndTime = previousInstanceOfTime(nightEnd, nowMillis).timeInMillis
        return nightStartTime > nightEndTime
    }
}