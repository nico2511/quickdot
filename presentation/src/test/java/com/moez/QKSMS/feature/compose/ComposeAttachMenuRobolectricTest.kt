/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.graphics.Color
import android.view.LayoutInflater
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RotateDrawable
import android.widget.ImageView
import androidx.constraintlayout.widget.ConstraintLayout
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ComposeActivityBinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class ComposeAttachMenuRobolectricTest {

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun attachMenu_open_opaqueChips_iconsNotRotated() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme_Black)
        val root =
            LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
                as ConstraintLayout
        val binding = ComposeActivityBinding.bind(root)
        val onSurface = Color.WHITE
        ComposeAttachMenuChrome.applyTheme(binding, onSurface)
        ComposeAttachMenuChrome.applyOpenState(
            binding = binding,
            attaching = true,
            menuElevationPx = 24f,
            shadeElevationPx = 8f,
        )

        assertEquals(0f, binding.attach.rotation)
        assertEquals(0f, binding.attachAFileIcon.rotation)
        assertEquals(1f, binding.attachAFileLabel.alpha)
        assertEquals(1f, binding.contactLabel.alpha)
        assertTrue((binding.contactLabel.background as GradientDrawable).color?.defaultColor?.ushr(24)?.and(0xFF) ?: 0 >= 255)
        assertTrue((binding.attachAFileIcon.background as GradientDrawable).color?.defaultColor?.ushr(24)?.and(0xFF) ?: 0 >= 255)
        assertTrue(binding.attach.drawable is RotateDrawable)
        assertTrue(binding.attach.elevation > binding.shadeBackground.elevation)
        assertEquals(onSurface, binding.contactLabel.currentTextColor)
    }

    @Test
    fun attachMenu_galleryMenuLabel_matchesOtherLabelChrome() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme_Black)
        val root =
            LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
                as ConstraintLayout
        val binding = ComposeActivityBinding.bind(root)
        val onSurface = Color.WHITE
        ComposeAttachMenuChrome.applyTheme(binding, onSurface)

        val contactFill = ComposeAttachMenuChrome.backgroundFillAlpha(binding.contactLabel)
        val galleryFill = ComposeAttachMenuChrome.backgroundFillAlpha(binding.galleryLabel)
        assertEquals(binding.contactLabel.currentTextColor, binding.galleryLabel.currentTextColor)
        assertEquals(contactFill, galleryFill)
        assertEquals(1f, binding.galleryLabel.alpha)
        assertTrue(galleryFill >= 255)
    }

    @Test
    fun attachMenu_closed_plusIcon() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root =
            LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
                as ConstraintLayout
        val binding = ComposeActivityBinding.bind(root)
        ComposeAttachMenuChrome.applyTheme(binding, Color.BLACK)
        ComposeAttachMenuChrome.applyOpenState(
            binding = binding,
            attaching = false,
            menuElevationPx = 24f,
            shadeElevationPx = 8f,
        )
        assertFalse(binding.attach.drawable is RotateDrawable)
        assertEquals(0f, binding.attach.elevation)
    }
}