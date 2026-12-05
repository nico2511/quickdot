/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import dev.octoshrimpy.quik.camerapill.CameraPillNothing3aDevice
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraPillCalibrationPreferences @Inject constructor(
    context: Context,
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var offsetX: Int
        get() = resolveStoredOffset(KEY_OFFSET_X, defaultWhenAbsent = 0)
        set(value) = prefs.edit().putInt(KEY_OFFSET_X, value.coerceIn(MIN_OFFSET, MAX_OFFSET)).apply()

    var offsetY: Int
        get() = resolveStoredOffset(
            KEY_OFFSET_Y,
            defaultWhenAbsent = CameraPillNothing3aDevice.defaultHoleCalibrationOffsetYPx(),
        )
        set(value) = prefs.edit().putInt(KEY_OFFSET_Y, value.coerceIn(MIN_OFFSET, MAX_OFFSET)).apply()

    internal fun resolveStoredOffsetPx(
        key: String,
        defaultWhenAbsent: Int,
        model: String,
        device: String,
    ): Int {
        val absentDefault = when (key) {
            KEY_OFFSET_Y -> CameraPillNothing3aDevice.defaultHoleCalibrationOffsetYPx(model, device)
            else -> defaultWhenAbsent
        }
        val raw = if (prefs.contains(key)) prefs.getInt(key, absentDefault) else absentDefault
        return raw.coerceIn(MIN_OFFSET, MAX_OFFSET)
    }

    private fun resolveStoredOffset(key: String, defaultWhenAbsent: Int): Int =
        resolveStoredOffsetPx(key, defaultWhenAbsent, Build.MODEL, Build.DEVICE)

    companion object {
        const val PREFS_NAME = "camera_pill_calibration"
        const val KEY_OFFSET_X = "hole_offset_x_px"
        const val KEY_OFFSET_Y = "hole_offset_y_px"
        const val MIN_OFFSET = -40
        const val MAX_OFFSET = 40
    }
}