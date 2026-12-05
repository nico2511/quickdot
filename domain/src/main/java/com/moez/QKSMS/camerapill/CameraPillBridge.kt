/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import io.reactivex.Observable

interface CameraPillBridge {

    val state: Observable<CameraPillController.UiModel>

    fun setHostActive(active: Boolean)

    fun tick()

    fun dispatch(event: CameraPillEvent)

    fun notifyIncomingMessage(threadId: Long, displayName: String, body: String)

    fun notifySendStarted()

    fun notifySendFinished(success: Boolean)
}