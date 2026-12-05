package dev.octoshrimpy.quik.common.util

import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.Preferences

/**
 * Graphite is a dark ink (#3A3A3A). On a white page that is about 11:1.
 * On the night compose bar (#2A2A2A) it is about 1.3:1, so the send
 * square and the swatch disappear. Night paints a lighter grey that
 * stays at least 3:1 against #1B1B1B and #2A2A2A, and keeps the white
 * icon above 4:1. The saved preference stays #3A3A3A.
 *
 * Other presets that miss 3:1 on night surfaces are lifted at paint time only.
 */
object AccentPaint {

    const val GRAPHITE = 0xFF3A3A3A.toInt()
    const val GRAPHITE_ON_NIGHT = 0xFF7A7A7A.toInt()

    private val NIGHT_LIFT: Map<Int, Int> = mapOf(
        (AccentPresets.GRAPHITE and 0xFFFFFF) to GRAPHITE_ON_NIGHT,
        (AccentPresets.COBALT and 0xFFFFFF) to 0xFF3A6DDB.toInt(),
        (AccentPresets.PLUM and 0xFFFFFF) to 0xFFA6598A.toInt(),
        (AccentPresets.DUSK and 0xFFFFFF) to 0xFF6C6EA6.toInt(),
        (AccentPresets.ROSE and 0xFFFFFF) to 0xFFB9506F.toInt(),
        (AccentPresets.SIGNAL and 0xFFFFFF) to 0xFFE60B05.toInt(),
    )

    fun display(snapped: Int, night: Boolean): Int {
        if (!night) return snapped
        return NIGHT_LIFT[snapped and 0xFFFFFF] ?: snapped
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