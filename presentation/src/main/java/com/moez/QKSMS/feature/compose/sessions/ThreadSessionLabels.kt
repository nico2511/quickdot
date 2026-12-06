/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.res.Resources
import dev.octoshrimpy.quik.R
import kotlin.math.max

class ThreadSessionLabels(private val resources: Resources) {

    fun silenceLabel(gapMillis: Long): String {
        val days = gapMillis / DAY_MS
        return when {
            days >= 1 -> {
                val count = days.toInt()
                resources.getQuantityString(
                    R.plurals.thread_silence_days_without_messages,
                    count,
                    count,
                )
            }
            gapMillis >= NIGHT_GAP_MS -> {
                val hours = max(1, (gapMillis / HOUR_MS).toInt())
                resources.getString(R.string.thread_silence_hours_overnight, hours)
            }
            else -> {
                val hours = max(1, (gapMillis / HOUR_MS).toInt())
                resources.getString(R.string.thread_silence_hours, hours)
            }
        }
    }

    fun marginMinutesLabel(deltaMin: Int): String =
        resources.getString(R.string.thread_margin_minutes, deltaMin)

    private companion object {
        private const val HOUR_MS = 3_600_000L
        private const val DAY_MS = 24 * HOUR_MS
        private const val NIGHT_GAP_MS = 8L * HOUR_MS
    }
}