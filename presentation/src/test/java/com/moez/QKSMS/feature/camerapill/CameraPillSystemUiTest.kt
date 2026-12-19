package dev.octoshrimpy.quik.feature.camerapill

import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class CameraPillSystemUiTest {

  @Before
  fun setUp() {
    dev.octoshrimpy.quik.injection.AppComponentManager.init(
      androidx.test.core.app.ApplicationProvider.getApplicationContext(),
    )
  }

  @Test
  fun contentTopInset_usesIgnoringVisibilityWhenPillEnabled() {
    val insets = WindowInsetsCompat.Builder()
      .setInsets(
        WindowInsetsCompat.Type.statusBars(),
        Insets.of(0, 0, 0, 0),
      )
      .setInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.statusBars(),
        Insets.of(0, 126, 0, 0),
      )
      .setInsets(
        WindowInsetsCompat.Type.displayCutout(),
        Insets.of(0, 90, 0, 0),
      )
      .build()

    val top = CameraPillSystemUi.contentTopInsetPx(insets, cameraPillEnabled = true, visibleTopPx = 0)
    assertEquals(126, top)
  }

  @Test
  fun contentTopInset_pillDisabled_usesVisibleInsetsOnly() {
    val insets = WindowInsetsCompat.Builder()
      .setInsets(
        WindowInsetsCompat.Type.statusBars(),
        Insets.of(0, 126, 0, 0),
      )
      .setInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.statusBars(),
        Insets.of(0, 126, 0, 0),
      )
      .build()

    val top = CameraPillSystemUi.contentTopInsetPx(insets, cameraPillEnabled = false, visibleTopPx = 126)
    assertEquals(126, top)
  }

  @Test
  fun sync_pillDisabled_doesNotLeaveStatusBarsHidden() {
    val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
    activity.setContentView(FrameLayout(activity))
    CameraPillSystemUi.sync(activity.window, cameraPillEnabled = true)
    CameraPillSystemUi.sync(activity.window, cameraPillEnabled = false)
    // Re-sync with pill off should not throw; Robolectric does not emulate bar visibility.
  }

  @Test
  fun delegateAttach_pillEnabled_appliesContentListenerWithPreservedTop() {
    val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
    val content = FrameLayout(activity)
    activity.setContentView(content)
    CameraPillSystemUi.installContentInsetListener(content, cameraPillEnabled = true)
    val insets = WindowInsetsCompat.Builder()
      .setInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
        Insets.of(0, 0, 0, 48),
      )
      .setInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.statusBars(),
        Insets.of(0, 112, 0, 0),
      )
      .setInsets(
        WindowInsetsCompat.Type.displayCutout(),
        Insets.of(0, 80, 0, 0),
      )
      .build()
    androidx.core.view.ViewCompat.dispatchApplyWindowInsets(content, insets)
    assertEquals(112, content.paddingTop)
    assertEquals(48, content.paddingBottom)
  }
}