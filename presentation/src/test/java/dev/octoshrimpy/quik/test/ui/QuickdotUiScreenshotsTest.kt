/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.graphics.Bitmap
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.feature.camerapill.CameraPillNothing3aTestSupport
import dev.octoshrimpy.quik.feature.compose.GalleryStripRobolectric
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
class QuickdotUiScreenshotsTest {

    private lateinit var outputDir: File
    private val perTheme = mutableMapOf<String, MutableMap<UiScreenshotHarness.ThemeVariant, Bitmap>>()

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        GalleryStripRobolectric.ensureAppComponent()
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
            androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        )
        outputDir = UiScreenshotHarness.outputRoot()
        perTheme.clear()
    }

    @Test
    fun themeVariantsResolveCorrectDayNightResources() {
        UiScreenshotHarness.ThemeVariant.values().forEach { variant ->
            val activity = UiScreenshotHarness.newThemedActivity(variant)
            UiScreenshotHarness.assertThemePalette(activity, variant)
            UiScreenshotHarness.assertAppCompatIconPrimaryTint(activity, variant)
        }
    }

    @Test
    fun captureAllKeyScreensAcrossThemes() {
        captureGroup("conversations") { activity, variant ->
            val (view, meta) = QuickdotUiScreenshotScenes.buildConversationList(activity)
            val bitmap = render(activity, view)
            UiScreenshotHarness.assertRowSelectionContrast(bitmap, meta.selectedRowTop, meta.selectedRowBottom)
            bitmap
        }
        captureGroup("thread") { activity, variant ->
            render(activity, QuickdotUiScreenshotScenes.buildThread(activity))
        }
        captureGroup("camera-island") { activity, variant ->
            val bitmap = render(activity, QuickdotUiScreenshotScenes.buildCameraIsland(activity, variant))
            val file = File(outputDir, "camera-island-${variant.fileToken}.png")
            UiScreenshotHarness.savePng(bitmap, file)
            QuickdotUiScreenshotScenes.assertIslandOptionalQuality(file)
            bitmap
        }
        captureGroup("details") { activity, variant ->
            render(activity, QuickdotUiScreenshotScenes.buildConversationDetails(activity))
        }
        captureGroup("settings") { activity, variant ->
            render(activity, QuickdotUiScreenshotScenes.buildSettings(activity))
        }
        captureGroup("theme-picker") { activity, variant ->
            render(activity, QuickdotUiScreenshotScenes.buildThemePicker(activity, variant))
        }
        captureGroup("main-drawer") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildMainDrawer(activity))
        }
        captureGroup("compose") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildCompose(activity))
        }
        captureGroup("pro-recap") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildProRecap(activity))
        }
        captureGroup("about") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildAbout(activity))
        }
        captureGroup("scheduled") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildScheduled(activity))
        }
        captureGroup("blocking") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildBlocking(activity))
        }
        captureGroup("backup") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildBackup(activity))
        }
        captureGroup("swipe-actions") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildSwipeActions(activity))
        }
        captureGroup("notifications") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildNotifications(activity))
        }
        captureGroup("qkreply") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildQkReply(activity))
        }
        captureGroup("dialog") { activity, _ ->
            render(activity, QuickdotUiScreenshotMoreScenes.buildDialog(activity))
        }
        writeComparisonSheets()
        copySheetsToArtifacts()
        assertTrue(outputDir.listFiles()?.any { it.extension == "png" } == true)
    }

    private fun captureGroup(
        token: String,
        renderScene: (AppCompatActivity, UiScreenshotHarness.ThemeVariant) -> Bitmap,
    ) {
        val map = mutableMapOf<UiScreenshotHarness.ThemeVariant, Bitmap>()
        UiScreenshotHarness.ThemeVariant.values().forEach { variant ->
            val activity = UiScreenshotHarness.newThemedActivity(variant)
            val bitmap = renderScene(activity, variant)
            UiScreenshotHarness.assertBitmapHasVisualContent(bitmap)
            val out = File(outputDir, "$token-${variant.fileToken}.png")
            UiScreenshotHarness.savePng(bitmap, out)
            map[variant] = bitmap
        }
        perTheme[token] = map
    }

    private fun render(activity: AppCompatActivity, view: android.view.View): Bitmap {
        if (view.measuredHeight < 400) {
            UiScreenshotHarness.measureExactWidth(view, UiScreenshotHarness.SCREEN_WIDTH_PX)
        }
        return UiScreenshotHarness.renderToBitmap(view)
    }

    private fun writeComparisonSheets() {
        perTheme.forEach { (token, map) ->
            val light = map.getValue(UiScreenshotHarness.ThemeVariant.LIGHT)
            val dark = map.getValue(UiScreenshotHarness.ThemeVariant.DARK)
            val black = map.getValue(UiScreenshotHarness.ThemeVariant.BLACK_OLED)
            val sheet = UiScreenshotHarness.composeComparisonSheet(
                light,
                dark,
                black,
                Triple(
                    UiScreenshotHarness.ThemeVariant.LIGHT.sheetLabel,
                    UiScreenshotHarness.ThemeVariant.DARK.sheetLabel,
                    UiScreenshotHarness.ThemeVariant.BLACK_OLED.sheetLabel,
                ),
            )
            UiScreenshotHarness.assertBitmapHasVisualContent(sheet)
            UiScreenshotHarness.savePng(sheet, File(outputDir, "sheet-$token.png"))
        }
    }

    private fun copySheetsToArtifacts() {
        val artifacts = UiScreenshotHarness.artifactsDir()
        val sheets = outputDir.listFiles { file -> file.isFile && file.name.startsWith("sheet-") && file.extension == "png" }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
        assertTrue("expected 17 comparison sheets, got ${sheets.size}: $sheets", sheets.size >= 17)
        sheets.forEach { name ->
            val src = File(outputDir, name)
            val dest = File(artifacts, name)
            Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
            assertTrue("$name should not be empty", dest.length() > 4_096)
        }
    }
}