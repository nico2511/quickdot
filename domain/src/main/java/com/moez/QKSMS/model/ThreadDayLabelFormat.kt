/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ThreadDayLabelFormat {

    fun format(
        dateMillis: Long,
        referenceMillis: Long = System.currentTimeMillis(),
        todayLabel: String,
        yesterdayLabel: String,
        locale: Locale = Locale.getDefault(),
    ): String {
        val then = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val now = Calendar.getInstance().apply { timeInMillis = referenceMillis }
        val longDay = SimpleDateFormat("EEEE d MMMM", locale).format(Date(dateMillis))
        if (now.isSameDay(then)) {
            return "$todayLabel · $longDay"
        }
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = referenceMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        if (yesterday.isSameDay(then)) {
            return "$yesterdayLabel · $longDay"
        }
        if (then.get(Calendar.YEAR) != now.get(Calendar.YEAR)) {
            return SimpleDateFormat("EEEE d MMMM yyyy", locale).format(Date(dateMillis))
        }
        return longDay
    }

    private fun Calendar.isSameDay(other: Calendar): Boolean {
        return get(Calendar.YEAR) == other.get(Calendar.YEAR) &&
            get(Calendar.DAY_OF_YEAR) == other.get(Calendar.DAY_OF_YEAR)
    }
}