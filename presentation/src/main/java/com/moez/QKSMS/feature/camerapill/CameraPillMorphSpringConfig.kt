/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import kotlin.math.abs

/**
 * Paramètres ressort île caméra (DynamicAnimation SpringForce) — cible ressenti iOS.
 */
internal object CameraPillMorphSpringConfig {

    const val OPEN_STIFFNESS = 200f
    const val OPEN_DAMPING_RATIO = 0.82f

    const val CLOSE_STIFFNESS = 260f
    const val CLOSE_DAMPING_RATIO = 0.9f

    const val OPEN_RESIZE_STIFFNESS = 220f
    const val OPEN_RESIZE_DAMPING_RATIO = 0.86f

    const val SCALE_Y_START = 0.98f

    const val WIDTH_REVEAL_PROGRESS = 0.70f
    const val CONTENT_ENTER_DURATION_MS = 180L
    const val CONTENT_EXIT_DURATION_MS = 120L
    const val SENDING_SENT_CROSSFADE_MS = 150L

    enum class MorphKind {
        OPEN,
        CLOSE,
        PHASE_CHANGE,
        NONE,
    }

    enum class Profile {
        OPEN,
        CLOSE,
        OPEN_RESIZE,
    }

    fun profile(kind: MorphKind, fromWidth: Int, toWidth: Int): Profile = when (kind) {
        MorphKind.OPEN -> Profile.OPEN
        MorphKind.CLOSE -> Profile.CLOSE
        MorphKind.PHASE_CHANGE -> if (toWidth < fromWidth) Profile.CLOSE else Profile.OPEN_RESIZE
        MorphKind.NONE -> Profile.OPEN_RESIZE
    }

    fun stiffness(profile: Profile, slow: Boolean): Float {
        val base = when (profile) {
            Profile.OPEN -> OPEN_STIFFNESS
            Profile.CLOSE -> CLOSE_STIFFNESS
            Profile.OPEN_RESIZE -> OPEN_RESIZE_STIFFNESS
        }
        return base / if (slow) 25f else 1f
    }

    fun dampingRatio(profile: Profile): Float = when (profile) {
        Profile.OPEN -> OPEN_DAMPING_RATIO
        Profile.CLOSE -> CLOSE_DAMPING_RATIO
        Profile.OPEN_RESIZE -> OPEN_RESIZE_DAMPING_RATIO
    }
}