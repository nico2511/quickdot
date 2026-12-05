/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import android.os.Build

/**
 * Nothing Phone (3a) — calage trou caméra / île (unité : pixels écran).
 */
object CameraPillNothing3aDevice {

    const val MODEL_A059 = "A059"
    const val DEVICE_ASTEROIDS = "Asteroids"

    /** Défaut calibration Y (px), aligné sur le panneau debug Paramètres → À propos (partie 2). */
    const val DEFAULT_HOLE_CALIBRATION_OFFSET_Y_PX = -10

    fun isNothingPhone3a(
        model: String = Build.MODEL,
        device: String = Build.DEVICE,
    ): Boolean =
        model == MODEL_A059 ||
            device.equals(DEVICE_ASTEROIDS, ignoreCase = true)

    fun defaultHoleCalibrationOffsetYPx(
        model: String = Build.MODEL,
        device: String = Build.DEVICE,
    ): Int = if (isNothingPhone3a(model, device)) DEFAULT_HOLE_CALIBRATION_OFFSET_Y_PX else 0
}