package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import android.view.View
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
@Config(sdk = [33], application = RobolectricQKApplication::class)
class CameraPillIslandSurfaceTest {

    private lateinit var colors: Colors
    private lateinit var fonts: FontProvider
    private lateinit var prefs: Preferences

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        val shared = PreferenceManager.getDefaultSharedPreferences(app)
        prefs = Preferences(app, RxSharedPreferences.create(shared), shared)
        colors = Colors(app, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        fonts = FontProvider(app)
        prefs.theme().set(AccentPresets.COBALT)
    }

    @Test
    fun lightQualifier_islandInkIsPureBlackWithoutStroke() {
        prefs.nightMode.set(Preferences.NIGHT_MODE_OFF)
        val drawable = CameraPillIslandGeometry.buildInkDrawable(
            night = false,
            cornerRadiusPx = 48f,
            maxSidePx = 200,
            density = 3f,
        )
        assertEquals(CameraPillIslandGeometry.INK_COLOR_LIGHT, drawable.color!!.defaultColor)
        assertEquals(0, CameraPillIslandGeometry.inkStrokeWidthPx(3f, false))
    }

    @Test
    @Config(qualifiers = "night")
    fun nightQualifier_islandInkIsAnthraciteWithOneDpStroke() {
        prefs.nightMode.set(Preferences.NIGHT_MODE_ON)
        val drawable = CameraPillIslandGeometry.buildInkDrawable(
            night = true,
            cornerRadiusPx = 48f,
            maxSidePx = 200,
            density = 3f,
        )
        assertEquals(CameraPillIslandGeometry.INK_COLOR_NIGHT, drawable.color!!.defaultColor)
        assertEquals(3, CameraPillIslandGeometry.inkStrokeWidthPx(3f, true))
    }

    @Test
    @Config(qualifiers = "night")
    fun blackTheme_overlayRendersAnthraciteIsland() {
        prefs.nightMode.set(Preferences.NIGHT_MODE_ON)
        prefs.black.set(true)
        val overlay = setupOverlay()
        overlay.renderModelForTest(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_HOLD,
                firstName = "Test",
                initials = "T",
                threadId = 1L,
            ),
        )
        val ink = overlay.islandInkView().background as GradientDrawable
        assertEquals(CameraPillIslandGeometry.INK_COLOR_NIGHT, ink.color!!.defaultColor)
        assertTrue(
            CameraPillIslandGeometry.inkStrokeWidthPx(overlay.resources.displayMetrics.density, true) >= 1,
        )
    }

    @Test
    @Config(qualifiers = "night")
    fun replyLabelMeetsContrastOnNightIslandSurface() {
        prefs.nightMode.set(Preferences.NIGHT_MODE_ON)
        val overlay = setupOverlay()
        overlay.renderModelForTest(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.EXPANDED_CARD,
                threadId = 3L,
            ),
        )
        val reply = overlay.findViewById<TextView>(R.id.cameraPillReply)
        val surface = CameraPillIslandTheme.islandSurfaceArgb(colors) and 0xFFFFFF
        val ratio = accentContrastRatio(reply.currentTextColor and 0xFFFFFF, surface)
        assertTrue("reply on island $ratio", ratio >= CameraPillIslandTheme.MIN_BODY_CONTRAST_ON_INK)
    }

    private fun setupOverlay(): CameraPillOverlay {
        val w = 1080
        val h = 2392
        val coarseRect = android.graphics.Rect(454, 0, 540, 126)
        val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).apply {
            get().setTheme(R.style.AppTheme_Black)
        }.setup().get()
        activity.resources.displayMetrics.apply {
            density = 2.34375f
            densityDpi = (density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
            scaledDensity = density
        }
        activity.setContentView(FrameLayout(activity))
        val decor = activity.window.decorView as ViewGroup
        val overlay = CameraPillOverlay(activity).apply {
            bindIslandThemeForTest(colors, fonts)
            layoutParams = FrameLayout.LayoutParams(w, h)
        }
        decor.addView(overlay)
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, w, h)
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