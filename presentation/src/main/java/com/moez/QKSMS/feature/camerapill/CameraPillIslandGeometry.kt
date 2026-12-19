/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.drawable.GradientDrawable
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacement
import dev.octoshrimpy.quik.camerapill.CameraPillController
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal data class IslandFrame(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
    val cornerRadiusPx: Float,
)

internal object CameraPillIslandGeometry {

    /** Pure black island surface in the light app theme. */
    const val INK_COLOR_LIGHT = 0xFF000000.toInt()

    /** Anthracite island surface on dark / black themes so the pill separates from the backdrop. */
    const val INK_COLOR_NIGHT = 0xFF1E1E1E.toInt()

    /** Subtle light border (~24 % white) on night island surfaces. */
    const val INK_BORDER_COLOR_NIGHT = 0x3DFFFFFF

    const val INK_BORDER_WIDTH_DP = 1

    @Deprecated("Use inkColor(night)", ReplaceWith("inkColor(night)"))
    const val INK_COLOR = INK_COLOR_LIGHT

    fun inkColor(night: Boolean): Int = if (night) INK_COLOR_NIGHT else INK_COLOR_LIGHT

    fun inkStrokeWidthPx(density: Float, night: Boolean): Int =
        if (night) {
            (INK_BORDER_WIDTH_DP * density).roundToInt().coerceAtLeast(1)
        } else {
            0
        }

    fun buildInkDrawable(
        night: Boolean,
        cornerRadiusPx: Float,
        maxSidePx: Int,
        density: Float,
    ): GradientDrawable {
        val cap = maxSidePx / 2f
        val radius = min(cornerRadiusPx, cap)
        return GradientDrawable().apply {
            setColor(inkColor(night))
            cornerRadius = radius
            val strokePx = inkStrokeWidthPx(density, night)
            if (strokePx > 0) {
                setStroke(strokePx, INK_BORDER_COLOR_NIGHT)
            }
        }
    }
    const val COMPACT_VERTICAL_PAD_DP = 8
    const val COMPACT_SIDE_PAD_DP = 12
    const val HOLE_SIDE_CLEARANCE_DP = 6
    const val EXPANDED_TOP_ABOVE_HOLE_DP = 4
    const val EXPANDED_CONTENT_BELOW_HOLE_DP = 8
    const val EXPANDED_CORNER_DP = 30
    const val EXPANDED_SIDE_MARGIN_DP = 10
    const val EXPANDED_CARD_SIDE_MARGIN_DP = 8

    fun isCompactPhase(phase: CameraPillController.Phase): Boolean =
        phase == CameraPillController.Phase.SENDING ||
            phase == CameraPillController.Phase.SENT ||
            phase == CameraPillController.Phase.SEND_FAILED ||
            phase == CameraPillController.Phase.INCOMING_HOLD ||
            phase == CameraPillController.Phase.OTP_COPIED

    fun isExpandedCardPhase(phase: CameraPillController.Phase): Boolean =
        phase == CameraPillController.Phase.INCOMING_EXPAND ||
            phase == CameraPillController.Phase.OTP ||
            phase == CameraPillController.Phase.EXPANDED_CARD

    fun computeFrame(
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
        overlayWidthPx: Int,
        density: Float,
        compactWidthPx: Int,
        compactHeightPx: Int,
        expandedWidthPx: Int,
        expandedHeightPx: Int,
        expandProgress: Float,
    ): IslandFrame {
        val cx = placement.centerXInOverlay
        val cy = placement.centerYInOverlay
        val ringPx = placement.ringDiameterPx.coerceAtLeast(1)
        val dp: (Int) -> Int = { (it * density).roundToInt() }

        if (phase == CameraPillController.Phase.REST) {
            val size = ringPx
            val left = (cx - size / 2f).roundToInt()
            val top = (cy - size / 2f).roundToInt()
            return IslandFrame(left, top.coerceAtLeast(0), size, size, size / 2f)
        }

        if (isCompactPhase(phase)) {
            val h = compactHeightPx.coerceAtLeast(ringPx + dp(COMPACT_VERTICAL_PAD_DP * 2))
            val gapMin = holeGapWidthPx(placement, density)
            val w = compactWidthPx.coerceAtLeast(gapMin + dp(72))
            val left = (cx - w / 2f).roundToInt()
                .coerceIn(sideMarginPx(density, EXPANDED_SIDE_MARGIN_DP), max(0, overlayWidthPx - w - sideMarginPx(density, EXPANDED_SIDE_MARGIN_DP)))
            val top = (cy - h / 2f).roundToInt().coerceAtLeast(1)
            return IslandFrame(left, top, w, h, h / 2f)
        }

        val hole = placement.holeRectInOverlay
        val sideMargin = if (
            phase == CameraPillController.Phase.EXPANDED_CARD ||
            phase == CameraPillController.Phase.INCOMING_EXPAND
        ) {
            dp(EXPANDED_CARD_SIDE_MARGIN_DP)
        } else {
            dp(EXPANDED_SIDE_MARGIN_DP)
        }
        val fullW = expandedWidthPx.coerceIn(ringPx + dp(80), overlayWidthPx - sideMargin * 2)
        val fullH = expandedHeightPx.coerceAtLeast(ringPx + dp(48))
        val topExpanded = if (hole != null) {
            expandedIslandTopPx(placement, ringPx, density)
        } else {
            (cy - fullH / 2f).roundToInt().coerceAtLeast(1)
        }
        val leftExpanded = ((overlayWidthPx - fullW) / 2f).roundToInt()
            .coerceIn(sideMargin, max(sideMargin, overlayWidthPx - fullW - sideMargin))

        if (phase == CameraPillController.Phase.INCOMING_EXPAND) {
            val rest = computeFrame(
                placement,
                CameraPillController.Phase.REST,
                overlayWidthPx,
                density,
                compactWidthPx,
                compactHeightPx,
                expandedWidthPx,
                expandedHeightPx,
                expandProgress,
            )
            val expanded = IslandFrame(
                leftExpanded,
                topExpanded,
                fullW,
                fullH,
                dp(EXPANDED_CORNER_DP).toFloat(),
            )
            return lerp(rest, expanded, expandProgress.coerceIn(0f, 1f))
        }

        return IslandFrame(
            leftExpanded,
            topExpanded,
            fullW,
            fullH,
            dp(EXPANDED_CORNER_DP).toFloat(),
        )
    }

    fun holeGapWidthPx(placement: CameraCutoutPlacement, density: Float): Int {
        val holeW = placement.holeRectInOverlay?.width ?: placement.ringDiameterPx
        return holeW + (HOLE_SIDE_CLEARANCE_DP * 2 * density).roundToInt()
    }

    fun compactHeightPx(ringDiameterPx: Int, density: Float): Int =
        ringDiameterPx + (COMPACT_VERTICAL_PAD_DP * 2 * density).roundToInt()

    /**
     * Top edge for compact pills: vertically centered on the calibrated hole center.
     * Expanded cards use the same anchor so DEBUG offset Y shifts compacts and cards together.
     */
    fun compactAlignedIslandTopPx(placement: CameraCutoutPlacement, ringDiameterPx: Int, density: Float): Int {
        val cy = placement.centerYInOverlay
        val h = compactHeightPx(ringDiameterPx.coerceAtLeast(1), density)
        return (cy - h / 2f).roundToInt().coerceAtLeast(1)
    }

    /** Pre-0.2.109 anchor: `hole.top − EXPANDED_TOP_ABOVE_HOLE_DP` (cards sat lower than compacts on 3a). */
    internal fun legacyExpandedIslandTopPx(placement: CameraCutoutPlacement, density: Float): Int {
        val holeTop = placement.holeRectInOverlay?.top
            ?: placement.centerYInOverlay.roundToInt()
        return (holeTop - (EXPANDED_TOP_ABOVE_HOLE_DP * density).roundToInt()).coerceAtLeast(1)
    }

    fun expandedIslandTopPx(
        placement: CameraCutoutPlacement,
        ringDiameterPx: Int,
        density: Float,
    ): Int =
        if (placement.holeRectInOverlay != null) {
            compactAlignedIslandTopPx(placement, ringDiameterPx, density)
        } else {
            (placement.centerYInOverlay - compactHeightPx(ringDiameterPx.coerceAtLeast(1), density) / 2f)
                .roundToInt()
                .coerceAtLeast(1)
        }

    private fun sideMarginPx(density: Float, dp: Int): Int = (dp * density).roundToInt()

    private fun lerp(a: IslandFrame, b: IslandFrame, t: Float): IslandFrame = IslandFrame(
        left = (a.left + (b.left - a.left) * t).roundToInt(),
        top = (a.top + (b.top - a.top) * t).roundToInt(),
        width = (a.width + (b.width - a.width) * t).roundToInt().coerceAtLeast(1),
        height = (a.height + (b.height - a.height) * t).roundToInt().coerceAtLeast(1),
        cornerRadiusPx = a.cornerRadiusPx + (b.cornerRadiusPx - a.cornerRadiusPx) * t,
    )
}