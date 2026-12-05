package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.common.util.BubbleTone
import dev.octoshrimpy.quik.util.AccentPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BubblePartStyleTest {

  private val night = false
  private val defaultOutgoingText = 0xFFE8E8E8.toInt()

  @Test
  fun noCustomFillWhenAccentIsDefault() {
    assertNull(
        BubblePartStyle.customOutgoingFill(
            isOutgoing = true,
            bubbleCustom = false,
            accent = AccentPresets.SIGNAL,
            night = night,
        ))
  }

  @Test
  fun noCustomFillForIncomingEvenWithCustomAccent() {
    assertNull(
        BubblePartStyle.customOutgoingFill(
            isOutgoing = false,
            bubbleCustom = true,
            accent = AccentPresets.COBALT,
            night = night,
        ))
  }

  @Test
  fun outgoingInkFallsBackToDefaultWhenNoCustomFill() {
    assertEquals(
        defaultOutgoingText,
        BubblePartStyle.outgoingInk(customOutgoingFill = null, defaultOutgoingText = defaultOutgoingText))
  }

  @Test
  fun outgoingInkUsesContrastBodyWhenCustomFill() {
    val fill = 0xFF3D4A5C.toInt()
    val ink = BubblePartStyle.outgoingInk(fill, defaultOutgoingText)
    assertEquals(BubbleTone.bodyTextForOutgoingFill(fill), ink)
  }
}