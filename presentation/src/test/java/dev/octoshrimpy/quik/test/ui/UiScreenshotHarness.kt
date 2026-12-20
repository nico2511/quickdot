/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.DisplayMetrics
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StyleRes
import dev.octoshrimpy.quik.R
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/** Robolectric JVM rendering: measure, layout, rasterize to PNG under `presentation/build/ui-screenshots/`. */
object UiScreenshotHarness {

    const val SCREEN_WIDTH_PX = 1080
    const val SCREEN_HEIGHT_PX = 2340

    enum class ThemeVariant(val fileToken: String, val sheetLabel: String) {
        LIGHT("clair", "Clair"),
        DARK("sombre", "Sombre"),
        BLACK_OLED("noir-oled", "Noir OLED"),
    }

    fun outputRoot(): File {
        val cwd = File(checkNotNull(System.getProperty("user.dir")))
        val dir = when {
            cwd.name == "presentation" -> File(cwd, "build/ui-screenshots")
            File(cwd, "presentation/build").isDirectory ->
                File(cwd, "presentation/build/ui-screenshots")
            else -> File(cwd, "build/ui-screenshots")
        }
        return dir.apply { mkdirs() }
    }

    fun artifactsDir(): File = File("/opt/cursor/artifacts/ui-screenshots").apply { mkdirs() }

    fun applyXxhdpiPhoneMetrics(context: Context) {
        context.resources.displayMetrics.apply {
            density = 3f
            scaledDensity = 3f
            densityDpi = DisplayMetrics.DENSITY_XXHIGH
            widthPixels = SCREEN_WIDTH_PX
            heightPixels = SCREEN_HEIGHT_PX
        }
    }

    fun themedActivity(activity: Activity, variant: ThemeVariant): Activity {
        applyXxhdpiPhoneMetrics(activity)
        val config = Configuration(activity.resources.configuration)
        when (variant) {
            ThemeVariant.LIGHT -> {
                config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    Configuration.UI_MODE_NIGHT_NO
                activity.setTheme(R.style.AppTheme)
            }
            ThemeVariant.DARK -> {
                config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    Configuration.UI_MODE_NIGHT_YES
                activity.setTheme(R.style.AppTheme)
            }
            ThemeVariant.BLACK_OLED -> {
                config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    Configuration.UI_MODE_NIGHT_YES
                activity.setTheme(R.style.AppTheme_Black)
            }
        }
        @Suppress("DEPRECATION")
        activity.resources.updateConfiguration(config, activity.resources.displayMetrics)
        return activity
    }

    fun wrapContent(
        activity: Activity,
        @StyleRes unusedThemeCheck: Int = R.style.AppTheme,
        builder: (Context) -> View,
    ): ViewGroup {
        val host = android.widget.FrameLayout(activity).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setBackgroundColor(activity.resolveThemeBackground())
            addView(builder(activity))
        }
        measureExactWidth(host, SCREEN_WIDTH_PX)
        return host
    }

    fun measureExactWidth(view: View, widthPx: Int) {
        val widthSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        view.measure(widthSpec, heightSpec)
        view.layout(0, 0, view.measuredWidth, max(view.measuredHeight, 1))
    }

    fun measureExact(view: View, widthPx: Int, heightPx: Int) {
        val widthSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
        view.measure(widthSpec, heightSpec)
        view.layout(0, 0, widthPx, heightPx)
    }

    fun renderToBitmap(view: View): Bitmap {
        val w = max(view.width, view.measuredWidth).coerceAtLeast(1)
        val h = max(view.height, view.measuredHeight).coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }

    fun savePng(bitmap: Bitmap, file: File) {
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    fun composeComparisonSheet(
        left: Bitmap,
        center: Bitmap,
        right: Bitmap,
        labels: Triple<String, String, String>,
    ): Bitmap {
        val columnWidth = max(left.width, max(center.width, right.width))
        val contentHeight = max(left.height, max(center.height, right.height))
        val header = 56
        val gap = 12
        val sheetW = columnWidth * 3 + gap * 4
        val sheetH = contentHeight + header + gap * 2
        val sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.rgb(32, 32, 36))
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bitmaps = listOf(left, center, right)
        val texts = listOf(labels.first, labels.second, labels.third)
        var x = gap
        bitmaps.forEachIndexed { index, bitmap ->
            val text = texts[index]
            val textW = labelPaint.measureText(text)
            canvas.drawText(text, x + (columnWidth - textW) / 2f, header / 2f + 12f, labelPaint)
            val top = header + gap + (contentHeight - bitmap.height) / 2
            canvas.drawBitmap(bitmap, x.toFloat(), top.toFloat(), null)
            x += columnWidth + gap
        }
        return sheet
    }

    fun assertBitmapHasVisualContent(bitmap: Bitmap) {
        assert(!isMostlySingleColor(bitmap)) {
            "bitmap looks empty or monochrome (${bitmap.width}x${bitmap.height})"
        }
        assert(countDistinctColors(bitmap) >= 8) {
            "expected several distinct colors, got ${countDistinctColors(bitmap)}"
        }
    }

    fun assertRowSelectionContrast(bitmap: Bitmap, rowTopY: Int, rowBottomY: Int) {
        val midY = (rowTopY + rowBottomY) / 2
        val x = bitmap.width / 4
        val selectedArgb = bitmap.getPixel(x, midY)
        val unselectedArgb = bitmap.getPixel(x, rowBottomY + (rowBottomY - rowTopY) / 2)
        val selectedLuma = luma(selectedArgb)
        val unselectedLuma = luma(unselectedArgb)
        assert(kotlin.math.abs(selectedLuma - unselectedLuma) >= 6) {
            "selected row should differ from neighbor (Δ=${
                kotlin.math.abs(selectedLuma - unselectedLuma)
            })"
        }
    }

    fun countDistinctColors(bitmap: Bitmap, sampleStep: Int = 6): Int {
        val seen = HashSet<Int>()
        for (y in 0 until bitmap.height step sampleStep) {
            for (x in 0 until bitmap.width step sampleStep) {
                seen.add(bitmap.getPixel(x, y) and 0x00FFFFFF)
                if (seen.size > 64) return seen.size
            }
        }
        return seen.size
    }

    fun isMostlySingleColor(bitmap: Bitmap): Boolean = countDistinctColors(bitmap, sampleStep = 12) <= 3

    private fun luma(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    private fun Context.resolveThemeBackground(): Int {
        val ta = theme.obtainStyledAttributes(intArrayOf(android.R.attr.windowBackground))
        val color = ta.getColor(0, Color.WHITE)
        ta.recycle()
        return color
    }
}