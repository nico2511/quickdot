package dev.octoshrimpy.quik.test.ui

import android.graphics.Bitmap
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi",
    packageName = "app.quickdot.sms",
    application = RobolectricQKApplication::class,
)
class UxLot4ScreenshotsTest {

    private lateinit var outputDir: File
    private lateinit var artifactsDir: File

    @Before
    fun setUp() {
        ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val phase = System.getProperty("uxlot4.phase") ?: "after"
        outputDir = File(UiScreenshotHarness.outputRoot(), "ux-lot-4").apply { mkdirs() }
        artifactsDir = File(UiScreenshotHarness.artifactsDir(), "ux-lot-4/$phase").apply { mkdirs() }
    }

    @Test
    fun captureUxLot4ScreensLightAndBlackOled() {
        val phase = System.getProperty("uxlot4.phase") ?: "after"
        val variants = listOf(
            UiScreenshotHarness.ThemeVariant.LIGHT,
            UiScreenshotHarness.ThemeVariant.BLACK_OLED,
        )
        val scenes = UxLot4ScreenshotCatalog.scenesFor(phase)
        variants.forEach { variant ->
            scenes.forEach { (token, build) ->
                val activity = UiScreenshotHarness.newThemedActivity(variant)
                val view = build(activity, variant)
                val bitmap = render(activity, view)
                UiScreenshotHarness.assertBitmapHasVisualContent(bitmap)
                val file = File(outputDir, "$token-${variant.fileToken}.png")
                UiScreenshotHarness.savePng(bitmap, file)
                Files.copy(
                    file.toPath(),
                    File(artifactsDir, file.name).toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
                bitmap.recycle()
            }
        }
        if (phase == "after") {
            captureFirstLaunchSmallLight()
        }
    }

    private fun captureFirstLaunchSmallLight() {
        val activity = UiScreenshotHarness.newThemedActivity(UiScreenshotHarness.ThemeVariant.LIGHT)
        val view = UxLot4ScreenshotScenes.buildFirstLaunchIntro(
            activity,
            heightPx = UiScreenshotHarness.SMALL_SCREEN_HEIGHT_PX,
        )
        val bitmap = render(activity, view)
        UiScreenshotHarness.assertBitmapHasVisualContent(bitmap)
        val file = File(outputDir, "first-launch-small-clair.png")
        UiScreenshotHarness.savePng(bitmap, file)
        Files.copy(
            file.toPath(),
            File(artifactsDir, file.name).toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
        bitmap.recycle()
    }

    private fun render(activity: AppCompatActivity, view: View): Bitmap {
        if (view.measuredWidth != UiScreenshotHarness.SCREEN_WIDTH_PX || view.measuredHeight <= 1) {
            UiScreenshotHarness.measureExactWidth(view, UiScreenshotHarness.SCREEN_WIDTH_PX)
        }
        ShadowLooper.idleMainLooper()
        return UiScreenshotHarness.renderToBitmap(view)
    }
}