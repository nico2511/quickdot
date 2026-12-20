package dev.octoshrimpy.quik.common.util

import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.NIGHT_PAGE_RGB
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.WCAG_ACCENT_TEXT_MIN_RATIO
import dev.octoshrimpy.quik.util.accentContrastRatio
import dev.octoshrimpy.quik.util.accentTextOnSurface

/**
 * Graphite is a dark ink (#3A3A3A). On a white page that is about 11:1.
 * On the night compose bar (#212121) low-contrast inks vanish on the
 * send square and swatch. Night paints a lighter grey that stays at least
 * 3:1 against #111111 and #212121, and keeps the white
 * icon above 4:1. The saved preference stays #3A3A3A.
 *
 * Other presets that miss 3:1 on night surfaces are lifted at paint time only.
 *
 * [displayText] is a separate night lift for accent-coloured *text* and small
 * status glyphs on #111111 (failure labels, retry, links in bubbles). Stored
 * accent values are unchanged.
 */
object AccentPaint {

    const val GRAPHITE = 0xFF3A3A3A.toInt()
    const val GRAPHITE_ON_NIGHT = 0xFF7A7A7A.toInt()

    /** Nothing Red accent ink on the night page (≥ 4.5:1 on #111111). */
    const val SIGNAL_TEXT_ON_NIGHT = 0xFFFF6B70.toInt()

    private val NIGHT_LIFT: Map<Int, Int> = mapOf(
        (AccentPresets.GRAPHITE and 0xFFFFFF) to GRAPHITE_ON_NIGHT,
        (AccentPresets.COBALT and 0xFFFFFF) to 0xFF3A6DDB.toInt(),
        (AccentPresets.PLUM and 0xFFFFFF) to 0xFFA6598A.toInt(),
        (AccentPresets.DUSK and 0xFFFFFF) to 0xFF6C6EA6.toInt(),
        (AccentPresets.TEAL and 0xFFFFFF) to 0xFF1A9898.toInt(),
        (AccentPresets.ROSE and 0xFFFFFF) to 0xFFB9506F.toInt(),
        (AccentPresets.SIGNAL and 0xFFFFFF) to 0xFFF04249.toInt(),
    )

    private val NIGHT_TEXT: Map<Int, Int> = mapOf(
        (AccentPresets.SIGNAL and 0xFFFFFF) to (SIGNAL_TEXT_ON_NIGHT and 0xFFFFFF),
    )

    fun display(snapped: Int, night: Boolean): Int {
        if (!night) return snapped
        return NIGHT_LIFT[snapped and 0xFFFFFF] ?: snapped
    }

    /**
     * Accent colour for readable text and link ink at night. Day mode returns [snapped] as-is.
     */
    fun displayText(snapped: Int, night: Boolean): Int {
        if (!night) return snapped
        val presetRgb = snapped and 0xFFFFFF
        NIGHT_TEXT[presetRgb]?.let { return 0xFF000000.toInt() or it }
        if (accentContrastRatio(presetRgb, NIGHT_PAGE_RGB) >= WCAG_ACCENT_TEXT_MIN_RATIO) {
            return snapped
        }
        val lifted = display(snapped, night = true)
        if (accentContrastRatio(lifted and 0xFFFFFF, NIGHT_PAGE_RGB) >= WCAG_ACCENT_TEXT_MIN_RATIO) {
            return lifted
        }
        return accentTextOnSurface(lifted, NIGHT_PAGE_RGB, WCAG_ACCENT_TEXT_MIN_RATIO)
    }

    /**
     * Night graphite is a paint colour, not a seventh accent. Snapping it by
     * RGB distance lands on Plum, because #3A3A3A is farther from #7A7A7A
     * than Plum is. Map it back before that distance check.
     */
    fun canonicalize(color: Int): Int? {
        val rgb = color and 0xFFFFFF
        return NIGHT_LIFT.entries.firstOrNull { it.value and 0xFFFFFF == rgb }?.key?.let { presetRgb ->
            0xFF000000.toInt() or presetRgb
        }
    }

    fun night(mode: Int, scheduledNight: Boolean, systemNight: Boolean): Boolean {
        return when (mode) {
            Preferences.NIGHT_MODE_ON -> true
            Preferences.NIGHT_MODE_OFF -> false
            Preferences.NIGHT_MODE_AUTO -> scheduledNight
            else -> systemNight
        }
    }

    /** Selection wash behind activated message rows (accent-tinted, not fixed Signal red). */
    fun selectionWash(accent: Int, night: Boolean): Int {
        val alpha = if (night) 0x33 else 0x1A
        return (accent and 0x00FFFFFF) or (alpha shl 24)
    }
}