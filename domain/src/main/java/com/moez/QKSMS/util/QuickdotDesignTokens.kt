package dev.octoshrimpy.quik.util

/**
 * Colour / surface tokens for Quickdot Nothing OS (design.md).
 * XML resources should stay aligned with these values; unit tests enforce that.
 */
object QuickdotDesignTokens {

    const val PRIMARY = 0xFFD71921.toInt()

    object Light {
        const val BACKGROUND = 0xFFF5F5F5.toInt()
        const val ON_SURFACE = 0xFF141414.toInt()
        const val ON_SURFACE_VARIANT = 0xFF525252.toInt()
        const val OUTLINE_VARIANT = 0xFFD4D4D4.toInt()
        const val SURFACE_CONTAINER_LOW = 0xFFEFEFEF.toInt()
        const val SURFACE_CONTAINER = 0xFFE8E8E8.toInt()
    }

    object Dark {
        const val BACKGROUND = 0xFF111111.toInt()
        const val SURFACE_CONTAINER_LOWEST = 0xFF161616.toInt()
        /** Cards, bottom containers, received bubbles. */
        const val SURFACE_CONTAINER_LOW = 0xFF1A1A1A.toInt()
        /** Search bar, compose field, medium containers. */
        const val SURFACE_CONTAINER = 0xFF212121.toInt()
        const val SURFACE_CONTAINER_HIGH = 0xFF292929.toInt()
        const val ON_SURFACE = 0xFFF5F5F5.toInt()
        const val ON_SURFACE_VARIANT = 0xFFA3A3A3.toInt()
        const val OUTLINE_VARIANT = 0xFF2E2E2E.toInt()
    }

    const val WCAG_TEXT_MIN_RATIO = 4.5

    fun primaryTextContrastOnLightBackground(): Double =
        accentContrastRatio(Light.ON_SURFACE and 0xFFFFFF, Light.BACKGROUND and 0xFFFFFF)

    fun primaryTextContrastOnDarkBackground(): Double =
        accentContrastRatio(Dark.ON_SURFACE and 0xFFFFFF, Dark.BACKGROUND and 0xFFFFFF)
}