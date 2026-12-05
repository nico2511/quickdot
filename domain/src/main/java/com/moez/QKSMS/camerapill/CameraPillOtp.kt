/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import java.util.regex.Pattern

object CameraPillOtp {

    private val CODE = Pattern.compile("\\d{4,8}")

    fun extractCode(text: String): String? {
        if (!OtpCodeHeuristics.containsOtpCode(text)) {
            return null
        }
        val matcher = CODE.matcher(text)
        return if (matcher.find()) matcher.group() else null
    }

    fun initials(displayName: String): String {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }

    fun firstName(displayName: String): String =
        displayName.trim().split(Regex("\\s+")).firstOrNull().orEmpty().ifBlank { displayName }
}