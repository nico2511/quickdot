/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.updateLayoutParams
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import dev.octoshrimpy.quik.model.ThreadDayLabelFormat

class ThreadMomentRowBinder(
    private val context: Context,
    private val dateFormatter: DateFormatter,
) {

    private val sessionLabels = ThreadSessionLabels(context.resources)

    fun bindHeader(view: View, header: ThreadSessionEngine.Row.SessionHeader) {
        val day = view.findViewById<TextView>(R.id.momentDay)
        val meta = view.findViewById<TextView>(R.id.momentMeta)
        day.text = ThreadDayLabelFormat.format(
            dateMillis = header.startMillis,
            todayLabel = context.getString(R.string.thread_day_today),
            yesterdayLabel = context.getString(R.string.thread_day_yesterday),
        )
        val start = dateFormatter.getTimestamp(header.startMillis)
        val end = dateFormatter.getTimestamp(header.endMillis)
        meta.text = context.getString(
            R.string.thread_session_meta,
            start,
            end,
            header.messageCount,
        )
        applyMomentBandPadding(view, day, meta)
    }

    fun bindSilence(view: View, silence: ThreadSessionEngine.Row.Silence) {
        val label = view.findViewById<TextView>(R.id.momentSilenceLabel)
        label.text = silence.label
        val minHeight = silence.heightDp.dpToPx(context)
        view.minimumHeight = minHeight
        view.updateLayoutParams { height = minHeight }
    }

    fun silenceLabel(gapMillis: Long): String = sessionLabels.silenceLabel(gapMillis)

    fun marginMinutesLabel(deltaMin: Int): String = sessionLabels.marginMinutesLabel(deltaMin)

    private fun applyMomentBandPadding(container: View, day: TextView, meta: TextView) {
        val top = 10.dpToPx(context)
        val bottom = 6.dpToPx(context)
        val side = if (ThreadChrome.DATE_RULE_FINE) 0 else 16.dpToPx(context)
        container.setPadding(side, top, side, bottom)
        val tertiary = context.resolveThemeColor(android.R.attr.textColorTertiary)
        meta.setTextColor(tertiary)
        if (ThreadChrome.DATE_RULE_FINE) {
            val tint = tertiary
            val rule = ContextCompat.getDrawable(context, R.drawable.dotted_rule_fine)?.mutate()?.apply {
                setTint(tint)
                alpha = 140
            }
            val pad = 6.dpToPx(context)
            day.setCompoundDrawablesRelativeWithIntrinsicBounds(rule, null, rule, null)
            day.compoundDrawablePadding = pad
        } else {
            day.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, null, null)
            day.compoundDrawablePadding = 0
        }
    }
}