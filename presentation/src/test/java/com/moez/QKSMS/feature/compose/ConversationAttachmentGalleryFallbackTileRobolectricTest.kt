/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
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
class ConversationAttachmentGalleryFallbackTileRobolectricTest {

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun vcardFallbackTile_iconAboveLabel_noOverlap() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root =
            activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip =
            ConversationAttachmentGalleryStripBinding.bind(
                root.findViewById(R.id.conversationAttachmentGallery),
            )
        val item = ConversationAttachmentGallery.Item(
            2L,
            20L,
            ConversationAttachmentGallery.ThumbKind.VCARD,
            "carte",
            0L,
            null,
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, listOf(item)) { }
        val cell = strip.galleryCapsuleRow.getChildAt(0)
        val icon = cell.findViewById<ImageView>(R.id.galleryFallbackIcon)
        val label = cell.findViewById<TextView>(R.id.galleryFileLabel)

        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        cell.measure(width, height)
        cell.layout(0, 0, cell.measuredWidth, cell.measuredHeight)

        assertTrue(icon.bottom <= label.top)
        assertEquals(View.VISIBLE, icon.visibility)
        assertEquals(View.VISIBLE, label.visibility)
    }

    @Test
    fun stripLabel_fullyWithinMeasuredBounds() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val config = activity.resources.configuration
        config.setLocale(java.util.Locale.FRANCE)
        activity.resources.updateConfiguration(config, activity.resources.displayMetrics)

        val root =
            activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip =
            ConversationAttachmentGalleryStripBinding.bind(
                root.findViewById(R.id.conversationAttachmentGallery),
            )
        ConversationAttachmentGalleryBinder(activity).bind(
            strip,
            listOf(
                ConversationAttachmentGallery.Item(
                    1L, 10L, ConversationAttachmentGallery.ThumbKind.IMAGE,
                    "photo", 0L, null,
                ),
            ),
        ) { }
        ComposeAttachmentGalleryStripChrome.setStripShown(strip, shown = true, step = "test")

        val width = View.MeasureSpec.makeMeasureSpec(412, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        strip.root.measure(width, height)
        strip.root.layout(0, 0, strip.root.measuredWidth, strip.root.measuredHeight)

        val label = strip.galleryStripLabel
        assertTrue(label.left >= 0)
        assertTrue(label.right <= strip.root.width)
        assertTrue(label.width >= label.paint.measureText("PJ").toInt())
    }
}