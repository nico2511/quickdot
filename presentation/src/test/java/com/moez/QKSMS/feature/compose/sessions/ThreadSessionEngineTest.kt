/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadSessionEngineTest {

    private val t0 = 1_000_000L
    private val hour = 3_600_000L
    private val day = 24 * hour

    @Test
    fun splitSessions_respects52MinuteGap() {
        val messages = listOf(
            ThreadSessionEngine.MessageSlice(1, t0, false),
            ThreadSessionEngine.MessageSlice(2, t0 + 30 * 60_000, false),
            ThreadSessionEngine.MessageSlice(3, t0 + 30 * 60_000 + ThreadSessionEngine.SESSION_GAP_MS + 1, false),
        )
        val sessions = ThreadSessionEngine.splitSessions(messages)
        assertEquals(2, sessions.size)
        assertEquals(2, sessions[0].size)
        assertEquals(1, sessions[1].size)
    }

    @Test
    fun buildRows_insertsSilenceHeaderAndSansReponse() {
        val messages = listOf(
            ThreadSessionEngine.MessageSlice(1, t0, false),
            ThreadSessionEngine.MessageSlice(2, t0 + 10 * 60_000, true),
            ThreadSessionEngine.MessageSlice(3, t0 + day + hour, false),
        )
        val rows = ThreadSessionEngine.buildRows(
            messages = messages,
            nowMillis = t0 + day + hour + 26 * 60_000,
            todayStartMillis = t0 + day,
            formatTime = { "19:42" },
            formatSessionDayTitle = { _, isToday -> if (isToday) "Aujourd'hui" else "Dim. 29 nov." },
            silenceLabel = { "2 h" },
            marginMinutesLabel = { "+$it min" },
        )
        val types = rows.map { it::class.java.simpleName }
        assertTrue(types.contains("SessionHeader"))
        assertTrue(types.contains("Silence"))
        assertTrue(types.contains("SansReponse"))
        assertEquals("SansReponse", types.last())
    }

    @Test
    fun authorGroup_marginLabels() {
        val messages = listOf(
            ThreadSessionEngine.MessageSlice(1, t0, false),
            ThreadSessionEngine.MessageSlice(2, t0 + 9 * 60_000, false),
            ThreadSessionEngine.MessageSlice(3, t0 + 20 * 60_000, true),
        )
        val rows = ThreadSessionEngine.buildRows(
            messages = messages,
            nowMillis = t0 + hour,
            todayStartMillis = t0,
            formatTime = { _ -> "10:00" },
            formatSessionDayTitle = { _, _ -> "Aujourd'hui" },
            silenceLabel = { "2 h" },
            marginMinutesLabel = { "+$it min" },
        ).filterIsInstance<ThreadSessionEngine.Row.Message>()
        assertEquals("10:00", rows[0].chrome.marginLabel)
        assertEquals("+9 min", rows[1].chrome.marginLabel)
        assertTrue(rows[2].chrome.showAxisNode)
        assertTrue(rows[2].chrome.showOutgoingRule)
    }

    @Test
    fun silenceHeight_logBounded() {
        val short = ThreadSessionEngine.silenceHeightDp(2 * hour)
        val long = ThreadSessionEngine.silenceHeightDp(10 * day)
        assertEquals(28, short)
        assertEquals(48, long)
    }

    @Test
    fun summarize_sessionsAndWeeks() {
        val messages = listOf(
            ThreadSessionEngine.MessageSlice(1, t0, false),
            ThreadSessionEngine.MessageSlice(2, t0 + 3 * day, false),
            ThreadSessionEngine.MessageSlice(3, t0 + 10 * day, false),
        )
        val summary = ThreadSessionEngine.summarize(messages, nowMillis = t0 + 14 * day)
        assertEquals(3, summary.sessionCount)
        assertTrue(summary.spanWeeks >= 2)
    }
}