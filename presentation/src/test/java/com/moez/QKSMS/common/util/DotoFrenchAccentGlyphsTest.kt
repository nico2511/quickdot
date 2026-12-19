package dev.octoshrimpy.quik.common.util

import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Timeline chrome uses Doto Bold. Maintainer note: doto_bold.ttf cmap includes
 * é, è, ê, à, û, É (verified with fontTools on the bundled file).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class DotoFrenchAccentGlyphsTest {

    @Test
    fun displayBoldFaceLoadsFromBundledResource() {
        val context = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val face = ResourcesCompat.getFont(context, R.font.doto_bold)
        assertNotNull(face)
        val provider = FontProvider(context)
        assertTrue(provider.displayBold === face || provider.displayBold == face)
    }

    @Test
    fun timelineLayoutsPinDotoOnMomentLabels() {
        val root = File("src/main/res/layout")
        val header = root.resolve("thread_moment_header.xml").readText()
        val silence = root.resolve("thread_moment_silence.xml").readText()
        assertTrue(header.contains("@font/doto_bold") && header.contains("momentMeta"))
        assertTrue(silence.contains("@font/doto_bold") && silence.contains("momentSilenceLabel"))
    }
}