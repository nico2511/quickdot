package dev.octoshrimpy.quik.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentColorTest {

    @Test
    fun parseAccentHexAcceptsHashAndPlain() {
        assertEquals(QuickdotDesignTokens.PRIMARY, parseAccentHex("#D71921"))
        assertEquals(QuickdotDesignTokens.PRIMARY, parseAccentHex("d71921"))
    }

    @Test
    fun parseAccentHexRejectsInvalid() {
        assertNull(parseAccentHex(""))
        assertNull(parseAccentHex("GGGGGG"))
        assertNull(parseAccentHex("E1060"))
        assertNull(parseAccentHex("#E106001"))
    }

    @Test
    fun formatAccentHexIsUppercaseRgb() {
        assertEquals("D71921", formatAccentHex(QuickdotDesignTokens.PRIMARY))
    }

    @Test
    fun textColorOnAccentPicksHigherContrast() {
        assertEquals(0xFFFFFFFF.toInt(), textColorOnAccent(QuickdotDesignTokens.PRIMARY))
        assertEquals(0xFF000000.toInt(), textColorOnAccent(0xFFB8860B.toInt()))
    }

    @Test
    fun accentContrastTooLowFlagsPaleOnWhite() {
        val surface = 0xFFFFFF.toInt()
        assertTrue(accentContrastTooLow(0xFFF3F3F3.toInt(), surface))
        assertFalse(accentContrastTooLow(QuickdotDesignTokens.PRIMARY, surface))
    }

    @Test
    fun accentContrastRatioIsSymmetric() {
        val ratio = accentContrastRatio(QuickdotDesignTokens.PRIMARY, 0xFFFFFF.toInt())
        assertEquals(ratio, accentContrastRatio(0xFFFFFF.toInt(), QuickdotDesignTokens.PRIMARY and 0xFFFFFF), 0.001)
        assertTrue(ratio > WCAG_ACCENT_SURFACE_MIN_RATIO)
    }

    @Test
    fun accentTextOnSurface_meetsContrastOnDrawerCardSurfaces() {
        val accent = QuickdotDesignTokens.PRIMARY
        val lightBubble = 0xFFE8E8E8.toInt()
        val darkBubble = 0xFF1A1A1A.toInt()
        val lightInk = accentTextOnSurface(accent, lightBubble)
        val darkInk = accentTextOnSurface(accent, darkBubble)
        assertTrue(accentContrastRatio(lightInk, lightBubble) >= WCAG_ACCENT_TEXT_MIN_RATIO)
        assertTrue(accentContrastRatio(darkInk, darkBubble) >= WCAG_ACCENT_TEXT_MIN_RATIO)
        assertTrue(accentRelativeLuminance(lightInk) < accentRelativeLuminance(lightBubble))
        assertTrue(accentRelativeLuminance(darkInk) > accentRelativeLuminance(darkBubble))
    }
}
