package dev.octoshrimpy.quik.feature.camerapill

import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.test.RobolectricQKApplication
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
class CameraPillOverlayPhaseTest {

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
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    @Test
    fun sendingPhase_showsSendingLabel() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        val label = overlay.findViewById<TextView>(R.id.cameraPillStatusLabel)
        assertTrue(label.isVisible)
        assertEquals(overlay.context.getString(R.string.camera_pill_sending_label), label.text.toString())
    }

    @Test
    fun sentPhase_showsSentLabel() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENT))
        val label = overlay.findViewById<TextView>(R.id.cameraPillStatusLabel)
        assertTrue(label.isVisible)
        assertEquals(overlay.context.getString(R.string.camera_pill_sent_label), label.text.toString())
    }

    @Test
    fun sendFailedPhase_showsFailedCompactLabel() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SEND_FAILED))
        val label = overlay.findViewById<TextView>(R.id.cameraPillStatusLabel)
        assertTrue(label.isVisible)
        val failedText = label.text.toString()
        assertTrue(
            failedText == overlay.context.getString(R.string.camera_pill_send_failed_label) ||
                failedText == overlay.context.getString(R.string.camera_pill_send_failed_compact_label),
        )
    }

    @Test
    fun otpPhase_showsVerificationCode() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.OTP,
                otpCode = "582914",
            ),
        )
        val code = overlay.findViewById<TextView>(R.id.cameraPillOtpCode)
        assertTrue(code.isVisible)
        assertEquals("582914", code.text.toString())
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
            statusBarInsetTop = 126,
        )
        overlay.setAnimatorScaleOverrideForTest(1f)
        overlay.resetPhaseAnimationStateForTest()
        return overlay
    }
}