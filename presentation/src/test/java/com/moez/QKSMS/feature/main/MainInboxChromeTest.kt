/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.main

import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.repository.ConversationRepository
import io.realm.RealmResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class MainInboxChromeTest {

    @Test
    fun formatSimSlotLabel_singleSim() {
        assertEquals("1", MainInboxChrome.formatSimSlotLabel(listOf(0)))
    }

    @Test
    fun formatSimSlotLabel_dualSim() {
        assertEquals("1/2", MainInboxChrome.formatSimSlotLabel(listOf(0, 1)))
    }

    @Test
    fun formatSimSlotLabel_emptyIsNull() {
        assertNull(MainInboxChrome.formatSimSlotLabel(emptyList()))
    }

    @Test
    fun loadInbox_passesUnreadOnlyFlag() {
        val repo = mock(ConversationRepository::class.java)
        @Suppress("UNCHECKED_CAST")
        val results = mock(RealmResults::class.java) as RealmResults<Conversation>
        `when`(repo.getConversations(unreadAtTop = true, archived = false, unreadOnly = true)).thenReturn(results)

        val loaded = MainInboxChrome.loadInbox(repo, unreadAtTop = true, unreadOnly = true)
        assertEquals(results, loaded)
        verify(repo).getConversations(unreadAtTop = true, archived = false, unreadOnly = true)
    }
}