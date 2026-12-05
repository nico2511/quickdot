/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

sealed class CameraPillEvent {

    data class IncomingMessage(
        val threadId: Long,
        val initials: String,
        val firstName: String,
        val snippet: String,
    ) : CameraPillEvent()

    data class IncomingOtp(
        val threadId: Long,
        val code: String,
        val fullText: String,
    ) : CameraPillEvent()

    object SendStarted : CameraPillEvent()

    object SendSucceeded : CameraPillEvent()

    object SendFailed : CameraPillEvent()

    data class LongPress(
        val threadId: Long,
        val preview: String,
        val replyLabel: String,
    ) : CameraPillEvent()

    object Dismiss : CameraPillEvent()

    object OtpCopied : CameraPillEvent()

    object OutsideTap : CameraPillEvent()

    /** Compact island tapped (e.g. expand from [CameraPillController.Phase.INCOMING_HOLD]). */
    object CompactTap : CameraPillEvent()
}