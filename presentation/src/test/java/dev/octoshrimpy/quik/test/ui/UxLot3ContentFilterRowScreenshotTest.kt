package dev.octoshrimpy.quik.test.ui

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
class UxLot3ContentFilterRowScreenshotTest {

    private lateinit var outputDir: File
    private lateinit var artifactsDir: File

    @Before
    fun setUp() {
        ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        outputDir = File(UiScreenshotHarness.outputRoot(), "ux-lot-3").apply { mkdirs() }
        artifactsDir = File(UiScreenshotHarness.artifactsDir(), "ux-lot-3/after").apply { mkdirs() }
    }

    @Test
    fun captureContentFilterRowLightAndBlackOled() {
        listOf(
            UiScreenshotHarness.ThemeVariant.LIGHT,
            UiScreenshotHarness.ThemeVariant.BLACK_OLED,
        ).forEach { variant ->
            val activity = UiScreenshotHarness.newThemedActivity(variant)
            val view = QuickdotUiScreenshotMoreScenes.buildContentFilterRow(activity)
            UiScreenshotHarness.measureExactWidth(view, UiScreenshotHarness.SCREEN_WIDTH_PX)
            val bitmap = UiScreenshotHarness.renderToBitmap(view)
            UiScreenshotHarness.assertBitmapHasVisualContent(bitmap)
            val file = File(outputDir, "content-filter-row-${variant.fileToken}.png")
            UiScreenshotHarness.savePng(bitmap, file)
            Files.copy(file.toPath(), File(artifactsDir, file.name).toPath(), StandardCopyOption.REPLACE_EXISTING)
            bitmap.recycle()
        }
    }
}