/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.content.Context
import org.robolectric.shadows.ShadowBuild

internal object CameraPillNothing3aTestSupport {

    fun prepareDeviceDefaults(context: Context) {
        ShadowBuild.setModel(dev.octoshrimpy.quik.camerapill.CameraPillNothing3aDevice.MODEL_A059)
        ShadowBuild.setDevice(dev.octoshrimpy.quik.camerapill.CameraPillNothing3aDevice.DEVICE_ASTEROIDS)
        context.getSharedPreferences(CameraPillCalibrationPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun attachDefaultCalibration(overlay: CameraPillOverlay, context: Context) {
        overlay.calibrationPreferences = CameraPillCalibrationPreferences(context)
    }
}