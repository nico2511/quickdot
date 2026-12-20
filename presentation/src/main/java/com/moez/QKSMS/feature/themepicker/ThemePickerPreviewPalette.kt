package dev.octoshrimpy.quik.feature.themepicker

import android.content.Context
import android.graphics.drawable.GradientDrawable
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.feature.compose.AsymmetricBubbleStyle
import kotlin.math.roundToInt

/** Fixed preview colours for the theme picker APERÇU card (UI mode, not prefs night). */
object ThemePickerPreviewPalette {

    data class Colors(
        val avatarFill: Int,
        val avatarInk: Int,
        val incomingFill: Int,
        val incomingInk: Int,
        val outgoingFill: Int,
        val outgoingInk: Int,
    )

    fun forNight(night: Boolean): Colors = if (night) {
        Colors(
            avatarFill = 0xFF1C1C1C.toInt(),
            avatarInk = 0xFFFFFFFF.toInt(),
            incomingFill = 0xFF161616.toInt(),
            incomingInk = 0xFFFFFFFF.toInt(),
            outgoingFill = 0xFFFFFFFF.toInt(),
            outgoingInk = 0xFF000000.toInt(),
        )
    } else {
        Colors(
            avatarFill = 0xFFEFEFEF.toInt(),
            avatarInk = 0xFF000000.toInt(),
            incomingFill = 0xFFFFFFFF.toInt(),
            incomingInk = 0xFF000000.toInt(),
            outgoingFill = 0xFF111111.toInt(),
            outgoingInk = 0xFFFFFFFF.toInt(),
        )
    }

    /** Uses the activity window background luma (matches applied AppCompat theme). */
    fun fromContext(context: Context): Colors = forNight(isDarkWindow(context))

    private fun isDarkWindow(context: Context): Boolean {
        val bg = context.resolveThemeColor(android.R.attr.windowBackground)
        val r = (bg shr 16) and 0xFF
        val g = (bg shr 8) and 0xFF
        val b = bg and 0xFF
        val luma = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
        return luma < 0.5f
    }

    fun avatarBackground(
        context: Context,
        palette: Colors,
        accent: Int,
        borderPx: Int,
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(palette.avatarFill)
        setStroke(borderPx, accent)
    }

    fun incomingBubble(
        context: Context,
        palette: Colors,
        accent: Int,
    ): GradientDrawable {
        val density = context.resources.displayMetrics.density
        val radii = AsymmetricBubbleStyle.cornerRadiiPx(
            density,
            isOutgoing = false,
            AsymmetricBubbleStyle.Segment.ONLY,
        )
        val strokePx = AsymmetricBubbleStyle.strokeWidthPx(density, isOutgoing = false)
        return bubbleDrawable(density, radii, palette.incomingFill, strokePx, accent)
    }

    fun outgoingBubble(context: Context, palette: Colors): GradientDrawable {
        val density = context.resources.displayMetrics.density
        val radii = AsymmetricBubbleStyle.cornerRadiiPx(
            density,
            isOutgoing = true,
            AsymmetricBubbleStyle.Segment.ONLY,
        )
        val strokePx = AsymmetricBubbleStyle.strokeWidthPx(density, isOutgoing = true)
        val stroke = AsymmetricBubbleStyle.outlineColor(context, AsymmetricBubbleStyle.nightMode(context))
        return bubbleDrawable(density, radii, palette.outgoingFill, strokePx, stroke)
    }

    private fun bubbleDrawable(
        density: Float,
        radii: FloatArray,
        fill: Int,
        strokePx: Int,
        strokeColor: Int,
    ): GradientDrawable = GradientDrawable().apply {
        cornerRadii = radii
        setColor(fill)
        setStroke(strokePx, strokeColor)
        val padH = (12f * density).roundToInt()
        val padV = (8f * density).roundToInt()
        setPadding(padH, padV, padH, padV)
    }
}