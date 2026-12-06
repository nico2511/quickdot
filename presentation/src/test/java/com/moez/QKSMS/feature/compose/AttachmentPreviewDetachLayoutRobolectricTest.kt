/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class AttachmentPreviewDetachLayoutRobolectricTest {

    @Test
    fun detach_closeButton_anchoredOnThumbnailWith48dpTouchTarget() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val item = activity.layoutInflater.inflate(R.layout.attachment_file_list_item, null, false)
        val bounds = item.findViewById<FrameLayout>(R.id.thumbnailBounds)
        val detach = item.findViewById<ImageView>(R.id.detach)
        val density = activity.resources.displayMetrics.density
        val touchPx = (48 * density).toInt()

        val width = View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY)
        item.measure(width, height)
        item.layout(0, 0, item.measuredWidth, item.measuredHeight)

        assertEquals(bounds, detach.parent)
        assertEquals(touchPx, detach.measuredWidth)
        assertEquals(touchPx, detach.measuredHeight)
        assertTrue(detach.top >= 0)
        assertTrue(detach.left >= 0)
        assertTrue(detach.right <= bounds.width)
        assertTrue(detach.bottom <= bounds.height)
    }
}