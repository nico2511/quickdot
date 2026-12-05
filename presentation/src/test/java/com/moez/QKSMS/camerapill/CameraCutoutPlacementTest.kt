package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCutoutPlacementTest {

    private val screenW = 1080
    private val originX = 0
    private val originY = 0

    /** Nothing Phone 3a — trou centré. */
    private val centeredHole = CutoutRect(left = 505, top = 0, right = 575, bottom = 40)

    @Test
    fun centeredHole_ringCenterWithinOnePxOfCutout() {
        assertPlacementMatchesCutout(centeredHole)
        val p = placement(centeredHole)
        val expectedD = CameraCutoutPlacementCalculator.ringDiameterFromHole(
            holeDiameterPx = 40f,
            marginPerSidePx = CameraCutoutPlacementCalculator.RING_MARGIN_PX / 2,
            minMarginPerSidePx = CameraCutoutPlacementCalculator.RING_MARGIN_PX / 2,
            minTouchPx = CameraCutoutPlacementCalculator.PILL_MIN_TOUCH_PX_FALLBACK,
        )
        assertEquals(expectedD, p.ringDiameterPx)
    }

    @Test
    fun leftHole_ringCenterWithinOnePxOfCutout() {
        val hole = CutoutRect(left = 24, top = 8, right = 84, bottom = 68)
        assertPlacementMatchesCutout(hole)
    }

    @Test
    fun rightHole_ringCenterWithinOnePxOfCutout() {
        val hole = CutoutRect(left = 996, top = 12, right = 1056, bottom = 72)
        assertPlacementMatchesCutout(hole)
    }

    @Test
    fun notchMultipleRects_hidesRing() {
        val notch = listOf(
            CutoutRect(0, 0, 480, 80),
            CutoutRect(600, 0, 1080, 80),
        )
        val p = compute(notch)
        assertFalse(p.showRing)
        assertEquals(0, p.ringDiameterPx)
    }

    @Test
    fun wideTopBar_hidesRing() {
        val notch = CutoutRect(left = 0, top = 0, right = 700, bottom = 60)
        val p = compute(listOf(notch))
        assertFalse(p.showRing)
    }

    @Test
    fun noCutout_hidesRing() {
        val p = compute(emptyList())
        assertFalse(p.showRing)
        assertEquals(0, p.ringDiameterPx)
    }

    @Test
    fun subtractsOverlayScreenOrigin() {
        val p = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(centeredHole),
            overlayOriginScreenX = 12,
            overlayOriginScreenY = 36,
            overlayWidthPx = screenW,
        )
        assertTrue(
            CameraCutoutPlacementCalculator.ringCenterMatchesCutout(p, 12, 36),
        )
        assertEquals(528f, p.centerXInOverlay, 0.01f)
        assertEquals(-16f, p.centerYInOverlay, 0.01f)
    }

    private fun placement(cutout: CutoutRect) = compute(listOf(cutout))

    private fun compute(rects: List<CutoutRect>) = CameraCutoutPlacementCalculator.compute(
        cutoutRects = rects,
        overlayOriginScreenX = originX,
        overlayOriginScreenY = originY,
        overlayWidthPx = screenW,
        ringMarginPx = CameraCutoutPlacementCalculator.RING_MARGIN_PX,
    )

    private fun assertPlacementMatchesCutout(cutout: CutoutRect) {
        val p = compute(listOf(cutout))
        assertTrue(p.showRing)
        assertEquals(cutout, p.cutout)
        assertTrue(
            CameraCutoutPlacementCalculator.ringCenterMatchesCutout(p, originX, originY),
        )
        assertEquals(cutout.centerX, p.holeCenterWindowX, 1f)
        assertEquals(cutout.centerY, p.holeCenterWindowY, 1f)
    }
}