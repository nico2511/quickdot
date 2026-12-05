package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Régression Nothing Phone (3a) — diagnostic réel 0.2.91 (MODEL=A059).
 */
class CameraCutoutNothing3a092Test {

    private val screenW = 1080
    private val density = 2.34375f

    private val coarseRect = CutoutRect(left = 454, top = 0, right = 540, bottom = 126)
    private val pathBounds = CutoutPathBounds(
        left = 518.5f,
        top = 47.1f,
        right = 561.5f,
        bottom = 90.1f,
    )

    private val margin6Px = (6f * density).toInt()
    private val margin4Px = (4f * density).toInt()

    @Test
    fun coarseRectAlone_isRejectedWithoutPath() {
        val p = compute(rects = listOf(coarseRect), path = null, statusBar = 126)
        assertFalse(p.showRing)
        assertTrue(CameraCutoutPlacementCalculator.isCoarseStatusBarBand(coarseRect, 126))
    }

    @Test
    fun nothing3a_pathPrimary_ringAt540_68_6_diameterAbout43PlusMargin() {
        val p = compute(
            rects = listOf(coarseRect),
            path = pathBounds,
            statusBar = 126,
        )
        assertTrue(p.showRing)
        assertTrue(p.cutoutSource.contains("cutoutPath"))

        assertEquals(540f, p.holeCenterWindowX, 1f)
        assertEquals(68.6f, p.holeCenterWindowY, 1f)
        assertEquals(540f, p.centerXInOverlay, 1f)
        assertEquals(68.6f, p.centerYInOverlay, 1f)

        val expectedDiameter = CameraCutoutPlacementCalculator.ringDiameterFromHole(
            holeDiameterPx = 43f,
            marginPerSidePx = margin6Px,
            minMarginPerSidePx = margin4Px,
            minTouchPx = CameraCutoutPlacementCalculator.PILL_MIN_TOUCH_PX_FALLBACK,
        )
        assertEquals(expectedDiameter, p.ringDiameterPx)
        assertTrue(abs(p.ringDiameterPx - (43 + 2 * margin6Px)) <= 2)
    }

    private fun compute(
        rects: List<CutoutRect>,
        path: CutoutPathBounds?,
        statusBar: Int,
    ) = CameraCutoutPlacementCalculator.compute(
        cutoutRects = rects,
        overlayOriginScreenX = 0,
        overlayOriginScreenY = 0,
        overlayWidthPx = screenW,
        cutoutPathBounds = path,
        statusBarInsetTop = statusBar,
        ringMarginPerSidePx = margin6Px,
        ringMarginMinPerSidePx = margin4Px,
        cutoutSource = "decorView.rootWindowInsets",
    )
}