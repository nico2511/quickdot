package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraPillNothing3aDeviceTest {

    @Test
    fun a059_getsDefaultMinus10PxYCalibration() {
        assertEquals(-10, CameraPillNothing3aDevice.defaultHoleCalibrationOffsetYPx("A059", "other"))
    }

    @Test
    fun asteroidsDevice_getsDefaultMinus10PxYCalibration() {
        assertEquals(-10, CameraPillNothing3aDevice.defaultHoleCalibrationOffsetYPx("", "Asteroids"))
    }

    @Test
    fun otherDevices_getZeroOffset() {
        assertEquals(0, CameraPillNothing3aDevice.defaultHoleCalibrationOffsetYPx("Pixel 8", "shiba"))
    }
}