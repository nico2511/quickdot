package dev.octoshrimpy.quik.feature.themepicker

import dev.octoshrimpy.quik.util.parseAccentHex

object ThemePickerHexValidation {

    fun shouldShowIncompleteError(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return false
        return parseAccentHex(trimmed) == null
    }
}