/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class ThreadSessionLabelsI18nRobolectricTest {

    private val hour = 3_600_000L
    private val day = 24 * hour

    @Test
    @Config(qualifiers = "en")
    fun silenceLabels_english() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val labels = ThreadSessionLabels(app.resources)
        assertEquals("3 h", labels.silenceLabel(3 * hour))
        assertEquals("9 h overnight", labels.silenceLabel(9 * hour))
        assertEquals("2 days without messages", labels.silenceLabel(2 * day))
    }

    @Test
    @Config(qualifiers = "fr-rFR")
    fun silenceLabels_french() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val labels = ThreadSessionLabels(app.resources)
        assertEquals("3 h", labels.silenceLabel(3 * hour))
        assertEquals("9 h nuit", labels.silenceLabel(9 * hour))
        assertEquals("2 j sans message", labels.silenceLabel(2 * day))
    }

    @Test
    @Config(qualifiers = "fr-rFR")
    fun cameraPill_otpTapToCopy_french() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        assertEquals("Appuyer pour copier", app.getString(R.string.camera_pill_otp_tap_to_copy))
    }
}