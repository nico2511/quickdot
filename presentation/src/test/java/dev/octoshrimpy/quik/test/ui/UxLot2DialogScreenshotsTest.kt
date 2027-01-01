/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.graphics.Bitmap
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertTrue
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
class UxLot2DialogScreenshotsTest {

    private lateinit var outputDir: File

    @Before
    fun setUp() {
        ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        outputDir = File(UiScreenshotHarness.outputRoot(), "ux-lot-2").apply { mkdirs() }
    }

    @Test
    fun captureUxLot2DialogsLightAndBlackOled() {
        val variants = listOf(
            UiScreenshotHarness.ThemeVariant.LIGHT,
            UiScreenshotHarness.ThemeVariant.BLACK_OLED,
        )
        val scenes = listOf(
            "backup-failed" to { activity: AppCompatActivity ->
                QuickdotUiScreenshotMoreScenes.buildBackupFailed(activity)
            },
            "shared-draft" to { activity: AppCompatActivity ->
                QuickdotUiScreenshotMoreScenes.buildSharedDraftDialog(activity)
            },
            "exact-alarm" to { activity: AppCompatActivity ->
                QuickdotUiScreenshotMoreScenes.buildExactAlarmDialog(activity)
            },
            "qk-dialog-horizontal" to { activity: AppCompatActivity ->
                QuickdotUiScreenshotMoreScenes.buildQkDialogHorizontalReference(activity)
            },
            "schedule-picker" to { activity: AppCompatActivity ->
                QuickdotUiScreenshotMoreScenes.buildSchedulePickerDialog(activity)
            },
        )
        variants.forEach { variant ->
            val activity = UiScreenshotHarness.newThemedActivity(variant)
            scenes.forEach { (token, build) ->
                val view = build(activity)
                if (view.measuredHeight < 400) {
                    UiScreenshotHarness.measureExactWidth(view, UiScreenshotHarness.SCREEN_WIDTH_PX)
                }
                val bitmap = UiScreenshotHarness.renderToBitmap(view)
                UiScreenshotHarness.assertBitmapHasVisualContent(bitmap)
                val file = File(outputDir, "$token-${variant.fileToken}.png")
                UiScreenshotHarness.savePng(bitmap, file)
                copyToArtifacts(file)
            }
        }
        assertTrue(outputDir.listFiles()?.any { it.extension == "png" } == true)
    }

    private fun copyToArtifacts(file: File) {
        val dest = File(UiScreenshotHarness.artifactsDir(), file.name)
        Files.copy(file.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}