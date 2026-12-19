package dev.octoshrimpy.quik.camerapill

import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.feature.camerapill.CameraPillIslandGeometry
import dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay
import dev.octoshrimpy.quik.feature.camerapill.CameraPillNothing3aTestSupport
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class CameraPillOverlayPlacementTest {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private const val STATUS_BAR_TOP = 126
        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @Test
    fun restPhase_anchorsAroundCameraPunchBelowStatusBarInset() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        val rect = overlay.committedHostRectForTest()
        assertNotNull(rect)
        assertTrue("rest pill sits in status bar band", rect!!.top < STATUS_BAR_TOP)
    }

    @Test
    fun expandedCard_coversCameraPunch_anchorsOnCompactTop() {
        val overlay = setupOverlay()
        val placement = overlay.currentPlacement()!!
        val hole = placement.holeRectInOverlay!!
        val density = overlay.resources.displayMetrics.density
        val ringPx = placement.ringDiameterPx
        val expectedTop = CameraPillIslandGeometry.compactAlignedIslandTopPx(placement, ringPx, density)

        overlay.renderModelForTest(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.EXPANDED_CARD,
                preview = "Message preview text for expanded card",
                replyLabel = "Reply",
                threadId = 1L,
            ),
        )
        val rect = overlay.committedHostRectForTest()
        assertNotNull(rect)
        assertEquals("expanded top uses compact-aligned anchor", expectedTop, rect!!.top)
        assertTrue("island ink engulfs punch top", rect.top <= hole.top)
        assertTrue("island extends below punch", rect.top + rect.height > hole.bottom)

        val holeWell = overlay.findViewById<View>(R.id.cameraPillHoleWell)
        assertTrue(
            "content reserve keeps body below camera hole",
            holeWell.height > 0,
        )
    }

    @Test
    fun phaseTransitions_idleToActiveToIdle_doNotRequireStatusBarHost() {
        val overlay = setupOverlay()
        val phases = listOf(
            CameraPillController.Phase.INCOMING_HOLD,
            CameraPillController.Phase.INCOMING_EXPAND,
            CameraPillController.Phase.EXPANDED_CARD,
            CameraPillController.Phase.REST,
        )
        phases.forEach { phase ->
            overlay.renderModelForTest(
                CameraPillController.UiModel(
                    phase = phase,
                    firstName = "Alex",
                    preview = "Hello",
                    threadId = 42L,
                ),
                animate = false,
            )
        }
        assertEquals(CameraPillController.Phase.REST, overlay.currentPhaseForTest())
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
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, W, H)
        CameraPillNothing3aTestSupport.attachDefaultCalibration(overlay, activity.applicationContext)
        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = pathBounds,
            statusBarInsetTop = STATUS_BAR_TOP,
        )
        overlay.setAnimatorScaleOverrideForTest(0f)
        overlay.resetPhaseAnimationStateForTest()
        return overlay
    }
}