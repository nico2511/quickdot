/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.main

import android.content.Context
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.repository.ConversationRepository
import io.realm.RealmResults
import dev.octoshrimpy.quik.model.Conversation

/** Header chrome and inbox list helpers for the conversations screen. */
object MainInboxChrome {

    fun loadInbox(
        repo: ConversationRepository,
        unreadAtTop: Boolean,
        unreadOnly: Boolean,
    ): RealmResults<Conversation> = repo.getConversations(
        unreadAtTop = unreadAtTop,
        archived = false,
        unreadOnly = unreadOnly,
    )

    /** "1", "1/2", etc. from zero-based slot indices; null when none. */
    fun formatSimSlotLabel(simSlotIndices: List<Int>): String? {
        if (simSlotIndices.isEmpty()) return null
        val labels = simSlotIndices.map { it + 1 }.sorted().distinct()
        if (labels.isEmpty()) return null
        return labels.joinToString("/")
    }

    fun unreadFilterContentDescription(context: Context, active: Boolean): String =
        if (active) {
            context.getString(R.string.main_filter_unread_cd_active)
        } else {
            context.getString(R.string.main_filter_unread_cd)
        }
}