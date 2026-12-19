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
    fun camerapillSources_doNotHideOrOverrideStatusBars() {
        val base = File(System.getProperty("user.dir") ?: ".")
        val presentationRoot = if (base.name == "presentation") base else File(base, "presentation")
        val camerapillDir = File(
            presentationRoot,
            "src/main/java/com/moez/QKSMS/feature/camerapill",
        )
        val forbidden = listOf(
            ".hide(WindowInsetsCompat.Type.statusBars())",
            ".show(WindowInsetsCompat.Type.statusBars())",
            "setStatusBarInsetOverride",
        )
        camerapillDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
            val text = file.readText()
            forbidden.forEach { needle ->
                assertFalse(
                    "${file.name} must not call $needle",
                    text.contains(needle),
                )
            }
        }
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