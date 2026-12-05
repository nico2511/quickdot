/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import java.util.ArrayDeque

/**
 * Machine à états + file d'événements pour la pastille caméra (testable).
 */
class CameraPillController(
    private val now: () -> Long = { System.currentTimeMillis() },
    private val reduceMotion: () -> Boolean = { false },
) {

    companion object {
        const val EXPAND_MS = 300L
        const val INCOMING_HOLD_MS = 5_000L
        const val OTP_HOLD_MS = 8_000L
        const val SENT_HOLD_MS = 1_500L
        const val SEND_FAILED_HOLD_MS = 1_800L
    }

    enum class Phase {
        REST,
        INCOMING_EXPAND,
        INCOMING_HOLD,
        OTP,
        OTP_COPIED,
        SENDING,
        SENT,
        SEND_FAILED,
        EXPANDED_CARD,
    }

    data class UiModel(
        val phase: Phase = Phase.REST,
        val threadId: Long = 0L,
        val initials: String = "",
        val firstName: String = "",
        val otpCode: String = "",
        val preview: String = "",
        val replyLabel: String = "",
        val expandProgress: Float = 0f,
        val contentDescription: String = "",
    )

    private val queue = ArrayDeque<CameraPillEvent>()
    private var model = UiModel()
    private var phaseEndsAt: Long = 0L
    private var expandStartedAt: Long = 0L

    fun currentModel(): UiModel = model

    fun dispatch(event: CameraPillEvent) {
        when (event) {
            CameraPillEvent.Dismiss,
            CameraPillEvent.OutsideTap,
            -> {
                when (model.phase) {
                    Phase.EXPANDED_CARD,
                    Phase.INCOMING_EXPAND,
                    -> settleRest()
                    else -> Unit
                }
                return
            }
            CameraPillEvent.CompactTap -> {
                if (model.phase == Phase.INCOMING_HOLD) {
                    expandStartedAt = now()
                    model = model.copy(
                        phase = Phase.INCOMING_EXPAND,
                        expandProgress = 0f,
                    )
                }
                return
            }
            CameraPillEvent.OtpCopied -> {
                if (model.phase == Phase.OTP) {
                    model = model.copy(phase = Phase.OTP_COPIED)
                    phaseEndsAt = now() + if (reduceMotion()) 0L else 1_200L
                }
                return
            }
            else -> {
                val canInterrupt =
                    event is CameraPillEvent.SendStarted && model.phase == Phase.REST ||
                        event is CameraPillEvent.SendSucceeded && model.phase == Phase.SENDING ||
                        event is CameraPillEvent.SendFailed && model.phase == Phase.SENDING
                if (model.phase != Phase.REST && !canInterrupt) {
                    queue.addLast(event)
                    return
                }
                apply(event)
            }
        }
    }

    /** Avance les minuteries (appelé depuis l’UI). */
    fun tick(): UiModel {
        val current = now()
        when (model.phase) {
            Phase.INCOMING_EXPAND -> {
                val progress = if (reduceMotion()) {
                    1f
                } else {
                    ((current - expandStartedAt).toFloat() / EXPAND_MS).coerceIn(0f, 1f)
                }
                model = model.copy(expandProgress = progress)
                if (progress >= 1f) {
                    model = model.copy(phase = Phase.INCOMING_HOLD, expandProgress = 1f)
                    phaseEndsAt = current + INCOMING_HOLD_MS
                }
            }
            Phase.INCOMING_HOLD,
            Phase.OTP,
            Phase.OTP_COPIED,
            Phase.SENT,
            Phase.SEND_FAILED,
            -> if (current >= phaseEndsAt) {
                settleRest()
                drainQueue()
            }
            Phase.SENDING -> Unit
            Phase.EXPANDED_CARD,
            Phase.REST,
            -> Unit
        }
        return model
    }

    fun animationDurationMs(): Long = if (reduceMotion()) 0L else EXPAND_MS

    fun resetToRest() {
        settleRest()
        queue.clear()
    }

    /** Debug / démo : pastille déjà dépliée. */
    fun showIncomingHoldForDebug(
        threadId: Long,
        initials: String,
        firstName: String,
        snippet: String,
    ) {
        queue.clear()
        model = UiModel(
            phase = Phase.INCOMING_HOLD,
            threadId = threadId,
            initials = initials,
            firstName = firstName,
            preview = snippet,
            expandProgress = 1f,
            contentDescription = firstName,
        )
        phaseEndsAt = now() + INCOMING_HOLD_MS
    }

    /** Debug / démo : animation d’expansion en cours. */
    fun showSendingForDebug() {
        queue.clear()
        model = UiModel(phase = Phase.SENDING, contentDescription = "")
    }

    fun showSentForDebug() {
        queue.clear()
        model = UiModel(phase = Phase.SENT, contentDescription = "")
        phaseEndsAt = now() + SENT_HOLD_MS
    }

    fun showSendFailedForDebug() {
        queue.clear()
        model = UiModel(phase = Phase.SEND_FAILED, contentDescription = "")
        phaseEndsAt = now() + SEND_FAILED_HOLD_MS
    }

    fun showOtpForDebug(threadId: Long, code: String, fullText: String) {
        queue.clear()
        model = UiModel(
            phase = Phase.OTP,
            threadId = threadId,
            otpCode = code,
            preview = fullText,
            contentDescription = code,
        )
        phaseEndsAt = now() + OTP_HOLD_MS
    }

    fun showOtpCopiedForDebug(threadId: Long, code: String) {
        queue.clear()
        model = UiModel(
            phase = Phase.OTP_COPIED,
            threadId = threadId,
            otpCode = code,
            contentDescription = code,
        )
        phaseEndsAt = now() + 1_200L
    }

    fun showExpandedCardForDebug(threadId: Long, preview: String, replyLabel: String) {
        queue.clear()
        model = UiModel(
            phase = Phase.EXPANDED_CARD,
            threadId = threadId,
            preview = preview,
            replyLabel = replyLabel,
            contentDescription = preview,
        )
    }

    fun showIncomingExpandForDebug(
        threadId: Long,
        initials: String,
        firstName: String,
        snippet: String,
        expandProgress: Float = 1f,
    ) {
        queue.clear()
        val progress = expandProgress.coerceIn(0.05f, 0.95f)
        expandStartedAt = now() - (progress * EXPAND_MS).toLong()
        model = UiModel(
            phase = Phase.INCOMING_EXPAND,
            threadId = threadId,
            initials = initials,
            firstName = firstName,
            preview = snippet,
            expandProgress = progress,
            contentDescription = firstName,
        )
    }

    private fun apply(event: CameraPillEvent) {
        when (event) {
            is CameraPillEvent.IncomingMessage -> {
                expandStartedAt = now()
                model = UiModel(
                    phase = Phase.INCOMING_EXPAND,
                    threadId = event.threadId,
                    initials = event.initials,
                    firstName = event.firstName,
                    preview = event.snippet,
                    contentDescription = event.firstName,
                )
                if (reduceMotion()) {
                    model = model.copy(phase = Phase.INCOMING_HOLD, expandProgress = 1f)
                    phaseEndsAt = now() + INCOMING_HOLD_MS
                }
            }
            is CameraPillEvent.IncomingOtp -> {
                model = UiModel(
                    phase = Phase.OTP,
                    threadId = event.threadId,
                    otpCode = event.code,
                    preview = event.fullText,
                    contentDescription = event.code,
                )
                phaseEndsAt = now() + OTP_HOLD_MS
            }
            CameraPillEvent.SendStarted -> {
                model = UiModel(phase = Phase.SENDING, contentDescription = "")
            }
            CameraPillEvent.SendSucceeded -> {
                model = model.copy(phase = Phase.SENT)
                phaseEndsAt = now() + SENT_HOLD_MS
            }
            CameraPillEvent.SendFailed -> {
                model = model.copy(phase = Phase.SEND_FAILED)
                phaseEndsAt = now() + SEND_FAILED_HOLD_MS
            }
            is CameraPillEvent.LongPress -> {
                model = model.copy(
                    phase = Phase.EXPANDED_CARD,
                    threadId = event.threadId,
                    preview = event.preview,
                    replyLabel = event.replyLabel,
                    contentDescription = event.preview,
                )
            }
            else -> Unit
        }
    }

    private fun settleRest() {
        model = UiModel()
        phaseEndsAt = 0L
        expandStartedAt = 0L
    }

    private fun drainQueue() {
        val next = queue.pollFirst() ?: return
        apply(next)
    }
}