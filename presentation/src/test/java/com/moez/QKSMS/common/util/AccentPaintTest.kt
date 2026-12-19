package dev.octoshrimpy.quik.common.util

import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.QuickdotDesignTokens
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.NIGHT_PAGE_RGB
import dev.octoshrimpy.quik.util.WCAG_ACCENT_SURFACE_MIN_RATIO
import dev.octoshrimpy.quik.util.WCAG_ACCENT_TEXT_MIN_RATIO
import dev.octoshrimpy.quik.util.accentContrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentPaintTest {

    private val cobalt = AccentPresets.COBALT
    private val signal = AccentPresets.SIGNAL
    private val nightSurface = QuickdotDesignTokens.Dark.SURFACE_CONTAINER

    @Test
    fun graphiteStaysDarkInLight() {
        assertEquals(AccentPaint.GRAPHITE, AccentPaint.display(AccentPaint.GRAPHITE, night = false))
    }

    @Test
    fun graphiteLiftsOnNight() {
        assertEquals(
            AccentPaint.GRAPHITE_ON_NIGHT,
            AccentPaint.display(AccentPaint.GRAPHITE, night = true)
        )
    }

    @Test
    fun nightGraphiteCanonicalizesBackToGraphite() {
        assertEquals(AccentPaint.GRAPHITE, AccentPaint.canonicalize(AccentPaint.GRAPHITE_ON_NIGHT))
        assertEquals(null, AccentPaint.canonicalize(cobalt))
    }

    @Test
    fun presetsUnchangedInDay() {
        for (preset in AccentPresets.colors) {
            assertEquals(preset, AccentPaint.display(preset, night = false))
        }
    }

    @Test
    fun liftedPresetsMeetContrastOnNightComposeBar() {
        val liftTargets = listOf(
            AccentPresets.COBALT,
            AccentPresets.PLUM,
            AccentPresets.DUSK,
            AccentPresets.ROSE,
            AccentPresets.SIGNAL,
            AccentPaint.GRAPHITE,
        )
        for (preset in liftTargets) {
            val painted = AccentPaint.display(preset, night = true)
            val ratio = accentContrastRatio(painted and 0xFFFFFF, nightSurface and 0xFFFFFF)
            assertTrue(
                "preset ${preset.toString(16)} painted ${painted.toString(16)} ratio $ratio",
                ratio >= WCAG_ACCENT_SURFACE_MIN_RATIO
            )
        }
    }

    @Test
    fun signalStaysUnchangedInDay() {
        assertEquals(signal, AccentPaint.display(signal, night = false))
    }

    @Test
    fun signalTextOnNightMeetsAaOnPage() {
        val text = AccentPaint.displayText(signal, night = true)
        assertEquals(AccentPaint.SIGNAL_TEXT_ON_NIGHT, text)
        val ratio = accentContrastRatio(text and 0xFFFFFF, NIGHT_PAGE_RGB)
        assertTrue("Signal text contrast $ratio", ratio >= WCAG_ACCENT_TEXT_MIN_RATIO)
    }

    @Test
    fun presetAccentTextMeetsContrastOnNightPage() {
        for (preset in AccentPresets.colors) {
            val text = AccentPaint.displayText(preset, night = true)
            val ratio = accentContrastRatio(text and 0xFFFFFF, NIGHT_PAGE_RGB)
            assertTrue(
                "preset ${preset.toString(16)} text ${text.toString(16)} ratio $ratio",
                ratio >= WCAG_ACCENT_TEXT_MIN_RATIO,
            )
        }
    }

    @Test
    fun accentTextUnchangedInDay() {
        for (preset in AccentPresets.colors) {
            assertEquals(preset, AccentPaint.displayText(preset, night = false))
        }
    }

    @Test
    fun nightFollowsTheMode() {
        assertEquals(true, AccentPaint.night(Preferences.NIGHT_MODE_ON, scheduledNight = false, systemNight = false))
        assertEquals(false, AccentPaint.night(Preferences.NIGHT_MODE_OFF, scheduledNight = true, systemNight = true))
        assertEquals(true, AccentPaint.night(Preferences.NIGHT_MODE_AUTO, scheduledNight = true, systemNight = false))
        assertEquals(false, AccentPaint.night(Preferences.NIGHT_MODE_AUTO, scheduledNight = false, systemNight = true))
        assertEquals(true, AccentPaint.night(Preferences.NIGHT_MODE_SYSTEM, scheduledNight = false, systemNight = true))
        assertEquals(false, AccentPaint.night(Preferences.NIGHT_MODE_SYSTEM, scheduledNight = true, systemNight = false))
    }
}