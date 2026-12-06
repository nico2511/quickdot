/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.provider.Telephony
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import io.realm.RealmResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = android.app.Application::class,
)
class ConversationAttachmentGalleryStripIntegrationTest {

    private lateinit var activity: Activity

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
    }

    @Test
    fun realmResultsOutgoingMmsPhoto_galleryStripVisible_withThumbnail() {
        val threadId = 76_001L
        val message = outgoingMmsPhoto()
        val results = mockRealmResults(listOf(message))

        val layoutRoot = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(layoutRoot.findViewById(R.id.conversationAttachmentGallery))
        val binder = ConversationAttachmentGalleryBinder(activity)
        val bind = ConversationAttachmentGalleryStrip.bindFromResults(
            strip = strip,
            galleryBinder = binder,
            threadId = threadId,
            results = results,
            loading = false,
            onGalleryItemClick = {},
        )

        assertEquals(1, bind.galleryItems.size)
        assertTrue(bind.show)
        assertEquals(View.VISIBLE, strip.root.visibility)
        assertEquals(View.VISIBLE, strip.galleryStripLabel.visibility)
        assertTrue(strip.galleryCapsuleRow.childCount >= 1)
    }

    @Test
    fun supplementalThreadParts_showStripWhenMessagePartsEmpty() {
        val threadId = 82_600L
        val message = Message().apply {
            id = 82_601L
            this.threadId = threadId
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            date = 1_700_000_300_000L
        }
        val detachedPart = MmsPart().apply {
            id = 82_701L
            messageId = 82_601L
            type = "image/jpeg"
            name = "bnb-dinan-salon.jpg"
        }
        val results = mockRealmResults(listOf(message))
        val layoutRoot = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(layoutRoot.findViewById(R.id.conversationAttachmentGallery))
        val binder = ConversationAttachmentGalleryBinder(activity)
        val bind = ConversationAttachmentGalleryStrip.bindFromResults(
            strip = strip,
            galleryBinder = binder,
            threadId = threadId,
            results = results,
            loading = false,
            onGalleryItemClick = {},
            supplementalThreadParts = listOf(detachedPart),
        )
        assertEquals(1, bind.galleryItems.size)
        assertTrue(bind.show)
        assertEquals(View.VISIBLE, strip.root.visibility)
    }

    @Test
    fun galleryUsesSamePartFilterAsPartsAdapter_outgoingSent() {
        val message = outgoingMmsPhoto()
        val galleryCount = dev.octoshrimpy.quik.model.ConversationAttachmentGallery
            .fromMessages(listOf(message), threadId = 7).size
        val partsCount = message.parts.count { part ->
            !part.type.equals("application/smil", true) &&
                part.type.lowercase() != "text/plain"
        }
        assertEquals(partsCount, galleryCount)
        assertEquals(1, galleryCount)
    }

    private fun outgoingMmsPhoto(): Message = Message().apply {
        id = 76_101L
        threadId = 76_001L
        type = Message.TYPE_MMS
        boxId = Telephony.Mms.MESSAGE_BOX_SENT
        date = 1_700_000_000_000L
        attachmentType = Message.AttachmentType.IMAGE
        parts.add(
            MmsPart().apply {
                id = 76_201L
                messageId = 76_101L
                type = "image/jpeg"
                name = "maquette-terrasse.jpg"
            },
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun mockRealmResults(messages: List<Message>): RealmResults<Message> {
        val results = mock(RealmResults::class.java) as RealmResults<Message>
        `when`(results.isValid).thenReturn(true)
        `when`(results.isLoaded).thenReturn(true)
        `when`(results.size).thenReturn(messages.size)
        messages.forEachIndexed { index, message ->
            `when`(results[index]).thenReturn(message)
        }
        return results
    }
}