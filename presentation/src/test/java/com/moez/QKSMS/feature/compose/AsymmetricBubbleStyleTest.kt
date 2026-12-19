package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.util.QuickdotDesignTokens
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class AsymmetricBubbleStyleTest {

    private val density = 2f

    @Test
    fun incomingOnlyCornerUsesSmallSenderSide() {
        val radii = AsymmetricBubbleStyle.cornerRadiiPx(
            density,
            isOutgoing = false,
            AsymmetricBubbleStyle.Segment.ONLY,
        )
        val large = 16f * density
        val small = 4f * density
        assertEquals(small, radii[6], 0.01f)
        assertEquals(large, radii[0], 0.01f)
    }

    @Test
    fun outgoingOnlyCornerUsesSmallSenderSide() {
        val radii = AsymmetricBubbleStyle.cornerRadiiPx(
            density,
            isOutgoing = true,
            AsymmetricBubbleStyle.Segment.ONLY,
        )
        val large = 16f * density
        val small = 4f * density
        assertEquals(small, radii[4], 0.01f)
        assertEquals(large, radii[0], 0.01f)
    }

    @Test
    fun middleIncomingFlattensSenderEdge() {
        val radii = AsymmetricBubbleStyle.cornerRadiiPx(
            density,
            isOutgoing = false,
            AsymmetricBubbleStyle.Segment.MIDDLE,
        )
        val small = 4f * density
        assertArrayEquals(
            floatArrayOf(small, small, 32f, 32f, 32f, 32f, small, small),
            radii,
            0.01f,
        )
    }

    @Test
    fun incomingFillMatchesDesignTokens() {
        assertEquals(QuickdotDesignTokens.Dark.SURFACE_CONTAINER_LOW, AsymmetricBubbleStyle.incomingFill(night = true))
        assertEquals(QuickdotDesignTokens.Light.SURFACE_CONTAINER, AsymmetricBubbleStyle.incomingFill(night = false))
    }

    @Test
    fun incomingStrokeIsThickerThanOutgoing() {
        assertEquals(3, AsymmetricBubbleStyle.strokeWidthPx(density, isOutgoing = false))
        assertEquals(2, AsymmetricBubbleStyle.strokeWidthPx(density, isOutgoing = true))
    }

    @Test
    fun avatarAccentBorderMatchesIncomingStroke() {
        assertEquals(
            AsymmetricBubbleStyle.strokeWidthPx(density, isOutgoing = false),
            AsymmetricBubbleStyle.avatarAccentBorderPx(density),
        )
    }
}