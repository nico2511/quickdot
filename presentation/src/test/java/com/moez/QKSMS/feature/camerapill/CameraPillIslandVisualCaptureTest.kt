package dev.octoshrimpy.quik.feature.camerapill

import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.accentContrastRatio
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class CameraPillIslandVisualCaptureTest {

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
    }

    @Test
    fun exportsNonEmptyDayAndNightRenders() {
        val dir = File(System.getProperty("java.io.tmpdir"), "camera-pill-island-captures")
        CameraPillIslandVisualCapture.captureDayAndNight(dir)
        listOf(
            "day-after-otp.png",
            "night-after-otp.png",
            "night-before-broken-paper.png",
        ).forEach { name ->
            val file = File(dir, name)
            assertTrue("$name missing", file.exists())
            assertTrue("$name empty", file.length() > 100)
        }
    }

    @Test
    fun legacyBrokenPaper_onInkFailsContrast() {
        val ratio = accentContrastRatio(0x111111, CameraPillIslandGeometry.INK_COLOR and 0xFFFFFF)
        assertTrue("broken paper contrast $ratio", ratio < CameraPillIslandTheme.MIN_BODY_CONTRAST_ON_INK)
    }
}