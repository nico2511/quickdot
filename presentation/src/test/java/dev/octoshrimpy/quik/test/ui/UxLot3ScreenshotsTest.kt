/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.graphics.Bitmap
import android.view.View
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
class UxLot3ScreenshotsTest {

    private lateinit var outputDir: File
    private lateinit var artifactsDir: File

    @Before
    fun setUp() {
        ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val phase = System.getProperty("uxlot3.phase") ?: "after"
        outputDir = File(UiScreenshotHarness.outputRoot(), "ux-lot-3").apply { mkdirs() }
        artifactsDir = File(UiScreenshotHarness.artifactsDir(), "ux-lot-3/$phase").apply { mkdirs() }
    }

    @Test
    fun captureUxLot3ScreensLightAndBlackOled() {
        val variants = listOf(
            UiScreenshotHarness.ThemeVariant.LIGHT,
            UiScreenshotHarness.ThemeVariant.BLACK_OLED,
        )
        val scenes = listOf(
            "main-search" to { a: AppCompatActivity, _: UiScreenshotHarness.ThemeVariant ->
                QuickdotUiScreenshotMoreScenes.buildMainInboxSearch(a)
            },
            "content-filters-empty" to { a: AppCompatActivity, _: UiScreenshotHarness.ThemeVariant ->
                QuickdotUiScreenshotMoreScenes.buildContentFiltersEmpty(a)
            },
            "blocked-numbers-empty" to { a: AppCompatActivity, _: UiScreenshotHarness.ThemeVariant ->
                QuickdotUiScreenshotMoreScenes.buildBlockedNumbersEmpty(a)
            },
            "content-filter-row" to { a: AppCompatActivity, _: UiScreenshotHarness.ThemeVariant ->
                QuickdotUiScreenshotMoreScenes.buildContentFilterRow(a)
            },
            "notifications-prefs" to { a: AppCompatActivity, _: UiScreenshotHarness.ThemeVariant ->
                QuickdotUiScreenshotMoreScenes.buildNotificationsPrefsUxLot3(a)
            },
            "theme-hex" to { a: AppCompatActivity, v: UiScreenshotHarness.ThemeVariant ->
                QuickdotUiScreenshotMoreScenes.buildThemeHexUxLot3(a, v)
            },
            "filter-dialog" to { a: AppCompatActivity, _: UiScreenshotHarness.ThemeVariant ->
                QuickdotUiScreenshotMoreScenes.buildContentFilterDialog(a)
            },
        )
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
        assertTrue(outputDir.listFiles()?.any { it.extension == "png" } == true)
    }

    private fun render(activity: AppCompatActivity, view: View): Bitmap {
        UiScreenshotHarness.measureExactWidth(view, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return UiScreenshotHarness.renderToBitmap(view)
    }
}