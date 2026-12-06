/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import java.io.File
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
class ComposeFinitionsVisualCaptureTest {

    @Test
    fun captureComposeFinitionsSlices() {
        val outDir = File(System.getenv("FINITIONS_CAPTURE_DIR") ?: "/opt/cursor/artifacts/finitions-capture")
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(dev.octoshrimpy.quik.R.style.AppTheme_Black)
        GalleryStripRobolectric.ensureAppComponent()
        ComposeFinitionsVisualCapture.captureAll(activity, outDir)
    }
}