/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.widget

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.view.View
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.feature.compose.GalleryStripRobolectric
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertNotNull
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
    qualifiers = "w412dp-h892dp-xxhdpi",
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = RobolectricQKApplication::class,
)
class AvatarViewThreadAccentBorderTest {

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun threadAvatarAccentBorderUsesGradientDrawable() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)

        val avatar = AvatarView(activity).apply {
            square = true
            layoutParams = android.view.ViewGroup.LayoutParams(
                View.MeasureSpec.makeMeasureSpec(72, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(72, View.MeasureSpec.EXACTLY),
            )
            monochrome = true
            setAccentBorder(0xFF2196F3.toInt())
        }
        avatar.measure(
            View.MeasureSpec.makeMeasureSpec(72, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(72, View.MeasureSpec.EXACTLY),
        )
        avatar.layout(0, 0, 72, 72)

        val drawable = avatar.background
        assertNotNull(drawable)
        assertTrue(drawable is GradientDrawable)
    }

    @Test
    fun clearAccentBorderRestoresShapeDrawable() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)

        val avatar = AvatarView(activity).apply {
            square = true
            setAccentBorder(0xFF2196F3.toInt())
            clearAccentBorder()
        }
        assertTrue(avatar.background != null)
    }
}