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
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = android.app.Application::class,
)
class Compose079GalleryRealPathTest {

    private val threadId = 79_001L

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun composeOpenPath_loadedRealmResults_galleryVisibleInViewport() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(root.findViewById(R.id.conversationAttachmentGallery))
        val binder = ConversationAttachmentGalleryBinder(activity)

        val message = incomingOctetStreamPhoto()
        val results = mockRealmResults(listOf(message), loaded = true)
        val lastShow = bindLikeComposeActivity(
            root = root,
            strip = strip,
            binder = binder,
            threadId = threadId,
            results = results,
        )
        layout(activity, root)

        assertTrue(lastShow)
        assertEquals(View.VISIBLE, strip.root.visibility)
        assertTrue(strip.root.height > 0)
        assertTrue(strip.galleryCapsuleRow.childCount >= 1)
        val toolbar = root.findViewById<View>(R.id.toolbar)
        assertTrue(strip.root.top >= toolbar.bottom)
        assertTrue(strip.root.bottom <= root.height)
    }

    @Test
    fun composeOpenPath_mmsPartsArriveAfterMessages_coordinatorRefreshesStrip() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(root.findViewById(R.id.conversationAttachmentGallery))
        val binder = ConversationAttachmentGalleryBinder(activity)

        val message = Message().apply {
            id = 79_101L
            this.threadId = threadId
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_SENT
            date = 1_700_000_100_000L
        }
        val results = mockRealmResults(listOf(message), loaded = true)
        val coordinator = ConversationGalleryStripCoordinator()
        var itemCount = -1
        coordinator.onResultsChanged = { updated ->
            itemCount = ConversationAttachmentGalleryStrip.bindFromResults(
                strip, binder, threadId, updated, loading = false, {},
            ).galleryItems.size
        }
        coordinator.onResultsChanged?.invoke(results)
        assertEquals(0, itemCount)

        message.parts.add(
            MmsPart().apply {
                id = 79_201L
                messageId = 79_101L
                type = "image/jpeg"
                name = "bnb-dinan-terrasse.jpg"
            },
        )
        coordinator.onResultsChanged?.invoke(results)
        assertEquals(1, itemCount)
    }

    private fun bindLikeComposeActivity(
        root: ConstraintLayout,
        strip: ConversationAttachmentGalleryStripBinding,
        binder: ConversationAttachmentGalleryBinder,
        threadId: Long,
        results: RealmResults<Message>,
    ): Boolean {
        val bind = ConversationAttachmentGalleryStrip.bindFromResults(
            strip = strip,
            galleryBinder = binder,
            threadId = threadId,
            results = results,
            loading = false,
            onGalleryItemClick = {},
        )
        ComposeAttachmentGalleryStripChrome.applyMessageListTop(
            content = root,
            showGalleryStrip = bind.show,
            showSendAsGroupBar = false,
        )
        return bind.show
    }

    private fun incomingOctetStreamPhoto(): Message = Message().apply {
        id = 79_201L
        this.threadId = this@Compose079GalleryRealPathTest.threadId
        type = Message.TYPE_MMS
        boxId = Telephony.Mms.MESSAGE_BOX_INBOX
        date = 1_700_000_200_000L
        parts.add(
            MmsPart().apply {
                id = 79_301L
                messageId = 79_201L
                type = "application/octet-stream"
                name = "bnb-dinan-salon.jpg"
            },
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun mockRealmResults(messages: List<Message>, loaded: Boolean): RealmResults<Message> {
        val results = mock(RealmResults::class.java) as RealmResults<Message>
        `when`(results.isValid).thenReturn(true)
        `when`(results.isLoaded).thenReturn(loaded)
        `when`(results.size).thenReturn(messages.size)
        messages.forEachIndexed { index, message -> `when`(results[index]).thenReturn(message) }
        return results
    }

    private fun layout(activity: Activity, root: View) {
        val w = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val h = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(w, h)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
    }
}