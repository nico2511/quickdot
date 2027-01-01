package dev.octoshrimpy.quik.test.ui

import android.view.View
import androidx.appcompat.app.AppCompatActivity

/** Scene list for UX lot 4 captures; extended on the feature branch. */
object UxLot4ScreenshotCatalog {

    fun scenesFor(phase: String): List<Pair<String, (AppCompatActivity, UiScreenshotHarness.ThemeVariant) -> View>> = when (phase) {
        "before" -> beforeScenes()
        else -> afterScenes()
    }

    private fun beforeScenes(): List<Pair<String, (AppCompatActivity, UiScreenshotHarness.ThemeVariant) -> View>> = listOf(
        "first-launch" to { a, _ -> UxLot4ScreenshotScenes.buildFirstLaunchBefore(a) },
        "settings-general" to { a, _ -> QuickdotUiScreenshotScenes.buildSettings(a) },
        "pro-recap" to { a, _ -> QuickdotUiScreenshotMoreScenes.buildProRecap(a) },
        "drawer-inbox" to { a, _ -> UxLot4ScreenshotScenes.buildDrawerInboxActive(a, legacyForegroundBug = true) },
    )

    private fun afterScenes(): List<Pair<String, (AppCompatActivity, UiScreenshotHarness.ThemeVariant) -> View>> =
        listOf(
            "first-launch" to { a, _ -> UxLot4ScreenshotScenes.buildFirstLaunchIntro(a) },
            "open-settings" to { a, _ -> UxLot4ScreenshotScenes.buildPermissionOpenSettings(a) },
            "settings-general" to { a, _ -> QuickdotUiScreenshotScenes.buildSettings(a) },
            "pro-recap-play" to { a, _ -> UxLot4ScreenshotScenes.buildProRecapPlayLocked(a) },
            "conversation-swipe" to { a, v -> UxLot4ScreenshotScenes.buildConversationSwipe(a, v) },
            "drawer-inbox" to { a, _ -> UxLot4ScreenshotScenes.buildDrawerInboxActive(a, legacyForegroundBug = false) },
        )
}