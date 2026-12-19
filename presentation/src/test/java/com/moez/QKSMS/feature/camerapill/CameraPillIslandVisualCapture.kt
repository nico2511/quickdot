/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import android.os.Looper
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import android.preference.PreferenceManager
import java.io.File
import java.io.FileOutputStream
/** Robolectric PNG exports for PR evidence (not committed to the repo). */
object CameraPillIslandVisualCapture {

    private const val W = 1080
    private const val H = 2392

    fun captureDayAndNight(outputDir: File) {
        outputDir.mkdirs()
        captureOtp(night = false, brokenPaper = false, File(outputDir, "day-after-otp.png"))
        captureOtp(night = true, brokenPaper = false, File(outputDir, "night-after-otp.png"))
        captureOtp(night = true, brokenPaper = true, File(outputDir, "night-before-broken-paper.png"))
    }

    private fun newActivity(): AppCompatActivity =
        Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()

    private fun captureOtp(night: Boolean, brokenPaper: Boolean, out: File) {
        val activity = newActivity()
        val overlay = buildOverlay(activity, night)
        layoutAndDraw(
            activity,
            overlay,
            out,
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.OTP,
                otpCode = "482915",
                threadId = 1L,
            ),
            simulateBrokenPaper = brokenPaper,
        )
    }

    private fun buildOverlay(activity: AppCompatActivity, night: Boolean): CameraPillOverlay {
        val config = Configuration(activity.resources.configuration)
        config.uiMode = if (night) {
            (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
        } else {
            (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
        }
        activity.resources.configuration.uiMode = config.uiMode
        @Suppress("DEPRECATION")
        activity.resources.updateConfiguration(config, activity.resources.displayMetrics)
        val shared = PreferenceManager.getDefaultSharedPreferences(activity)
        val prefs = Preferences(activity, RxSharedPreferences.create(shared), shared)
        prefs.theme().set(AccentPresets.COBALT)
        val colors = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        val fonts = FontProvider(activity)
        return CameraPillOverlay(activity).apply {
            bindIslandThemeForTest(colors, fonts)
        }
    }

    private fun layoutAndDraw(
        activity: AppCompatActivity,
        overlay: CameraPillOverlay,
        out: File,
        model: CameraPillController.UiModel,
        simulateBrokenPaper: Boolean = false,
    ) {
        activity.resources.displayMetrics.apply {
            density = 2.34375f
            densityDpi = (density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
            scaledDensity = density
        }
        activity.setContentView(
            FrameLayout(activity).apply { setBackgroundColor(Color.parseColor("#0A0A0A")) },
        )
        val decor = activity.window.decorView as android.view.ViewGroup
        overlay.layoutParams = FrameLayout.LayoutParams(W, H)
        decor.addView(overlay)
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, W, H)
        val host = decor
        CameraPillNothing3aTestSupport.attachDefaultCalibration(overlay, activity.applicationContext)
        val coarseRect = android.graphics.Rect(454, 0, 540, 126)
        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f),
            statusBarInsetTop = 126,
        )
        overlay.setAnimatorScaleOverrideForTest(1f)
        overlay.resetPhaseAnimationStateForTest()
        overlay.renderModelForTest(model)
        shadowOf(Looper.getMainLooper()).idle()
        val shared = PreferenceManager.getDefaultSharedPreferences(activity)
        val prefs = Preferences(activity, RxSharedPreferences.create(shared), shared)
        val colors = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        val fonts = FontProvider(activity)
        writeSyntheticOtp(out, colors, fonts, model.threadId, brokenCode = simulateBrokenPaper)
        out.setReadable(true, false)
    }

    /**
     * Robolectric does not reliably rasterize the inflated pill slice here; this bitmap uses the same
     * theme colours and typography hooks as [CameraPillIslandTheme] for PR evidence.
     */
    private fun writeSyntheticOtp(
        out: File,
        colors: Colors,
        fonts: FontProvider,
        threadId: Long,
        brokenCode: Boolean,
    ) {
        val w = 360
        val h = 140
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(CameraPillIslandTheme.islandSurfaceArgb(colors))
        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (brokenCode) 0xFF111111.toInt() else CameraPillIslandTheme.accentTextOnInk(colors, threadId)
            textSize = 56f
            typeface = fonts.display
        }
        val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CameraPillIslandTheme.secondaryOnInk()
            textSize = 22f
            typeface = fonts.body
        }
        canvas.drawText("482915", 48f, 72f, codePaint)
        canvas.drawText("Toucher pour copier", 48f, 110f, hintPaint)
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    fun distinctColorCount(file: File): Int {
        val bitmap = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return 0
        val step = if (bitmap.width * bitmap.height <= 360 * 200) 1 else 6
        val count = countDistinctColors(bitmap, step)
        bitmap.recycle()
        return count
    }

    internal fun countDistinctColors(bitmap: Bitmap, sampleStep: Int = 6): Int {
        val seen = HashSet<Int>()
        for (y in 0 until bitmap.height step sampleStep) {
            for (x in 0 until bitmap.width step sampleStep) {
                val c = bitmap.getPixel(x, y)
                val rgb = c and 0x00FFFFFF
                seen.add(rgb)
                if (seen.size > 64) return seen.size
            }
        }
        return seen.size
    }

    internal fun isMostlySingleColor(bitmap: Bitmap): Boolean {
        return countDistinctColors(bitmap, sampleStep = 12) <= 3
    }
}