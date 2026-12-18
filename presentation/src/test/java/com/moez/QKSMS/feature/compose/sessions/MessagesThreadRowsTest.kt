package dev.octoshrimpy.quik.feature.compose.sessions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessagesThreadRowsTest {

  private val t0 = 1_700_000_000_000L

  @Test
  fun legacyWhenDisabled() {
    val slices = listOf(
      ThreadSessionEngine.MessageSlice(1, t0, false),
      ThreadSessionEngine.MessageSlice(2, t0 + 60_000, true),
    )
    val plan = MessagesThreadRows.build(
      chronologieMoments = false,
      messages = slices,
      nowMillis = t0,
      todayStartMillis = t0,
      formatTime = { "12:00" },
      formatSessionDayTitle = { _, _ -> "" },
      silenceLabel = { "" },
      marginMinutesLabel = { "+$it min" },
    )
    assertTrue(plan.useLegacyMessageList)
    assertTrue(plan.rows.isEmpty())
  }

  @Test
  fun insertsHeaderSilenceAndMessagesWhenEnabled() {
    val gap = ThreadSessionEngine.SESSION_GAP_MS + 1
    val slices = listOf(
      ThreadSessionEngine.MessageSlice(1, t0, false),
      ThreadSessionEngine.MessageSlice(2, t0 + 10 * 60_000, false),
      ThreadSessionEngine.MessageSlice(3, t0 + 10 * 60_000 + gap, true),
    )
    val plan = MessagesThreadRows.build(
      chronologieMoments = true,
      messages = slices,
      nowMillis = t0 + 3 * gap,
      todayStartMillis = t0,
      formatTime = { "12:00" },
      formatSessionDayTitle = { _, _ -> "" },
      silenceLabel = { "" },
      marginMinutesLabel = { "+$it min" },
    )
    assertFalse(plan.useLegacyMessageList)
    assertEquals(
      listOf(
        ThreadSessionEngine.Row.SessionHeader::class,
        ThreadSessionEngine.Row.Message::class,
        ThreadSessionEngine.Row.Message::class,
        ThreadSessionEngine.Row.Silence::class,
        ThreadSessionEngine.Row.SessionHeader::class,
        ThreadSessionEngine.Row.Message::class,
      ),
      plan.rows.map { it::class },
    )
    assertTrue(plan.rows.none { it is ThreadSessionEngine.Row.SansReponse })
    val messages = plan.rows.filterIsInstance<ThreadSessionEngine.Row.Message>()
    assertEquals(listOf(1L, 2L, 3L), messages.map { it.slice.id })
    assertEquals(2, messages.count { it.chrome.isFirstInSession })
    assertEquals(1, MessagesThreadRows.adapterPositionForMessageId(plan, 1L))
    assertEquals(5, MessagesThreadRows.adapterPositionForMessageId(plan, 3L))
    assertEquals(null, MessagesThreadRows.adapterPositionForMessageId(plan, 999L))
  }
}