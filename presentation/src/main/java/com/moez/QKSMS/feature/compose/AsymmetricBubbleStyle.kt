/*
 * Copyright (C) 2026 nico2511
 *
 * Variant C ("Asymmetric Nothing") conversation bubbles: matte fills, neutral 1 dp
 * outline on outgoing bubbles, 1.5 dp conversation-accent stroke on incoming bodies, and
 * 16/4 dp corners by group position.
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.view.View
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.BubbleTone
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.util.QuickdotDesignTokens
import kotlin.math.roundToInt

object AsymmetricBubbleStyle {

    enum class Segment {
        ONLY,
        FIRST,
        MIDDLE,
        LAST,
    }

    private const val CORNER_LARGE_DP = 16f
    private const val CORNER_SMALL_DP = 4f
    private const val STROKE_OUTGOING_DP = 1f
    private const val STROKE_INCOMING_DP = 1.5f
    const val AVATAR_ACCENT_BORDER_DP = 1.5f
    private const val PAD_H_DP = 12f
    private const val PAD_V_DP = 8f

    fun segment(canGroupWithPrevious: Boolean, canGroupWithNext: Boolean): Segment = when {
        !canGroupWithPrevious && !canGroupWithNext -> Segment.ONLY
        !canGroupWithPrevious && canGroupWithNext -> Segment.FIRST
        canGroupWithPrevious && canGroupWithNext -> Segment.MIDDLE
        else -> Segment.LAST
    }

    fun apply(
        bubble: View,
        context: Context,
        isOutgoing: Boolean,
        segment: Segment,
        night: Boolean,
        customOutgoingFill: Int?,
        threadAccent: Int? = null,
    ) {
        val density = context.resources.displayMetrics.density
        val radii = cornerRadiiPx(density, isOutgoing, segment)
        val strokePx = strokeWidthPx(density, isOutgoing)
        val fill = when {
            isOutgoing && customOutgoingFill != null -> customOutgoingFill
            isOutgoing -> defaultOutgoingFill(context, night)
            else -> incomingFill(night)
        }
        val stroke = when {
            !isOutgoing && threadAccent != null -> threadAccent
            else -> outlineColor(context, night)
        }
        val drawable = GradientDrawable().apply {
            cornerRadii = radii
            setColor(fill)
            setStroke(strokePx, stroke)
        }
        val padH = (PAD_H_DP * density).roundToInt()
        val padV = (PAD_V_DP * density).roundToInt()
        drawable.setPadding(padH, padV, padH, padV)
        bubble.background = drawable
        bubble.backgroundTintList = null
    }

    fun incomingFill(night: Boolean): Int =
        if (night) QuickdotDesignTokens.Dark.SURFACE_CONTAINER_LOW else QuickdotDesignTokens.Light.SURFACE_CONTAINER

    fun outlineColor(context: Context, night: Boolean): Int = context.getColorCompat(R.color.outlineVariant)

    fun strokeWidthPx(density: Float, isOutgoing: Boolean): Int {
        val strokeDp = if (isOutgoing) STROKE_OUTGOING_DP else STROKE_INCOMING_DP
        return (strokeDp * density).roundToInt().coerceAtLeast(1)
    }

    fun avatarAccentBorderPx(density: Float): Int =
        (AVATAR_ACCENT_BORDER_DP * density).roundToInt().coerceAtLeast(1)

    fun defaultOutgoingFill(context: Context, night: Boolean): Int =
        if (night) QuickdotDesignTokens.Dark.ON_SURFACE else QuickdotDesignTokens.Light.ON_SURFACE

    /**
     * GradientDrawable order: top-left x2, top-right x2, bottom-right x2, bottom-left x2.
     */
    fun cornerRadiiPx(density: Float, isOutgoing: Boolean, segment: Segment): FloatArray {
        val large = CORNER_LARGE_DP * density
        val small = CORNER_SMALL_DP * density
        return if (isOutgoing) {
            outgoingRadii(large, small, segment)
        } else {
            incomingRadii(large, small, segment)
        }
    }

    private fun incomingRadii(large: Float, small: Float, segment: Segment): FloatArray {
        val (tl, tr, br, bl) = when (segment) {
            Segment.ONLY -> Quad(large, large, large, small)
            Segment.FIRST -> Quad(large, large, large, small)
            Segment.MIDDLE -> Quad(small, large, large, small)
            Segment.LAST -> Quad(small, large, large, small)
        }
        return radiiArray(tl, tr, br, bl)
    }

    private fun outgoingRadii(large: Float, small: Float, segment: Segment): FloatArray {
        val (tl, tr, br, bl) = when (segment) {
            Segment.ONLY -> Quad(large, large, small, large)
            Segment.FIRST -> Quad(large, large, small, large)
            Segment.MIDDLE -> Quad(large, small, large, large)
            Segment.LAST -> Quad(large, small, large, large)
        }
        return radiiArray(tl, tr, br, bl)
    }

    private fun radiiArray(tl: Float, tr: Float, br: Float, bl: Float): FloatArray =
        floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)

    private data class Quad(val tl: Float, val tr: Float, val br: Float, val bl: Float)

    fun nightMode(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /** Outgoing ink for custom accent fills (unchanged tone logic). */
    fun outgoingInk(customOutgoingFill: Int?, defaultOutgoingText: Int): Int =
        BubblePartStyle.outgoingInk(customOutgoingFill, defaultOutgoingText)
}