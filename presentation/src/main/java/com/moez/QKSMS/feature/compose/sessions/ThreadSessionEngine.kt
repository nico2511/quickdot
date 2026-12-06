/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Découpe chronologique du fil en séances (O(n), un seul passage).
 * Seuil entre séances : [SESSION_GAP_MS] (52 min, milieu de la fourchette 45–60).
 */
object ThreadSessionEngine {

    const val SESSION_GAP_MS = 52L * 60 * 1000L
    private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000L
    private const val NIGHT_GAP_MS = 8L * 60 * 60 * 1000L

    data class MessageSlice(
        val id: Long,
        val dateMillis: Long,
        val isMe: Boolean,
    )

    data class MessageChrome(
        val marginLabel: String,
        val showAxisNode: Boolean,
        val axisIsMe: Boolean,
        val showOutgoingRule: Boolean,
        val showOutgoingShortDash: Boolean,
        val showIncomingGroupRule: Boolean,
        val showAuthorLabel: Boolean,
        val isFirstInSession: Boolean,
        val isLastInSession: Boolean,
    )

    sealed class Row(val stableId: Long) {
        data class Silence(
            val gapMillis: Long,
            val label: String,
            val heightDp: Int,
            val zigzag: Boolean,
        ) : Row(-gapMillis)

        data class SessionHeader(
            val sessionIndex: Int,
            val startMillis: Long,
            val endMillis: Long,
            val messageCount: Int,
            val isToday: Boolean,
        ) : Row(-1_000_000L - sessionIndex)

        data class Message(
            val slice: MessageSlice,
            val chrome: MessageChrome,
        ) : Row(slice.id)

        data class SansReponse(
            val waitMillis: Long,
            val waitMinutesRounded: Int,
        ) : Row(-2_000_000L)
    }

    data class ThreadSummary(
        val sessionCount: Int,
        val spanWeeks: Int,
    )

    fun buildRows(
        messages: List<MessageSlice>,
        nowMillis: Long,
        todayStartMillis: Long,
        formatTime: (Long) -> String,
        formatSessionDayTitle: (Long, Boolean) -> String,
        silenceLabel: (Long) -> String,
    ): List<Row> {
        if (messages.isEmpty()) return emptyList()

        val sessions = splitSessions(messages)
        val rows = ArrayList<Row>(messages.size + sessions.size * 2)

        sessions.forEachIndexed { sessionIndex, session ->
            if (sessionIndex > 0) {
                val gap = session.first().dateMillis - sessions[sessionIndex - 1].last().dateMillis
                rows += Row.Silence(
                    gapMillis = gap,
                    label = silenceLabel(gap),
                    heightDp = silenceHeightDp(gap),
                    zigzag = gap >= WEEK_MS,
                )
            }
            val isToday = session.first().dateMillis >= todayStartMillis
            rows += Row.SessionHeader(
                sessionIndex = sessionIndex,
                startMillis = session.first().dateMillis,
                endMillis = session.last().dateMillis,
                messageCount = session.size,
                isToday = isToday,
            )

            session.forEachIndexed { index, slice ->
                val prev = if (index > 0) session[index - 1] else null
                val authorGroupStart = prev == null || prev.isMe != slice.isMe
                val marginLabel = when {
                    authorGroupStart -> formatTime(slice.dateMillis)
                    prev != null -> {
                        val deltaMs = slice.dateMillis - prev.dateMillis
                        if (deltaMs >= 2 * 60_000) {
                            val deltaMin = max(1, (deltaMs / 60_000.0).roundToInt())
                            "+$deltaMin min"
                        } else {
                            ""
                        }
                    }
                    else -> formatTime(slice.dateMillis)
                }
                rows += Row.Message(
                    slice = slice,
                    chrome = MessageChrome(
                        marginLabel = marginLabel,
                        showAxisNode = authorGroupStart && index > 0,
                        axisIsMe = slice.isMe,
                        showOutgoingRule = authorGroupStart && slice.isMe,
                        showOutgoingShortDash = !authorGroupStart && slice.isMe,
                        showIncomingGroupRule = !authorGroupStart && !slice.isMe,
                        showAuthorLabel = authorGroupStart,
                        isFirstInSession = index == 0,
                        isLastInSession = index == session.lastIndex,
                    ),
                )
            }
        }

        val last = messages.last()
        if (!last.isMe) {
            val wait = max(0L, nowMillis - last.dateMillis)
            val waitMin = max(1, (wait / 60_000.0).roundToInt())
            rows += Row.SansReponse(waitMillis = wait, waitMinutesRounded = waitMin)
        }
        return rows
    }

    fun summarize(messages: List<MessageSlice>, nowMillis: Long, weekMillis: Long = 7L * 24 * 60 * 60 * 1000L): ThreadSummary {
        if (messages.isEmpty()) return ThreadSummary(0, 0)
        val sessions = splitSessions(messages)
        val span = max(weekMillis, nowMillis - messages.first().dateMillis)
        val weeks = max(1, ((span + weekMillis - 1) / weekMillis).toInt())
        return ThreadSummary(sessionCount = sessions.size, spanWeeks = weeks)
    }

    fun splitSessions(messages: List<MessageSlice>): List<List<MessageSlice>> {
        if (messages.isEmpty()) return emptyList()
        val out = ArrayList<List<MessageSlice>>()
        var current = ArrayList<MessageSlice>()
        var lastDate = messages.first().dateMillis
        for (slice in messages) {
            if (current.isNotEmpty() && slice.dateMillis - lastDate > SESSION_GAP_MS) {
                out += current
                current = ArrayList()
            }
            current += slice
            lastDate = slice.dateMillis
        }
        if (current.isNotEmpty()) out += current
        return out
    }

    fun silenceHeightDp(gapMillis: Long): Int {
        return if (gapMillis >= WEEK_MS) 48 else 28
    }

    fun defaultSilenceLabel(gapMillis: Long): String {
        val days = gapMillis / (24 * 3_600_000L)
        return when {
            days >= 7 -> "${days} j sans message"
            days >= 1 -> "${days} j sans message"
            gapMillis >= NIGHT_GAP_MS -> {
                val hours = max(1, (gapMillis / 3_600_000L).toInt())
                "$hours h nuit"
            }
            else -> {
                val hours = max(1, (gapMillis / 3_600_000L).toInt())
                "$hours h"
            }
        }
    }
}