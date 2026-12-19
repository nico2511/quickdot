/*
 * Shared bubble fill and outgoing ink for MMS part cards (file, vCard, audio).
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Context
import android.view.View
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.BubbleTone
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.model.Message

object BubblePartStyle {

    data class ThreadBubble(
        val accent: Int,
        val night: Boolean,
        val bubbleCustom: Boolean,
        val customOutgoingFill: Int?,
        val outgoingInk: Int,
    )

    fun forMessage(colors: Colors, context: Context, message: Message): ThreadBubble {
        val accent = colors.accentForThread(message.threadId)
        val night = colors.accentNight()
        val bubbleCustom = colors.bubbleUsesThreadAccent(message.threadId)
        val customOutgoingFill = customOutgoingFill(message.isMe(), bubbleCustom, accent, night)
        val outgoingInk = outgoingInk(customOutgoingFill, context.getColorCompat(R.color.bubbleOutgoingText))
        return ThreadBubble(accent, night, bubbleCustom, customOutgoingFill, outgoingInk)
    }

    fun customOutgoingFill(isOutgoing: Boolean, bubbleCustom: Boolean, accent: Int, night: Boolean): Int? =
        if (bubbleCustom && isOutgoing) BubbleTone.outgoingFill(accent, night) else null

    fun outgoingInk(customOutgoingFill: Int?, defaultOutgoingText: Int): Int =
        customOutgoingFill?.let(BubbleTone::bodyTextForOutgoingFill) ?: defaultOutgoingText

    fun View.applyPartBubbleBackground(
        context: Context,
        message: Message,
        bubble: ThreadBubble,
        segment: AsymmetricBubbleStyle.Segment = AsymmetricBubbleStyle.Segment.ONLY,
    ) {
        if (message.isMe()) {
            AsymmetricBubbleStyle.apply(
                this,
                context,
                isOutgoing = true,
                segment = segment,
                night = bubble.night,
                customOutgoingFill = if (bubble.bubbleCustom) {
                    BubbleTone.outgoingFill(bubble.accent, bubble.night)
                } else {
                    null
                },
            )
        } else {
            AsymmetricBubbleStyle.apply(
                this,
                context,
                isOutgoing = false,
                segment = segment,
                night = bubble.night,
                customOutgoingFill = null,
                threadAccent = bubble.accent,
            )
        }
    }
}