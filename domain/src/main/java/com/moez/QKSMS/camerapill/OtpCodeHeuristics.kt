/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import java.util.regex.Pattern

/**
 * Heuristique OTP minimale pour l'île caméra (mot-clé + chiffres),
 * extraite de la politique « Maintenant » sans dépendance à ce module.
 */
object OtpCodeHeuristics {

    private val OTP_KEYWORDS = Pattern.compile(
        "(?i)(code|otp|v[eé]rification|connexion|password|mot\\s*de\\s*passe)",
    )
    private val OTP_DIGITS = Pattern.compile("\\d{4,8}")

    fun containsOtpCode(text: String): Boolean {
        if (text.isBlank()) {
            return false
        }
        if (!OTP_KEYWORDS.matcher(text).find()) {
            return false
        }
        return OTP_DIGITS.matcher(text).find()
    }
}