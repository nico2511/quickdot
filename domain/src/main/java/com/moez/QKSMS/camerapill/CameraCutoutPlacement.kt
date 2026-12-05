/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Géométrie de la pastille caméra (sans dépendance View).
 * [CutoutRect] est en coordonnées écran / fenêtre (comme [android.view.DisplayCutout.getBoundingRects]).
 */
data class CutoutRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

/** Bounds du [android.view.DisplayCutout.getCutoutPath] (API 31+), repère fenêtre. */
data class CutoutPathBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val diameterPx: Float get() = max(width, height)

    fun isValid(): Boolean = width > 0f && height > 0f
}

data class CameraCutoutPlacement(
    /** Centre pastille dans le repère de l'overlay (px). */
    val centerXInOverlay: Float,
    val centerYInOverlay: Float,
    /** Diamètre visuel de l'anneau repos (px). */
    val ringDiameterPx: Int,
    val cutout: CutoutRect?,
    val contentPaddingHorizontal: Int = 0,
    /** Faux si pas de trou rond unique en haut (encoche, plusieurs rects, absent). */
    val showRing: Boolean = cutout != null,
    /** Origine géométrique du trou (diagnostic). */
    val cutoutSource: String = "",
    /** Centre trou en coordonnées fenêtre / écran. */
    val holeCenterWindowX: Float = 0f,
    val holeCenterWindowY: Float = 0f,
    /** Bounds du trou physique, repère overlay (px). */
    val holeRectInOverlay: CutoutRect? = null,
) {
    /** Y minimal pour le contenu (sous trou + marge), repère overlay. */
    fun contentShelfTopPx(holeClearancePx: Int): Float {
        val hole = holeRectInOverlay
        return if (hole != null) {
            hole.bottom.toFloat() + holeClearancePx
        } else {
            centerYInOverlay + ringDiameterPx / 2f + holeClearancePx
        }
    }

    fun withCalibrationOffset(offsetX: Int, offsetY: Int): CameraCutoutPlacement {
        if (offsetX == 0 && offsetY == 0) return this
        val hole = holeRectInOverlay
        return copy(
            centerXInOverlay = centerXInOverlay + offsetX,
            centerYInOverlay = centerYInOverlay + offsetY,
            holeCenterWindowX = holeCenterWindowX + offsetX,
            holeCenterWindowY = holeCenterWindowY + offsetY,
            holeRectInOverlay = hole?.let {
                CutoutRect(
                    it.left + offsetX,
                    it.top + offsetY,
                    it.right + offsetX,
                    it.bottom + offsetY,
                )
            },
            cutout = cutout?.let {
                CutoutRect(
                    it.left + offsetX,
                    it.top + offsetY,
                    it.right + offsetX,
                    it.bottom + offsetY,
                )
            },
        )
    }
}

object CameraCutoutPlacementCalculator {

    const val PILL_MIN_TOUCH_PX_FALLBACK = 48

    /** Marge legacy (tests) : total px autour du plus grand côté du rect. */
    const val RING_MARGIN_PX = 8

    /**
     * @param overlayOriginScreenX [View.getLocationOnScreen] X de l'overlay
     * @param overlayOriginScreenY [View.getLocationOnScreen] Y de l'overlay
     * @param ringMarginPerSidePx marge visuelle typique (ex. 6dp en px)
     * @param ringMarginMinPerSidePx plancher (ex. 4dp en px)
     */
    fun compute(
        cutoutRects: List<CutoutRect>,
        overlayOriginScreenX: Int,
        overlayOriginScreenY: Int,
        overlayWidthPx: Int,
        cutoutPathBounds: CutoutPathBounds? = null,
        statusBarInsetTop: Int = 0,
        ringMarginPx: Int = RING_MARGIN_PX,
        ringMarginPerSidePx: Int = ringMarginPx / 2,
        ringMarginMinPerSidePx: Int = ringMarginPx / 2,
        minTouchPx: Int = PILL_MIN_TOUCH_PX_FALLBACK,
        cutoutSource: String = "",
    ): CameraCutoutPlacement {
        val hole = resolveHoleGeometry(
            cutoutRects = cutoutRects,
            cutoutPathBounds = cutoutPathBounds,
            screenWidthPx = overlayWidthPx,
            statusBarInsetTop = statusBarInsetTop,
            ringMarginPerSidePx = ringMarginPerSidePx,
            ringMarginMinPerSidePx = ringMarginMinPerSidePx,
            minTouchPx = minTouchPx,
            baseSource = cutoutSource,
        )

        if (hole == null) {
            return CameraCutoutPlacement(
                centerXInOverlay = 0f,
                centerYInOverlay = 0f,
                ringDiameterPx = 0,
                cutout = null,
                contentPaddingHorizontal = 0,
                showRing = false,
                cutoutSource = cutoutSource,
            )
        }

        val holeOverlay = hole.referenceRect?.let { ref ->
            CutoutRect(
                left = ref.left - overlayOriginScreenX,
                top = ref.top - overlayOriginScreenY,
                right = ref.right - overlayOriginScreenX,
                bottom = ref.bottom - overlayOriginScreenY,
            )
        }
        return CameraCutoutPlacement(
            centerXInOverlay = hole.centerX - overlayOriginScreenX,
            centerYInOverlay = hole.centerY - overlayOriginScreenY,
            ringDiameterPx = hole.ringDiameterPx,
            cutout = hole.referenceRect,
            contentPaddingHorizontal = 0,
            showRing = true,
            cutoutSource = hole.source,
            holeCenterWindowX = hole.centerX,
            holeCenterWindowY = hole.centerY,
            holeRectInOverlay = holeOverlay,
        )
    }

    private data class HoleGeometry(
        val centerX: Float,
        val centerY: Float,
        val ringDiameterPx: Int,
        val referenceRect: CutoutRect?,
        val source: String,
    )

    private fun resolveHoleGeometry(
        cutoutRects: List<CutoutRect>,
        cutoutPathBounds: CutoutPathBounds?,
        screenWidthPx: Int,
        statusBarInsetTop: Int,
        ringMarginPerSidePx: Int,
        ringMarginMinPerSidePx: Int,
        minTouchPx: Int,
        baseSource: String,
    ): HoleGeometry? {
        if (cutoutPathBounds != null && cutoutPathBounds.isValid()) {
            val d = ringDiameterFromHole(
                cutoutPathBounds.diameterPx,
                ringMarginPerSidePx,
                ringMarginMinPerSidePx,
                minTouchPx,
            )
            val ref = CutoutRect(
                cutoutPathBounds.left.roundToInt(),
                cutoutPathBounds.top.roundToInt(),
                cutoutPathBounds.right.roundToInt(),
                cutoutPathBounds.bottom.roundToInt(),
            )
            return HoleGeometry(
                centerX = cutoutPathBounds.centerX,
                centerY = cutoutPathBounds.centerY,
                ringDiameterPx = d,
                referenceRect = ref,
                source = if (baseSource.isBlank()) "cutoutPath" else "$baseSource+cutoutPath",
            )
        }

        val cutout = selectPunchHoleCameraCutout(cutoutRects, screenWidthPx, statusBarInsetTop)
            ?: return null

        val holeDiameter = min(cutout.width, cutout.height).toFloat()
        val d = ringDiameterFromHole(
            holeDiameter,
            ringMarginPerSidePx,
            ringMarginMinPerSidePx,
            minTouchPx,
        )
        return HoleGeometry(
            centerX = cutout.centerX,
            centerY = cutout.centerY,
            ringDiameterPx = d,
            referenceRect = cutout,
            source = baseSource,
        )
    }

    fun ringDiameterFromHole(
        holeDiameterPx: Float,
        marginPerSidePx: Int,
        minMarginPerSidePx: Int,
        minTouchPx: Int,
    ): Int {
        val extra = max(2 * marginPerSidePx, 2 * minMarginPerSidePx)
        return (holeDiameterPx + extra).roundToInt().coerceAtLeast(minTouchPx)
    }

    fun isCoarseStatusBarBand(rect: CutoutRect, statusBarInsetTop: Int): Boolean {
        if (statusBarInsetTop <= 0) return false
        return rect.height >= statusBarInsetTop && rect.width < rect.height
    }

    /**
     * Un seul trou caméra arrondi en haut de l'écran ; masquer l'anneau sinon.
     */
    fun selectPunchHoleCameraCutout(
        rects: List<CutoutRect>,
        screenWidthPx: Int,
        statusBarInsetTop: Int = 0,
    ): CutoutRect? {
        if (screenWidthPx <= 0) return null
        val valid = rects
            .filter { it.width > 0 && it.height > 0 }
            .filterNot { isCoarseStatusBarBand(it, statusBarInsetTop) }
        if (valid.size != 1) return null

        val r = valid.single()
        val maxTop = max(96, screenWidthPx / 5)
        if (r.top > maxTop) return null
        if (r.width > screenWidthPx * 0.35f) return null
        if (r.height > screenWidthPx * 0.2f) return null

        val aspect = r.width.toFloat() / r.height.coerceAtLeast(1)
        if (aspect < 0.45f || aspect > 2.2f) return null

        return r
    }

    fun ringCenterMatchesCutout(
        placement: CameraCutoutPlacement,
        overlayOriginScreenX: Int,
        overlayOriginScreenY: Int,
    ): Boolean {
        if (!placement.showRing) return false
        val cx = placement.centerXInOverlay + overlayOriginScreenX
        val cy = placement.centerYInOverlay + overlayOriginScreenY
        return kotlin.math.abs(cx - placement.holeCenterWindowX) <= 1f &&
            kotlin.math.abs(cy - placement.holeCenterWindowY) <= 1f
    }
}