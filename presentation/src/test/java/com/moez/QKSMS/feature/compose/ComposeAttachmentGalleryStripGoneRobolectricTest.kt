/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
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
class ComposeAttachmentGalleryStripGoneRobolectricTest {

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun emptyGallery_stripGone_messageListBelowToolbar() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(root.findViewById(R.id.conversationAttachmentGallery))
        ComposeAttachmentGalleryStripChrome.setStripShown(strip, shown = false, step = "test_empty")
        ConversationAttachmentGalleryBinder(activity).bind(strip, emptyList()) { }
        assertEquals(View.GONE, strip.root.visibility)
        assertEquals(0, strip.galleryCapsuleRow.childCount)
        assertEquals(View.GONE, strip.galleryRule.visibility)

        ComposeAttachmentGalleryStripChrome.applyMessageListTop(root, showGalleryStrip = false, showSendAsGroupBar = false)
        val toolbar = root.findViewById<View>(R.id.toolbar)
        val messageList = root.findViewById<View>(R.id.messageList)

        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(width, height)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        assertEquals(View.GONE, strip.root.visibility)
        assertTrue(strip.root.measuredHeight == 0 || strip.root.height == 0)
        val gapPx = (16 * activity.resources.displayMetrics.density).toInt()
        assertTrue(messageList.top >= toolbar.bottom)
        assertTrue(
            "messageList.top=${messageList.top} toolbar.bottom=${toolbar.bottom}",
            messageList.top <= toolbar.bottom + gapPx,
        )
    }

    @Test
    fun withGalleryItems_stripVisible_hasHeight() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(root.findViewById(R.id.conversationAttachmentGallery))
        val items = listOf(
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", System.currentTimeMillis(), null,
            ),
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                2L, 20L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.VCARD,
                "carte", System.currentTimeMillis() - 1, null,
            ),
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
        ComposeAttachmentGalleryStripChrome.setStripShown(strip, shown = true, step = "test_visible")
        assertEquals(View.VISIBLE, strip.root.visibility)
        assertTrue(strip.galleryCapsuleRow.childCount > 0)
    }

    @Test
    fun withGalleryItems_messageListTopAtOrBelowStripBottom() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(root.findViewById(R.id.conversationAttachmentGallery))
        val items = listOf(
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", System.currentTimeMillis(), null,
            ),
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
        ComposeAttachmentGalleryStripChrome.setStripShown(strip, shown = true, step = "test_layout")
        ComposeAttachmentGalleryStripChrome.applyMessageListTop(root, showGalleryStrip = true, showSendAsGroupBar = false)
        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        messageList.layoutManager = LinearLayoutManager(activity).apply { stackFromEnd = true }

        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(width, height)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        assertTrue(strip.root.bottom > strip.root.top)
        assertTrue(
            "messageList.top=${messageList.top} strip.bottom=${strip.root.bottom}",
            messageList.top >= strip.root.bottom - 1,
        )
    }
}