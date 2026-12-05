package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

/**
 * Garde-fous pour la régression écran principal vide (Nothing 3a, cutout centré).
 */
class CameraPillMainRegressionTest {

    @Test
    fun cutoutPlacement_doesNotShrinkToolbarWithSymmetricPadding() {
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(CutoutRect(left = 460, top = 0, right = 580, bottom = 80)),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = 1080,
        )
        assertEquals(0, placement.contentPaddingHorizontal)
    }

    @Test
    fun mainLayouts_noInlineCameraPillOverlay() {
        val base = File(System.getProperty("user.dir") ?: ".")
        val presentationRoot = if (base.name == "presentation") base else File(base, "presentation")
        listOf("main_activity.xml", "compose_activity.xml").forEach { name ->
            val xml = File(presentationRoot, "src/main/res/layout/$name").readText()
            assertFalse(
                "$name must not embed cameraPillOverlay (DecorView host)",
                xml.contains("@+id/cameraPillOverlay"),
            )
        }
    }
}