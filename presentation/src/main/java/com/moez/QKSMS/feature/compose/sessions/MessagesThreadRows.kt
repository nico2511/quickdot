/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose.sessions

/**
 * Maps [ThreadSessionEngine] output to the rows shown in [dev.octoshrimpy.quik.feature.compose.MessagesAdapter].
 */
object MessagesThreadRows {

    data class Plan(
        val useLegacyMessageList: Boolean,
        val rows: List<ThreadSessionEngine.Row>,
    )

    fun build(
        chronologieMoments: Boolean,
        messages: List<ThreadSessionEngine.MessageSlice>,
        nowMillis: Long,
        todayStartMillis: Long,
        formatTime: (Long) -> String,
        formatSessionDayTitle: (Long, Boolean) -> String,
        silenceLabel: (Long) -> String,
        marginMinutesLabel: (Int) -> String,
    ): Plan {
        if (!chronologieMoments || messages.isEmpty()) {
            return Plan(useLegacyMessageList = true, rows = emptyList())
        }
        val rows = ThreadSessionEngine.buildRows(
            messages = messages,
            nowMillis = nowMillis,
            todayStartMillis = todayStartMillis,
            formatTime = formatTime,
            formatSessionDayTitle = formatSessionDayTitle,
            silenceLabel = silenceLabel,
            marginMinutesLabel = marginMinutesLabel,
        ).filter { it !is ThreadSessionEngine.Row.SansReponse }
        return Plan(useLegacyMessageList = false, rows = rows)
    }

    fun messageRowAt(plan: Plan, position: Int): ThreadSessionEngine.Row.Message? {
        if (plan.useLegacyMessageList) return null
        return plan.rows.getOrNull(position) as? ThreadSessionEngine.Row.Message
    }

    fun adapterPositionForMessageId(plan: Plan, messageId: Long): Int? {
        if (plan.useLegacyMessageList) return null
        plan.rows.forEachIndexed { index, row ->
            if (row is ThreadSessionEngine.Row.Message && row.slice.id == messageId) {
                return index
            }
        }
        return null
    }
}