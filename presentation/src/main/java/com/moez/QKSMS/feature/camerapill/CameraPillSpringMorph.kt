/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.FloatPropertyCompat
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import kotlin.math.abs
import kotlin.math.roundToInt

internal class CameraPillSpringMorph(
    private val hostView: View,
    private val onUpdate: (IslandFrame, Float) -> Unit,
    private val onEnd: (IslandFrame) -> Unit,
) {
    private var left = 0f
    private var top = 0f
    private var width = 1f
    private var height = 1f
    private var radius = 0f
    private var scaleY = 1f

    private var morphStartWidth = 1f
    private var morphTargetWidth = 1f
    private var profile: CameraPillMorphSpringConfig.Profile = CameraPillMorphSpringConfig.Profile.OPEN

    private val widthAnim = springChannel("width") { width = it; emit() }
    private val heightAnim = springChannel("height") { height = it; emit() }
    private val leftAnim = springChannel("left") { left = it; emit() }
    private val topAnim = springChannel("top") { top = it; emit() }
    private val radiusAnim = springChannel("radius") { radius = it; emit() }
    private val scaleYAnim = springChannel("scaleY") { scaleY = it; emit() }

    private val frameSprings = listOf(widthAnim, heightAnim, leftAnim, topAnim, radiusAnim)
    private val springs = frameSprings + scaleYAnim

    fun cancel() {
        springs.forEach { it.cancel() }
    }

    fun isRunning(): Boolean = springs.any { it.isRunning }

    fun snapTo(frame: IslandFrame) {
        cancel()
        setFrame(frame)
        morphStartWidth = frame.width.toFloat()
        morphTargetWidth = morphStartWidth
        scaleY = 1f
        emit()
    }

    fun animateTo(
        from: IslandFrame,
        to: IslandFrame,
        profile: CameraPillMorphSpringConfig.Profile,
        expand: Boolean,
        slow: Boolean,
        animatorScaleZero: Boolean,
    ) {
        cancel()
        this.profile = profile
        setFrame(from)
        morphStartWidth = from.width.toFloat()
        morphTargetWidth = to.width.toFloat()
        scaleY = if (expand && profile != CameraPillMorphSpringConfig.Profile.CLOSE) {
            CameraPillMorphSpringConfig.SCALE_Y_START
        } else {
            1f
        }
        emit()
        if (animatorScaleZero) {
            snapTo(to)
            onEnd(to)
            return
        }
        configureSprings(profile, slow)
        startFromCurrent(to, expand)
        widthAnim.addEndListener(endListener)
    }

    fun retarget(to: IslandFrame, profile: CameraPillMorphSpringConfig.Profile, expand: Boolean, slow: Boolean) {
        this.profile = profile
        morphTargetWidth = to.width.toFloat()
        configureSprings(profile, slow)
        startFromCurrent(to, expand)
    }

    internal fun doAnimationFrame(frameTimeNanos: Long) {
        springs.filter { it.isRunning }.forEach { it.doAnimationFrame(frameTimeNanos) }
    }

    fun widthMorphProgress(): Float {
        val span = morphTargetWidth - morphStartWidth
        if (abs(span) < 0.5f) return 1f
        return ((width - morphStartWidth) / span).coerceIn(0f, 1f)
    }

    internal fun stiffnessForTest(): Float = frameSprings.first().spring.stiffness

    internal fun dampingRatioForTest(): Float = frameSprings.first().spring.dampingRatio

    internal fun profileForTest(): CameraPillMorphSpringConfig.Profile = profile

    internal fun setProfileForTest(value: CameraPillMorphSpringConfig.Profile) {
        profile = value
    }

    private val endListener = DynamicAnimation.OnAnimationEndListener { animation, canceled, _, _ ->
        if (canceled) return@OnAnimationEndListener
        if (springs.any { it !== animation && it.isRunning }) return@OnAnimationEndListener
        onEnd(currentFrame())
    }

    private fun startFromCurrent(to: IslandFrame, expand: Boolean) {
        leftAnim.setStartValue(left)
        topAnim.setStartValue(top)
        widthAnim.setStartValue(width)
        heightAnim.setStartValue(height)
        radiusAnim.setStartValue(radius)
        scaleYAnim.setStartValue(scaleY)
        leftAnim.animateToFinalPosition(to.left.toFloat())
        topAnim.animateToFinalPosition(to.top.toFloat())
        widthAnim.animateToFinalPosition(to.width.toFloat())
        heightAnim.animateToFinalPosition(to.height.toFloat())
        radiusAnim.animateToFinalPosition(to.cornerRadiusPx)
        scaleYAnim.animateToFinalPosition(1f)
    }

    private fun configureSprings(profile: CameraPillMorphSpringConfig.Profile, slow: Boolean) {
        val stiffness = CameraPillMorphSpringConfig.stiffness(profile, slow)
        val damping = CameraPillMorphSpringConfig.dampingRatio(profile)
        frameSprings.forEach {
            it.spring.stiffness = stiffness
            it.spring.dampingRatio = damping
        }
        scaleYAnim.spring.stiffness = stiffness
        scaleYAnim.spring.dampingRatio = damping
    }

    private fun setFrame(frame: IslandFrame) {
        left = frame.left.toFloat()
        top = frame.top.toFloat()
        width = frame.width.toFloat()
        height = frame.height.toFloat()
        radius = frame.cornerRadiusPx
    }

    private fun currentFrame(): IslandFrame = IslandFrame(
        left = left.roundToInt(),
        top = top.roundToInt(),
        width = width.roundToInt().coerceAtLeast(1),
        height = height.roundToInt().coerceAtLeast(1),
        cornerRadiusPx = radius,
    )

    private fun emit() {
        onUpdate(currentFrame(), scaleY)
    }

    private fun springChannel(
        name: String,
        setter: (Float) -> Unit,
    ): SpringAnimation {
        return SpringAnimation(hostView, object : FloatPropertyCompat<View>(name) {
            override fun getValue(obj: View?): Float = when (name) {
                "width" -> width
                "height" -> height
                "left" -> left
                "top" -> top
                "radius" -> radius
                "scaleY" -> scaleY
                else -> 0f
            }

            override fun setValue(obj: View?, value: Float) {
                setter(value)
            }
        }).apply {
            spring = SpringForce().apply {
                dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
                stiffness = CameraPillMorphSpringConfig.OPEN_STIFFNESS
            }
            minimumVisibleChange = 0.5f
        }
    }
}