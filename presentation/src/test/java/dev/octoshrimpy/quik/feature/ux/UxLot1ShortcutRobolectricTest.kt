package dev.octoshrimpy.quik.feature.ux

import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class UxLot1ShortcutRobolectricTest {

  @Test
  fun composeShortcutTargetsInstalledPackage() {
    val context = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
    assertEquals(context.packageName, context.getString(dev.octoshrimpy.quik.R.string.application_id))
    val cwd = File(checkNotNull(System.getProperty("user.dir")))
    val shortcutsFile = when {
      cwd.name == "presentation" -> File(cwd, "src/main/res/xml/shortcuts.xml")
      else -> File(cwd, "presentation/src/main/res/xml/shortcuts.xml")
    }
    val shortcuts = shortcutsFile.readText()
    assertTrue(
      shortcuts.contains("targetPackage=\"@string/application_id\""),
    )
  }
}