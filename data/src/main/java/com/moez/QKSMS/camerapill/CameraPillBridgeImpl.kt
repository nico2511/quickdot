/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import android.content.Context
import android.provider.Settings
import dev.octoshrimpy.quik.manager.ActiveConversationManager
import io.reactivex.Observable
import io.reactivex.subjects.BehaviorSubject
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraPillBridgeImpl @Inject constructor(
    private val context: Context,
    private val activeConversationManager: ActiveConversationManager,
) : CameraPillBridge {

    private val hosts = AtomicInteger(0)
    private val controller = CameraPillController(
        reduceMotion = { isReduceMotionEnabled() },
    )
    private val relay = BehaviorSubject.createDefault(controller.currentModel())

    override val state: Observable<CameraPillController.UiModel> = relay.hide()

    override fun setHostActive(active: Boolean) {
        if (active) hosts.incrementAndGet() else hosts.decrementAndGet()
    }

    override fun dispatch(event: CameraPillEvent) {
        if (!isActive()) return
        controller.dispatch(event)
        publish()
    }

    override fun notifyIncomingMessage(threadId: Long, displayName: String, body: String) {
        if (!isActive()) return
        if (activeConversationManager.getActiveConversation() == threadId) return

        val otp = CameraPillOtp.extractCode(body)
        if (otp != null) {
            dispatch(CameraPillEvent.IncomingOtp(threadId, otp, body))
        } else {
            dispatch(
                CameraPillEvent.IncomingMessage(
                    threadId = threadId,
                    initials = CameraPillOtp.initials(displayName),
                    firstName = CameraPillOtp.firstName(displayName),
                    snippet = body,
                ),
            )
        }
    }

    override fun notifySendStarted() {
        if (!isActive()) return
        dispatch(CameraPillEvent.SendStarted)
    }

    override fun notifySendFinished(success: Boolean) {
        if (!isActive()) return
        if (success) {
            dispatch(CameraPillEvent.SendSucceeded)
        } else {
            dispatch(CameraPillEvent.SendFailed)
        }
    }

    override fun tick() {
        controller.tick()
        publish()
    }

    fun forceRest() {
        controller.resetToRest()
        publish()
    }

    fun forceIncomingHold(threadId: Long, initials: String, firstName: String, snippet: String) {
        controller.showIncomingHoldForDebug(threadId, initials, firstName, snippet)
        publish()
    }

    fun forceIncomingExpand(threadId: Long, initials: String, firstName: String, snippet: String) {
        controller.showIncomingExpandForDebug(threadId, initials, firstName, snippet)
        publish()
    }

    fun forceSendingForDebug() {
        controller.showSendingForDebug()
        publish()
    }

    fun forceSentForDebug() {
        controller.showSentForDebug()
        publish()
    }

    fun forceSendFailedForDebug() {
        controller.showSendFailedForDebug()
        publish()
    }

    fun forceOtpForDebug(threadId: Long, code: String, fullText: String) {
        controller.showOtpForDebug(threadId, code, fullText)
        publish()
    }

    fun forceOtpCopiedForDebug(threadId: Long, code: String) {
        controller.showOtpCopiedForDebug(threadId, code)
        publish()
    }

    fun forceExpandedCardForDebug(threadId: Long, preview: String, replyLabel: String) {
        controller.showExpandedCardForDebug(threadId, preview, replyLabel)
        publish()
    }

    fun forceDispatch(event: CameraPillEvent) {
        controller.dispatch(event)
        publish()
    }

    private fun isActive(): Boolean = hosts.get() > 0

    private fun publish() {
        val next = controller.currentModel()
        if (next == relay.value) return
        relay.onNext(next)
    }

    private fun isReduceMotionEnabled(): Boolean =
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
}