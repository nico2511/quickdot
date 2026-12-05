package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.common.util.AccentPaint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NightModeScheduleTest {

    private val nightStart = "22:0"
    private val nightEnd = "7:0"

    @Test
    fun afternoonIsDay() {
        val noon = calendar(2025, Calendar.JUNE, 15, 12, 0)
        assertFalse(NightModeSchedule.isScheduledNight(nightStart, nightEnd, noon))
    }

    @Test
    fun lateEveningIsNight() {
        val late = calendar(2025, Calendar.JUNE, 15, 23, 0)
        assertTrue(NightModeSchedule.isScheduledNight(nightStart, nightEnd, late))
    }

    @Test
    fun earlyMorningIsNight() {
        val early = calendar(2025, Calendar.JUNE, 15, 3, 0)
        assertTrue(NightModeSchedule.isScheduledNight(nightStart, nightEnd, early))
    }

    @Test
    fun afterNightEndIsDay() {
        val morning = calendar(2025, Calendar.JUNE, 15, 8, 0)
        assertFalse(NightModeSchedule.isScheduledNight(nightStart, nightEnd, morning))
    }

    @Test
    fun previousInstanceStepsBackAcrossMidnight() {
        val justAfterMidnight = calendar(2025, Calendar.JUNE, 15, 0, 30)
        val prevEnd = NightModeSchedule.previousInstanceOfTime(nightEnd, justAfterMidnight)
        assertEquals(7, prevEnd.get(Calendar.HOUR_OF_DAY))
        assertEquals(14, prevEnd.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun nextInstanceSkipsToTomorrowWhenTimePassed() {
        val afternoon = calendar(2025, Calendar.JUNE, 15, 15, 0)
        val nextStart = NightModeSchedule.nextInstanceOfTime(nightStart, afternoon)
        assertTrue(nextStart.timeInMillis > afternoon)
        assertEquals(22, nextStart.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun widgetNightModeDayIgnoresSystemDark() {
        assertFalse(
            AccentPaint.night(
                Preferences.NIGHT_MODE_OFF,
                scheduledNight = true,
                systemNight = true
            )
        )
    }

    @Test
    fun widgetNightModeOnIgnoresSystemLight() {
        assertTrue(
            AccentPaint.night(
                Preferences.NIGHT_MODE_ON,
                scheduledNight = false,
                systemNight = false
            )
        )
    }

    @Test
    fun widgetNightModeSystemFollowsSystem() {
        assertTrue(
            AccentPaint.night(
                Preferences.NIGHT_MODE_SYSTEM,
                scheduledNight = false,
                systemNight = true
            )
        )
        assertFalse(
            AccentPaint.night(
                Preferences.NIGHT_MODE_SYSTEM,
                scheduledNight = true,
                systemNight = false
            )
        )
    }

    @Test
    fun widgetNightModeAutoFollowsScheduledFlag() {
        assertTrue(
            AccentPaint.night(
                Preferences.NIGHT_MODE_AUTO,
                scheduledNight = true,
                systemNight = false
            )
        )
        assertFalse(
            AccentPaint.night(
                Preferences.NIGHT_MODE_AUTO,
                scheduledNight = false,
                systemNight = true
            )
        )
    }

    private fun calendar(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

}