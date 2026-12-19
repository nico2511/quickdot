package dev.octoshrimpy.quik.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickdotDesignTokensTest {

    @Test
    fun primaryIsNothingRed() {
        assertEquals(0xFFD71921.toInt(), QuickdotDesignTokens.PRIMARY)
        assertEquals(QuickdotDesignTokens.PRIMARY, AccentPresets.SIGNAL)
    }

    @Test
    fun lightPrimaryTextMeetsWcagAaOnBackground() {
        val ratio = QuickdotDesignTokens.primaryTextContrastOnLightBackground()
        assertTrue("light on-surface / background ratio $ratio", ratio >= QuickdotDesignTokens.WCAG_TEXT_MIN_RATIO)
    }

    @Test
    fun darkPrimaryTextMeetsWcagAaOnBackground() {
        val ratio = QuickdotDesignTokens.primaryTextContrastOnDarkBackground()
        assertTrue("dark on-surface / background ratio $ratio", ratio >= QuickdotDesignTokens.WCAG_TEXT_MIN_RATIO)
    }

    @Test
    fun darkSecondaryTextMeetsWcagAaOnCardSurface() {
        val ratio = accentContrastRatio(
            QuickdotDesignTokens.Dark.ON_SURFACE_VARIANT and 0xFFFFFF,
            QuickdotDesignTokens.Dark.SURFACE_CONTAINER_LOW and 0xFFFFFF,
        )
        assertTrue("dark variant on card ratio $ratio", ratio >= QuickdotDesignTokens.WCAG_TEXT_MIN_RATIO)
    }

    @Test
    fun lightSecondaryTextMeetsWcagAaOnContainer() {
        val ratio = accentContrastRatio(
            QuickdotDesignTokens.Light.ON_SURFACE_VARIANT and 0xFFFFFF,
            QuickdotDesignTokens.Light.SURFACE_CONTAINER and 0xFFFFFF,
        )
        assertTrue("light variant on container ratio $ratio", ratio >= QuickdotDesignTokens.WCAG_TEXT_MIN_RATIO)
    }

    @Test
    fun accentWhiteIconContrastOnPrimary() {
        val ratio = accentContrastRatio(0xFFFFFF, QuickdotDesignTokens.PRIMARY and 0xFFFFFF)
        assertTrue("white on primary ratio $ratio", ratio >= QuickdotDesignTokens.WCAG_TEXT_MIN_RATIO)
        assertEquals(0xFFFFFFFF.toInt(), textColorOnAccent(QuickdotDesignTokens.PRIMARY))
    }
}