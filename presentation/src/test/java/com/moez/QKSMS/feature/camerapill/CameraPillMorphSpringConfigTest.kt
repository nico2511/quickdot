/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraPillMorphSpringConfigTest {

    @Test
    fun openProfile_uses200_082() {
        val p = CameraPillMorphSpringConfig.profile(CameraPillMorphSpringConfig.MorphKind.OPEN, 71, 380)
        assertEquals(CameraPillMorphSpringConfig.Profile.OPEN, p)
        assertEquals(CameraPillMorphSpringConfig.OPEN_STIFFNESS, CameraPillMorphSpringConfig.stiffness(p, slow = false))
        assertEquals(CameraPillMorphSpringConfig.OPEN_DAMPING_RATIO, CameraPillMorphSpringConfig.dampingRatio(p))
    }

    @Test
    fun closeProfile_uses260_09() {
        val p = CameraPillMorphSpringConfig.profile(CameraPillMorphSpringConfig.MorphKind.CLOSE, 380, 71)
        assertEquals(CameraPillMorphSpringConfig.Profile.CLOSE, p)
        assertEquals(CameraPillMorphSpringConfig.CLOSE_STIFFNESS, CameraPillMorphSpringConfig.stiffness(p, slow = false))
        assertEquals(CameraPillMorphSpringConfig.CLOSE_DAMPING_RATIO, CameraPillMorphSpringConfig.dampingRatio(p))
    }

    @Test
    fun openResizeProfile_uses220_086() {
        val p = CameraPillMorphSpringConfig.profile(CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE, 360, 400)
        assertEquals(CameraPillMorphSpringConfig.Profile.OPEN_RESIZE, p)
        assertEquals(CameraPillMorphSpringConfig.OPEN_RESIZE_STIFFNESS, CameraPillMorphSpringConfig.stiffness(p, slow = false))
        assertEquals(CameraPillMorphSpringConfig.OPEN_RESIZE_DAMPING_RATIO, CameraPillMorphSpringConfig.dampingRatio(p))
    }
}