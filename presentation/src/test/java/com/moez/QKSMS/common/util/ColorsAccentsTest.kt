package dev.octoshrimpy.quik.common.util

import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import android.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    packageName = "app.quickdot.sms",
    application = RobolectricQKApplication::class,
)
class ColorsAccentsTest {

    private lateinit var colors: Colors

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val shared = PreferenceManager.getDefaultSharedPreferences(app)
        val prefs = Preferences(app, RxSharedPreferences.create(shared), shared)
        colors = Colors(app, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
    }

    @Test
    fun accentsExposeThirtyTwoPresets() {
        assertEquals(32, colors.accents.size)
        assertEquals(32, AccentPresets.colors.size)
    }

    @Test
    fun presetColorsAreUnique() {
        val unique = AccentPresets.colors.map { it and 0xFFFFFF }.toSet()
        assertEquals(AccentPresets.colors.size, unique.size)
    }

    @Test
    fun accentsAlignWithAccentPresets() {
        colors.accents.forEach { accent ->
            assertTrue(AccentPresets.colors.contains(accent.color))
        }
    }

    @Test
    fun signalIsFirstAndDefault() {
        assertEquals(AccentPresets.SIGNAL, colors.accents.first().color)
        assertEquals(Preferences.DEFAULT_THEME_COLOR, AccentPresets.SIGNAL)
    }
}