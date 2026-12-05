/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.view.isVisible
import kotlin.math.min

internal class CameraPillMorphContentTransition(
    private val translationEnterDp: Float,
    private val density: Float,
) {
    private val enterInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
    private var exitAnimator: ValueAnimator? = null
    private var enterAnimator: ValueAnimator? = null
    private var crossfadeAnimator: ValueAnimator? = null

    var outgoingAlpha: Float = 1f
        private set
    var incomingAlpha: Float = 0f
        private set
    var incomingTranslationY: Float = 0f
        private set
    var incomingScale: Float = 1f
        private set

    private var enterStarted = false
    private var exitFinished = false

    fun isAnimating(): Boolean =
        listOf(exitAnimator, enterAnimator, crossfadeAnimator).any { it?.isRunning == true }

    fun cancel() {
        exitAnimator?.cancel()
        enterAnimator?.cancel()
        crossfadeAnimator?.cancel()
        exitAnimator = null
        enterAnimator = null
        crossfadeAnimator = null
        enterStarted = false
        exitFinished = false
    }

    fun snapVisible() {
        cancel()
        outgoingAlpha = 0f
        incomingAlpha = 1f
        incomingTranslationY = 0f
        incomingScale = 1f
    }

    fun prepareIncomingHidden() {
        incomingAlpha = 0f
        incomingTranslationY = translationEnterDp * density
        incomingScale = 0.96f
        enterStarted = false
    }

    fun prepareOutgoingVisible() {
        outgoingAlpha = 1f
        exitFinished = false
    }

    fun fadeOutOutgoing(durationMs: Long, onEnd: () -> Unit) {
        exitAnimator?.cancel()
        outgoingAlpha = 1f
        exitFinished = false
        exitAnimator = ValueAnimator.ofFloat(1f, 0f).apply {
            duration = durationMs
            interpolator = enterInterpolator
            addUpdateListener {
                outgoingAlpha = animatedValue as Float
                incomingAlpha = min(incomingAlpha, 1f - outgoingAlpha)
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    outgoingAlpha = 0f
                    exitFinished = true
                    onEnd()
                }
            })
            start()
        }
    }

    fun onWidthMorphProgress(progress: Float) {
        if (progress < CameraPillMorphSpringConfig.WIDTH_REVEAL_PROGRESS) {
            if (!enterStarted) {
                incomingAlpha = 0f
            }
            return
        }
        if (!enterStarted) {
            startEnter(CameraPillMorphSpringConfig.CONTENT_ENTER_DURATION_MS)
        }
    }

    private fun startEnter(durationMs: Long) {
        enterStarted = true
        enterAnimator?.cancel()
        val fromY = translationEnterDp * density
        enterAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = enterInterpolator
            addUpdateListener {
                val t = animatedValue as Float
                incomingAlpha = t
                outgoingAlpha = min(outgoingAlpha, 1f - t)
                incomingTranslationY = fromY * (1f - t)
                incomingScale = 0.96f + 0.04f * t
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    incomingAlpha = 1f
                    outgoingAlpha = 0f
                    incomingTranslationY = 0f
                    incomingScale = 1f
                }
            })
            start()
        }
    }

    fun crossfadeViews(
        outgoing: View,
        incoming: View,
        durationMs: Long,
        onEnd: () -> Unit,
    ) {
        cancel()
        outgoing.isVisible = true
        incoming.isVisible = true
        outgoing.alpha = 1f
        incoming.alpha = 0f
        crossfadeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = enterInterpolator
            addUpdateListener {
                val t = animatedValue as Float
                outgoing.alpha = 1f - t
                incoming.alpha = t
                outgoingAlpha = outgoing.alpha
                incomingAlpha = incoming.alpha
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    outgoing.alpha = 0f
                    outgoing.isVisible = false
                    incoming.alpha = 1f
                    outgoingAlpha = 0f
                    incomingAlpha = 1f
                    onEnd()
                }
            })
            start()
        }
    }

    fun applyToContentContainer(container: View, isIncomingLayer: Boolean) {
        if (isIncomingLayer) {
            container.alpha = incomingAlpha
            container.translationY = incomingTranslationY
            container.scaleX = incomingScale
            container.scaleY = incomingScale
        } else {
            container.alpha = outgoingAlpha
        }
    }

    fun assertMutualAlphaCap(maxCombined: Float = 0.5f): Boolean =
        outgoingAlpha + incomingAlpha <= maxCombined + 0.02f || !enterStarted && outgoingAlpha <= 0.01f

    fun exitComplete(): Boolean = exitFinished
}