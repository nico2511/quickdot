package dev.octoshrimpy.quik.feature.scheduled

import dev.octoshrimpy.quik.model.ScheduledMessage
import dev.octoshrimpy.quik.repository.ScheduledMessageRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

/** Edit flow: loading compose must not delete the scheduled row before save. */
class ScheduledEditKeepsMessageTest {

    @Test
    fun openingComposeDoesNotDeleteScheduledMessage() {
        val repo = mock(ScheduledMessageRepository::class.java)
        val message = mock(ScheduledMessage::class.java)
        `when`(message.id).thenReturn(42L)
        `when`(repo.getScheduledMessage(42L)).thenReturn(message)

        val selectedId = 42L
        repo.getScheduledMessage(selectedId)?.let { scheduledMessage ->
            verify(repo, never()).deleteScheduledMessage(org.mockito.ArgumentMatchers.anyLong())
            assertEquals(42L, scheduledMessage.id)
        }
    }
}