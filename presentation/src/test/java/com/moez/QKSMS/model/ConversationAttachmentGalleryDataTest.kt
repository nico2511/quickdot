/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import android.provider.Telephony
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationAttachmentGalleryDataTest {

    @Test
    fun fromMessages_outgoingAndIncomingMmsImage_partsIndexed() {
        val incoming = mmsPhoto(
            id = 801L,
            partId = 8010L,
            box = Telephony.Mms.MESSAGE_BOX_INBOX,
            date = 3L,
            mime = "image/jpeg",
        )
        val outgoing = mmsPhoto(
            id = 802L,
            partId = 8020L,
            box = Telephony.Mms.MESSAGE_BOX_SENT,
            date = 4L,
            mime = "image/jpeg",
        )
        val items = ConversationAttachmentGallery.fromMessages(listOf(outgoing, incoming))
        assertEquals(2, items.size)
        assertEquals(802L, items[0].messageId)
        assertEquals(801L, items[1].messageId)
        assertTrue(items.all { it.kind == ConversationAttachmentGallery.ThumbKind.IMAGE })
    }

    @Test
    fun fromMessages_incomingOctetStreamJpg_countsAsImage() {
        val incoming = mmsPhoto(
            id = 805L,
            partId = 8050L,
            box = Telephony.Mms.MESSAGE_BOX_INBOX,
            date = 6L,
            mime = "application/octet-stream",
            name = "bnb-dinan-salon.jpg",
        )
        val items = ConversationAttachmentGallery.fromMessages(listOf(incoming))
        assertEquals(1, items.size)
        assertEquals(ConversationAttachmentGallery.ThumbKind.IMAGE, items[0].kind)
    }

    @Test
    fun fromMessages_outgoingEmptyTypeWithJpgName_countsAsImage() {
        val outgoing = mmsPhoto(
            id = 803L,
            partId = 8030L,
            box = Telephony.Mms.MESSAGE_BOX_SENT,
            date = 5L,
            mime = "",
            name = "bnb-terrasse.jpg",
        )
        val items = ConversationAttachmentGallery.fromMessages(listOf(outgoing))
        assertEquals(1, items.size)
        assertEquals("bnb-terrasse.jpg", items[0].partName)
    }

    @Test
    fun fromMessages_textOnlyMms_emptyGallery() {
        val mms = Message().apply {
            id = 804
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            parts.add(
                MmsPart().apply {
                    id = 8040
                    type = "text/plain"
                    text = "Bonjour maquette"
                },
            )
        }
        assertTrue(ConversationAttachmentGallery.fromMessages(listOf(mms)).isEmpty())
    }

    private fun mmsPhoto(
        id: Long,
        partId: Long,
        box: Int,
        date: Long,
        mime: String,
        name: String = "maquette.jpg",
    ): Message = Message().apply {
        this.id = id
        threadId = 7
        type = Message.TYPE_MMS
        boxId = box
        this.date = date
        attachmentType = Message.AttachmentType.IMAGE
        parts.add(
            MmsPart().apply {
                this.id = partId
                messageId = id
                type = mime
                this.name = name
            },
        )
    }
}