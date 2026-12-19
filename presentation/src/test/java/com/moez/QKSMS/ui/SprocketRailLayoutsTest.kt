package dev.octoshrimpy.quik.ui

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class SprocketRailLayoutsTest {

    @Test
    fun noPresentationLayoutReferencesSprocketRail() {
        val layoutDir = File("src/main/res/layout")
        val offenders = layoutDir
            .listFiles { f -> f.extension == "xml" }
            .orEmpty()
            .filter { it.readText().contains("sprocket_rail") }
            .map { it.name }
        assertFalse(
            "layouts still reference sprocket_rail: $offenders",
            offenders.isNotEmpty(),
        )
    }
}