/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

object SharedDraftConflict {

    fun shouldPrompt(existingDraft: String, sharedText: String): Boolean {
        if (sharedText.isBlank()) return false
        val existing = existingDraft.trim()
        if (existing.isEmpty()) return false
        return existing != sharedText.trim()
    }

    fun append(existing: String, shared: String): String = when {
        existing.isBlank() -> shared
        shared.isBlank() -> existing
        else -> "${existing.trimEnd()}\n${shared.trim()}"
    }
}