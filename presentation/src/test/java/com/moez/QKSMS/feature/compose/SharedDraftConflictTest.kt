package dev.octoshrimpy.quik.feature.compose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedDraftConflictTest {

    @Test
    fun promptsWhenDraftDiffersFromSharedText() {
        assertTrue(SharedDraftConflict.shouldPrompt("Hello Alex", "Pickup at pharmacy"))
    }

    @Test
    fun doesNotPromptWhenDraftMatchesSharedText() {
        assertFalse(SharedDraftConflict.shouldPrompt("Same text", "Same text"))
    }

    @Test
    fun appendJoinsWithNewline() {
        assertEquals(
            "Draft line\nShared line",
            SharedDraftConflict.append("Draft line", "Shared line"),
        )
    }
}