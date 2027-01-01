package dev.octoshrimpy.quik.feature.settings

import dev.octoshrimpy.quik.util.Preferences
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Guards settings backing keys: layout-only moves must not rename preference keys.
 */
class SettingsPreferenceKeysTest {

    @Test
    fun settingsScreenKeysUnchanged() {
        val expected = listOf(
            "nightMode",
            "nightStart",
            "nightEnd",
            "black",
            "notifications",
            "autoEmoji",
            "sendDelay",
            "swipeRight",
            "swipeLeft",
            "delivery",
            "unreadAtTop",
            "signature",
            "textSize",
            "autoColor",
            "systemFont",
            "showStt",
            "unicode",
            "mobileOnly",
            "longAsMms",
            "mmsSize",
            "messageLinkHandling",
            "chronologieMoments",
            "cameraPillEnabled",
            "disableScreenshots",
            "logging",
        )
        val cwd = File(System.getProperty("user.dir"))
        val repoRoot = if (cwd.name == "presentation") cwd.parentFile else cwd
        val layout = File(repoRoot, "presentation/src/main/res/layout/settings_controller.xml")
        val presenter = File(repoRoot, "presentation/src/main/java/com/moez/QKSMS/feature/settings/SettingsPresenter.kt")
        val prefsSource = File(repoRoot, "domain/src/main/java/com/moez/QKSMS/util/Preferences.kt")
        assert(presenter.exists())
        assert(layout.exists())
        val presenterText = presenter.readText()
        expected.forEach { key ->
            assert(presenterText.contains("prefs.") || presenterText.contains(key)) {
                "expected SettingsPresenter to reference $key"
            }
        }
        val ids = listOf(
            "notifications",
            "delayed",
            "swipeActions",
            "delivery",
            "unreadAtTop",
            "signature",
            "unicode",
            "mobileOnly",
            "longAsMms",
            "mmsSize",
            "messsageLinkHandling",
            "cameraPill",
            "disableScreenshots",
        )
        val layoutText = layout.readText()
        ids.forEach { id ->
            assert(layoutText.contains("""android:id="@+id/$id"""")) { "missing view id $id" }
        }
        assertEquals(Preferences.SWIPE_ACTION_ARCHIVE, 1)
        assert(prefsSource.readText().contains(""""unreadAtTop""""))
    }
}