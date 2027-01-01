package dev.octoshrimpy.quik.feature.themepicker

import dev.octoshrimpy.quik.util.parseAccentHex
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePickerHexIncompleteTest {

    @Test
    fun incompleteHex_isRejectedOnCommit() {
        assertNull(parseAccentHex("D719"))
        assertTrue(ThemePickerHexValidation.shouldShowIncompleteError("D719"))
    }

    @Test
    fun completeHex_isAcceptedOnCommit() {
        assertFalse(ThemePickerHexValidation.shouldShowIncompleteError("D71921"))
    }

    @Test
    fun blankHex_showsNoError() {
        assertFalse(ThemePickerHexValidation.shouldShowIncompleteError(""))
    }
}