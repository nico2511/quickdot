package dev.octoshrimpy.quik.feature.camerapill

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import dev.octoshrimpy.quik.util.accentContrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.preference.PreferenceManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "night", application = RobolectricQKApplication::class)
class CameraPillIslandNightContrastTest {

    companion object {
        private const val W = 1080
        private const val H = 2392
    }

    private lateinit var colors: Colors
    private lateinit var fonts: FontProvider

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        val shared = PreferenceManager.getDefaultSharedPreferences(app)
        val prefs = Preferences(app, RxSharedPreferences.create(shared), shared)
        colors = Colors(app, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        fonts = FontProvider(app)
        prefs.theme().set(AccentPresets.COBALT)
    }

    @Test
    fun nightQualifier_paperColorMeetsContrastOnIslandInk() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val paper = app.getColor(R.color.qd_camera_pill_paper)
        val ink = CameraPillIslandGeometry.INK_COLOR_NIGHT
        val ratio = accentContrastRatio(paper and 0xFFFFFF, ink and 0xFFFFFF)
        assertTrue("paper on ink ratio $ratio", ratio >= CameraPillIslandTheme.MIN_BODY_CONTRAST_ON_INK)
    }

    @Test
    fun incomingHold_primaryTextMeetsContrastOnIslandInk() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_HOLD,
                firstName = "Camille",
                initials = "CR",
                threadId = 42L,
            ),
        )
        val name = overlay.findViewById<TextView>(R.id.cameraPillFirstName)
        val ink = CameraPillIslandTheme.islandSurfaceArgb(colors) and 0xFFFFFF
        val ratio = accentContrastRatio(name.currentTextColor and 0xFFFFFF, ink)
        assertTrue("label contrast $ratio", ratio >= CameraPillIslandTheme.MIN_BODY_CONTRAST_ON_INK)
        assertEquals(CameraPillIslandTheme.paperOnInk(), name.currentTextColor)
    }

    @Test
    fun otpPhase_codeUsesThreadAccentOnInk() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.OTP,
                otpCode = "482915",
                threadId = 7L,
            ),
        )
        val code = overlay.findViewById<TextView>(R.id.cameraPillOtpCode)
        val expected = CameraPillIslandTheme.accentTextOnInk(colors, 7L)
        assertEquals(expected, code.currentTextColor)
        val surface = CameraPillIslandTheme.islandSurfaceArgb(colors) and 0xFFFFFF
        val ratio = accentContrastRatio(code.currentTextColor and 0xFFFFFF, surface)
        assertTrue("OTP contrast $ratio", ratio >= CameraPillIslandTheme.MIN_BODY_CONTRAST_ON_INK)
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
            bindIslandThemeForTest(colors, fonts)
            layoutParams = FrameLayout.LayoutParams(W, H)
        }
        decor.addView(overlay)
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, W, H)
        CameraPillNothing3aTestSupport.attachDefaultCalibration(overlay, activity.applicationContext)
        val coarseRect = android.graphics.Rect(454, 0, 540, 126)
        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f),
            statusBarInsetTop = 126,
        )
        overlay.setAnimatorScaleOverrideForTest(1f)
        overlay.resetPhaseAnimationStateForTest()
        return overlay
    }
}