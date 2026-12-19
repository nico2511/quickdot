package dev.octoshrimpy.quik.feature.camerapill

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import android.preference.PreferenceManager
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = RobolectricQKApplication::class)
class CameraPillStatusClockTest {

  companion object {
    private const val W = 1080
    private const val H = 2392
    private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
    private val coarseRect = android.graphics.Rect(454, 0, 540, 126)
  }

  @Before
  fun setUp() {
    val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
    AppComponentManager.init(app)
    CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
  }

  @Test
  fun rest_showsClock_compactAndExpandedHide_restores() {
    val overlay = setupOverlay()
    overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
    assertEquals(1f, overlay.statusClockAlphaForTest(), 0.001f)

    overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENT), animate = false)
    assertEquals(0f, overlay.statusClockAlphaForTest(), 0.001f)

    overlay.renderModelForTest(
      CameraPillController.UiModel(phase = CameraPillController.Phase.EXPANDED_CARD),
      animate = false,
    )
    assertEquals(0f, overlay.statusClockAlphaForTest(), 0.001f)

    overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST), animate = false)
    assertEquals(1f, overlay.statusClockAlphaForTest(), 0.001f)
  }

  @Test
  fun rest_clockUsesBundledDotoDisplay() {
    val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
    val prefs = Preferences(
      app,
      RxSharedPreferences.create(PreferenceManager.getDefaultSharedPreferences(app)),
      PreferenceManager.getDefaultSharedPreferences(app),
    )
    val colors = Colors(app, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
    val fonts = FontProvider(app)
    val overlay = setupOverlay()
    overlay.bindIslandThemeForTest(colors, fonts)
    assertEquals(fonts.display, overlay.statusClockForTest().typeface)
  }

  @Test
  fun clock_alignsVerticallyWithPlacement_andSitsLeftOfPillCenter() {
    val overlay = setupOverlay()
    overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST), animate = false)
    val placement = overlay.currentPlacement() ?: error("placement")
    val clock = overlay.statusClockForTest()
    val clockCy = clock.top + clock.height / 2f
    assertEquals(placement.centerYInOverlay, clockCy, 2f)

    val metrics = overlay.pillLayoutMetrics() ?: error("metrics")
    assertTrue(clock.right < metrics.centerXInOverlay)
    val marginPx = (19f * overlay.resources.displayMetrics.density).roundToInt()
    assertEquals(marginPx, clock.left)
  }

  private fun setupOverlay(): CameraPillOverlay {
    val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
    activity.resources.displayMetrics.apply {
      density = 2.34375f
      densityDpi = (density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
      scaledDensity = density
    }
    activity.setContentView(FrameLayout(activity))
    val decor = activity.window.decorView as ViewGroup
    val overlay = CameraPillOverlay(activity).apply {
      layoutParams = FrameLayout.LayoutParams(W, H)
    }
    decor.addView(overlay)
    decor.measure(
      android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
      android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY),
    )
    decor.layout(0, 0, W, H)
    CameraPillNothing3aTestSupport.attachDefaultCalibration(overlay, activity.applicationContext)
    overlay.applyPlacementForTest(
      cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
      cutoutPathBounds = pathBounds,
      statusBarInsetTop = 126,
    )
    overlay.setAnimatorScaleOverrideForTest(0f)
    overlay.resetPhaseAnimationStateForTest()
    return overlay
  }
}