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
class UxLot1ScreenshotsTest {

  private lateinit var outputDir: File
  private lateinit var artifactsDir: File

  @Before
  fun setUp() {
    ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
    outputDir = File(UiScreenshotHarness.outputRoot(), "ux-lot-1").apply { mkdirs() }
    artifactsDir = File(UiScreenshotHarness.artifactsDir(), "ux-lot-1").apply { mkdirs() }
  }

  @Test
  fun captureUxLot1ScreensLightAndBlackOled() {
    val variants = listOf(
      UiScreenshotHarness.ThemeVariant.LIGHT,
      UiScreenshotHarness.ThemeVariant.BLACK_OLED,
    )
    val scenes = listOf(
      "conversations" to { a: AppCompatActivity, _: UiScreenshotHarness.ThemeVariant ->
        QuickdotUiScreenshotScenes.buildConversationList(a).first
      },
      "thread-outgoing-status" to { a: AppCompatActivity, v: UiScreenshotHarness.ThemeVariant ->
        QuickdotUiScreenshotScenes.buildThreadOutgoingStatus(a)
      },
      "theme-accent" to { a: AppCompatActivity, v: UiScreenshotHarness.ThemeVariant ->
        QuickdotUiScreenshotScenes.buildThemePicker(a, v)
      },
      "settings-sections" to { a: AppCompatActivity, v: UiScreenshotHarness.ThemeVariant ->
        QuickdotUiScreenshotScenes.buildSettings(a)
      },
      "drawer" to { a: AppCompatActivity, v: UiScreenshotHarness.ThemeVariant ->
        QuickdotUiScreenshotScenes.buildDrawer(a)
      },
    )
    variants.forEach { variant ->
      scenes.forEach { (name, build) ->
        val activity = UiScreenshotHarness.newThemedActivity(variant)
        val view = build(activity, variant)
        val bitmap = render(activity, view)
        val file = File(outputDir, "$name-${variant.fileToken}.png")
        UiScreenshotHarness.savePng(bitmap, file)
        Files.copy(file.toPath(), File(artifactsDir, file.name).toPath(), StandardCopyOption.REPLACE_EXISTING)
        bitmap.recycle()
      }
    }
  }

  private fun render(activity: AppCompatActivity, view: View): Bitmap {
    UiScreenshotHarness.measureExactWidth(view, UiScreenshotHarness.SCREEN_WIDTH_PX)
    return UiScreenshotHarness.renderToBitmap(view)
  }
}