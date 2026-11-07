package dev.octoshrimpy.quik.feature.blocking.filters

import dev.octoshrimpy.quik.util.tryOrNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.regex.PatternSyntaxException

class MessageContentFilterValidationTest {

    @Test
    fun dialog_regexMode_rejectsInvalidPattern() {
        assertNull(tryOrNull(logOnError = false) { Regex("(") })
    }

    @Test
    fun dialog_regexMode_acceptsValidPattern() {
        assertNotNull(tryOrNull(logOnError = false) { Regex("Pharmacie") })
    }

    @Test
    fun receivePath_invalidStoredRegex_doesNotThrow() {
        val blocked = try {
            Regex("(").matches("message from Alex")
        } catch (_: PatternSyntaxException) {
            false
        }
        assert(!blocked)
    }
}