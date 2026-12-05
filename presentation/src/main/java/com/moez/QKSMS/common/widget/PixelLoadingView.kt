/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.common.widget

import android.animation.ValueAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatImageView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.withAlpha

/**
 * Three square marks that brighten in turn, like the message status meters.
 */
class PixelLoadingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    private val dots: List<ImageView>
    private var markColor: Int = 0
    private var frameAnimator: ValueAnimator? = null
    private var frameIndex = 0

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO

        val dotSize = 5.dpToPx(context)
        val gap = 3.dpToPx(context)
        dots = List(3) { index ->
            AppCompatImageView(context).apply {
                layoutParams = LayoutParams(dotSize, dotSize).apply {
                    if (index > 0) marginStart = gap
                }
                setImageResource(R.drawable.pixel_square)
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }.also(::addView)
        }
    }

    fun setMarkColor(color: Int) {
        markColor = color
        applyFrame(frameIndex)
        if (visibility == VISIBLE) start()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView !== this) return
        if (visibility == VISIBLE) start() else stop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (visibility == VISIBLE) start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun start() {
        if (markColor == 0 || visibility != VISIBLE || frameAnimator?.isRunning == true) return
        frameAnimator = ValueAnimator.ofInt(0, 2).apply {
            duration = 900
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            addUpdateListener {
                frameIndex = it.animatedValue as Int
                applyFrame(frameIndex)
            }
            start()
        }
    }

    private fun stop() {
        frameAnimator?.cancel()
        frameAnimator = null
        frameIndex = 0
        if (markColor != 0) applyFrame(0)
    }

    private fun applyFrame(active: Int) {
        if (markColor == 0) return
        val alphas = intArrayOf(0x33, 0x66, 0xFF)
        dots.forEachIndexed { index, dot ->
            val step = (index - active + dots.size) % dots.size
            dot.setTint(markColor.withAlpha(alphas[step]))
        }
    }
}