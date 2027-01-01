/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.AppCompatImageView
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.DisplayMetrics
import android.util.TypedValue
import androidx.core.content.ContextCompat
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StyleRes
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/** Robolectric JVM rendering: measure, layout, rasterize to PNG under `presentation/build/ui-screenshots/`. */
object UiScreenshotHarness {

    const val SCREEN_WIDTH_PX = 1080
    const val SCREEN_HEIGHT_PX = 2340
    /** 360×640 dp at xxhdpi — small-phone intro layout check */
    const val SMALL_SCREEN_HEIGHT_PX = 1920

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

    /**
     * Sets Robolectric resource qualifiers (`values/` vs `values-night/`) **before** the activity
     * is created so [Activity.setTheme] resolves the correct style graph.
     */
    fun applyRobolectricQualifiers(variant: ThemeVariant) {
        when (variant) {
            ThemeVariant.LIGHT -> RuntimeEnvironment.setQualifiers("+notnight")
            ThemeVariant.DARK, ThemeVariant.BLACK_OLED -> RuntimeEnvironment.setQualifiers("+night")
        }
        AppCompatDelegate.setDefaultNightMode(
            when (variant) {
                ThemeVariant.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeVariant.DARK, ThemeVariant.BLACK_OLED -> AppCompatDelegate.MODE_NIGHT_YES
            },
        )
    }

    fun newThemedActivity(variant: ThemeVariant): AppCompatActivity {
        applyRobolectricQualifiers(variant)
        val themeRes = when (variant) {
            ThemeVariant.LIGHT, ThemeVariant.DARK -> R.style.AppTheme
            ThemeVariant.BLACK_OLED -> R.style.AppTheme_Black
        }
        UiScreenshotHostActivity.pendingThemeRes = themeRes
        val activity = Robolectric.buildActivity(
            UiScreenshotHostActivity::class.java,
            Intent().putExtra(UiScreenshotHostActivity.EXTRA_THEME_RES, themeRes),
        ).setup().get()
        applyXxhdpiPhoneMetrics(activity)
        assertThemePalette(activity, variant)
        return activity
    }

    /**
     * Ensures [AppCompatViewInflater] ran: `app:tint="?android:attr/textColorPrimary"` must apply.
     */
    fun assertAppCompatIconPrimaryTint(activity: Activity, variant: ThemeVariant) {
        val root = activity.layoutInflater.inflate(R.layout.conversation_recipient_list_item, null, false)
        val themeIcon = root.findViewById<ImageView>(R.id.theme)
        assert(themeIcon is AppCompatImageView) {
            "expected AppCompatImageView, got ${themeIcon?.javaClass?.simpleName}"
        }
        val tintList = themeIcon.imageTintList
        assert(tintList != null) { "imageTintList missing on conversation recipient theme icon" }
        val expectedTint = resolveThemeColorAttr(activity, android.R.attr.textColorPrimary)
        val actualTint = tintList!!.defaultColor
        assert((actualTint and 0xFFFFFF) == (expectedTint and 0xFFFFFF)) {
            "icon tint #${actualTint and 0xFFFFFF} != textColorPrimary #${expectedTint and 0xFFFFFF}"
        }
        when (variant) {
            ThemeVariant.DARK, ThemeVariant.BLACK_OLED -> {
                assert(normalizedLuma(actualTint) > 0.8f) {
                    "dark theme icon tint should be light (got ${actualTint and 0xFFFFFF})"
                }
            }
            ThemeVariant.LIGHT -> {
                assert(normalizedLuma(actualTint) < 0.2f) {
                    "light theme icon tint should be dark (got ${actualTint and 0xFFFFFF})"
                }
            }
        }
    }

    fun assertThemePalette(activity: Activity, variant: ThemeVariant) {
        val background = resolveThemeColorAttr(activity, android.R.attr.windowBackground)
        val textPrimary = resolveThemeColorAttr(activity, android.R.attr.textColorPrimary)
        val bgL = normalizedLuma(background)
        val textL = normalizedLuma(textPrimary)
        when (variant) {
            ThemeVariant.LIGHT -> {
                assert(bgL > 0.8f) { "LIGHT windowBackground too dark (luma=$bgL rgb=${background and 0xFFFFFF})" }
                assert(textL < 0.2f) { "LIGHT textColorPrimary too light (luma=$textL)" }
            }
            ThemeVariant.DARK -> {
                assert(bgL < 0.15f) { "DARK windowBackground too bright (luma=$bgL rgb=${background and 0xFFFFFF})" }
                assert((background and 0xFFFFFF) != 0) {
                    "DARK should use anthracite (#111111), not pure black"
                }
                assert(textL > 0.8f) { "DARK textColorPrimary too dark (luma=$textL)" }
            }
            ThemeVariant.BLACK_OLED -> {
                assert((background and 0xFFFFFF) == 0) {
                    "BLACK_OLED windowBackground must be #000000 (got #${(background and 0xFFFFFF).toString(16)})"
                }
                assert(textL > 0.8f) { "BLACK_OLED textColorPrimary too dark (luma=$textL)" }
            }
        }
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

    /** Binds pre-built row views for Robolectric screenshots (no adapter diffing). */
    fun bindStaticRows(recyclerView: RecyclerView, rowViews: List<View>) {
        recyclerView.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount(): Int = rowViews.size
            override fun getItemViewType(position: Int): Int = position
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val row = rowViews[viewType]
                (row.parent as? ViewGroup)?.removeView(row)
                return object : RecyclerView.ViewHolder(row) {}
            }
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        }
        recyclerView.setHasFixedSize(false)
        val listWidth = if (recyclerView.layoutParams.width > 0) {
            recyclerView.layoutParams.width
        } else {
            SCREEN_WIDTH_PX
        }
        measureExactWidth(recyclerView, listWidth)
    }

    fun clampMaxHeight(view: View, widthPx: Int, maxHeightPx: Int) {
        measureExactWidth(view, widthPx)
        if (view.measuredHeight > maxHeightPx) {
            measureExact(view, widthPx, maxHeightPx)
        }
    }

    fun inflateScrollableScreen(activity: Activity, layoutId: Int, maxHeightFraction: Float = 0.85f): View {
        val root = activity.layoutInflater.inflate(layoutId, null, false)
        val targetHeight = (SCREEN_HEIGHT_PX * maxHeightFraction).toInt()
        measureExact(root, SCREEN_WIDTH_PX, targetHeight)
        return root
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

    fun normalizedLuma(argb: Int): Float = luma(argb) / 255f

    private fun luma(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    private fun Context.resolveThemeBackground(): Int =
        resolveThemeColor(android.R.attr.windowBackground)

    private fun resolveThemeColorAttr(context: Context, attr: Int): Int {
        val typed = TypedValue()
        val resolved = context.theme.resolveAttribute(attr, typed, true)
        assert(resolved) { "theme attribute $attr not resolved" }
        return when {
            typed.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT -> typed.data
            typed.resourceId != 0 -> ContextCompat.getColor(context, typed.resourceId)
            else -> error("theme attribute $attr has unsupported type ${typed.type}")
        }
    }
}