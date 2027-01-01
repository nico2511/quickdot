package dev.octoshrimpy.quik.feature.blocking.numbers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedNumberDialogValidationTest {

    @Test
    fun blankAddress_isRejected() {
        assertTrue(BlockedNumberDialogValidation.isBlank(""))
        assertTrue(BlockedNumberDialogValidation.isBlank("   "))
    }

    @Test
    fun nonBlankAddress_isAccepted() {
        assertFalse(BlockedNumberDialogValidation.isBlank("+33 6 00 00 00 01"))
    }
}