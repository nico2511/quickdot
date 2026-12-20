/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.databinding.ComposeActivityBinding

/**
 * Visual treatment for the conversation "+" attachment menu (opaque chips, icon-only rotation).
 */
object ComposeAttachMenuChrome {

    private val menuIconIds = intArrayOf(
        R.id.contact,
        R.id.schedule,
        R.id.attachAFileIcon,
        R.id.attachAnAudioMessageIcon,
        R.id.gallery,
        R.id.camera,
    )

    private val menuLabelIds = intArrayOf(
        R.id.contactLabel,
        R.id.scheduleLabel,
        R.id.attachAFileLabel,
        R.id.attachAnAudioMessageLabel,
        R.id.galleryLabel,
        R.id.cameraLabel,
    )

    fun applyTheme(binding: ComposeActivityBinding, onSurface: Int) {
        binding.attach.setBackgroundResource(R.drawable.attach_menu_icon_background_inset)
        binding.attach.backgroundTintList = null
        binding.attach.setTint(onSurface)

        for (id in menuIconIds) {
            val icon = binding.root.findViewById<ImageView>(id)
            icon.setBackgroundResource(R.drawable.attach_menu_icon_background)
            icon.backgroundTintList = null
            icon.rotation = 0f
            icon.alpha = 1f
            icon.setTint(onSurface)
        }
        for (id in menuLabelIds) {
            val label = binding.root.findViewById<TextView>(id)
            label.setBackgroundResource(R.drawable.attach_menu_label_background)
            label.backgroundTintList = null
            label.alpha = 1f
            label.setTextColor(onSurface)
        }
    }

    fun applyOpenState(binding: ComposeActivityBinding, attaching: Boolean, menuElevationPx: Float, shadeElevationPx: Float) {
        binding.attach.rotation = 0f
        val onSurface = binding.attach.imageTintList?.defaultColor
        binding.attach.setImageResource(
            if (attaching) R.drawable.qd_add_rotated_45 else R.drawable.qd_add,
        )
        onSurface?.let(binding.attach::setTint)

        val menuViews = menuIconIds.map { id -> binding.root.findViewById<View>(id) } +
            menuLabelIds.map { id -> binding.root.findViewById<View>(id) } +
            listOf(binding.attach)
        if (attaching) {
            menuViews.forEach { it.elevation = menuElevationPx }
            binding.shadeBackground.elevation = shadeElevationPx
        } else {
            menuViews.forEach { it.elevation = 0f }
        }
    }

    /** Solid fill alpha for Robolectric layout checks (0 = transparent body). */
    fun backgroundFillAlpha(view: View): Int {
        val color = gradientFillColor(view.background ?: return -1) ?: return -1
        return color.ushr(24).and(0xFF)
    }

    private fun gradientFillColor(drawable: Drawable): Int? {
        return when (drawable) {
            is GradientDrawable -> drawable.color?.defaultColor
            is InsetDrawable -> drawable.drawable?.let { gradientFillColor(it) }
            is LayerDrawable -> {
                for (i in 0 until drawable.numberOfLayers) {
                    gradientFillColor(drawable.getDrawable(i))?.let { return it }
                }
                null
            }
            else -> null
        }
    }
}