package dev.octoshrimpy.quik.feature.themepicker

import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.isHexAccentLocked
import dev.octoshrimpy.quik.util.isPresetAccentLocked
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePickerProLockTest {

    @Test
    fun playNonProLocksNonDefaultPresetsAndHex() {
        assertFalse(
            isPresetAccentLocked(Preferences.DEFAULT_THEME_COLOR, enforcementEnabled = true, proUnlocked = false),
        )
        assertTrue(
            isPresetAccentLocked(AccentPresets.COBALT, enforcementEnabled = true, proUnlocked = false),
        )
        assertTrue(isHexAccentLocked(enforcementEnabled = true, proUnlocked = false))
    }

    @Test
    fun fossAndProUnlockAllAccents() {
        assertFalse(
            isPresetAccentLocked(AccentPresets.COBALT, enforcementEnabled = false, proUnlocked = false),
        )
        assertFalse(isHexAccentLocked(enforcementEnabled = false, proUnlocked = false))
        assertFalse(
            isPresetAccentLocked(AccentPresets.COBALT, enforcementEnabled = true, proUnlocked = true),
        )
        assertFalse(isHexAccentLocked(enforcementEnabled = true, proUnlocked = true))
    }
}