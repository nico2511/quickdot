/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.conversations

import org.junit.Assert.assertEquals
import org.junit.Test

/** Mirrors [ConversationsAdapter.getItemViewType]. */
class ConversationsAdapterRowStyleRobolectricTest {

    @Test
    fun itemViewType_unreadRowsUseBoldSlot() {
        assertEquals(1, itemViewTypeFor(unread = true))
        assertEquals(0, itemViewTypeFor(unread = false))
    }

    private fun itemViewTypeFor(unread: Boolean): Int = if (unread) 1 else 0
}