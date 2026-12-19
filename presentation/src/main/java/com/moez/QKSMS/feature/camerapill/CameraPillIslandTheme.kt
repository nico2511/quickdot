/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.databinding.CameraPillOverlayBinding
import dev.octoshrimpy.quik.util.WCAG_ACCENT_SURFACE_MIN_RATIO
import dev.octoshrimpy.quik.util.accentContrastRatio
import dev.octoshrimpy.quik.util.accentTextOnSurface
import dev.octoshrimpy.quik.util.textColorOnAccent

/** Typography and island surface colours for the camera pill. */
object CameraPillIslandTheme {

    const val PAPER_ON_INK_ARGB: Int = 0xFFF7F6F2.toInt()
    const val SECONDARY_ON_INK_ARGB: Int = 0xB3FFFFFF.toInt()
    const val MIN_BODY_CONTRAST_ON_INK = 4.5

    fun paperOnInk(): Int = PAPER_ON_INK_ARGB

    fun secondaryOnInk(): Int = SECONDARY_ON_INK_ARGB

    fun resolveAccentArgb(colors: Colors, threadId: Long): Int {
        return if (threadId != 0L) {
            colors.accentForThread(threadId)
        } else {
            colors.theme().theme
        }
    }

    fun islandSurfaceArgb(colors: Colors): Int =
        CameraPillIslandGeometry.inkColor(colors.accentNight())

    private fun islandSurfaceRgb(colors: Colors): Int = islandSurfaceArgb(colors) and 0xFFFFFF

    /** Accent ink on the island (OTP, dot, avatar ring). */
    fun accentOnInk(colors: Colors, threadId: Long): Int {
        val accent = resolveAccentArgb(colors, threadId)
        val surfaceRgb = islandSurfaceRgb(colors)
        return if (accentContrastRatio(accent and 0xFFFFFF, surfaceRgb) >= WCAG_ACCENT_SURFACE_MIN_RATIO) {
            accent
        } else {
            Color.WHITE
        }
    }

    fun accentTextOnInk(colors: Colors, threadId: Long): Int {
        val accent = resolveAccentArgb(colors, threadId)
        return accentTextOnSurface(
            accent,
            islandSurfaceRgb(colors),
            MIN_BODY_CONTRAST_ON_INK,
        )
    }

    fun apply(
        binding: CameraPillOverlayBinding,
        colors: Colors,
        fonts: FontProvider,
        threadId: Long,
    ) {
        val paper = paperOnInk()
        val secondary = secondaryOnInk()
        val accentInk = accentTextOnInk(colors, threadId)
        val accentFill = accentOnInk(colors, threadId)
        val onAccent = textColorOnAccent(accentFill)

        listOf(
            binding.cameraPillInitials,
            binding.cameraPillFirstName,
            binding.cameraPillExpandAvatarInitials,
            binding.cameraPillExpandName,
            binding.cameraPillExpandPreview,
            binding.cameraPillOtpTapHint,
            binding.cameraPillStatusLabel,
            binding.cameraPillOtpCopiedLabel,
            binding.cameraPillCardAvatarInitials,
            binding.cameraPillCardName,
            binding.cameraPillPreview,
            binding.cameraPillReply,
        ).forEach { tv ->
            when (tv.id) {
                binding.cameraPillExpandPreview.id,
                binding.cameraPillPreview.id,
                binding.cameraPillOtpTapHint.id,
                -> tv.setTextColor(secondary)
                else -> tv.setTextColor(paper)
            }
        }

        binding.cameraPillOtpCode.apply {
            setTextColor(accentInk)
            typeface = fonts.display
            fontFeatureSettings = "tnum"
        }

        binding.cameraPillFirstName.typeface = fonts.body
        binding.cameraPillExpandName.typeface = fonts.body
        binding.cameraPillCardName.typeface = fonts.body
        binding.cameraPillStatusLabel.typeface = fonts.body
        binding.cameraPillExpandPreview.typeface = fonts.body
        binding.cameraPillPreview.typeface = fonts.body
        binding.cameraPillOtpTapHint.typeface = fonts.body
        binding.cameraPillReply.typeface = fonts.body

        binding.cameraPillStatusClock.apply {
            typeface = fonts.display
            fontFeatureSettings = "tnum"
        }

        listOf(
            binding.cameraPillInitials,
            binding.cameraPillExpandAvatarInitials,
            binding.cameraPillCardAvatarInitials,
        ).forEach { it.typeface = fonts.displayBold }

        listOf(
            binding.cameraPillCompactAvatar,
            binding.cameraPillExpandAvatar,
            binding.cameraPillCardAvatar,
        ).forEach { frame -> tintAvatarCircle(frame, accentFill, onAccent) }

        tintDot(binding.cameraPillDot, accentFill)

        val iconTint = paper
        binding.cameraPillSendingIcon.setColorFilter(iconTint)
        binding.cameraPillSentCheck.setColorFilter(iconTint)
        binding.cameraPillSendFailedIcon.setColorFilter(iconTint)
        binding.cameraPillOtpCopiedIcon.setColorFilter(iconTint)

        binding.cameraPillReply.background = replyPillBackground()
    }

    private fun tintAvatarCircle(frame: View, accentFill: Int, initialsColor: Int) {
        val circle = frame.background as? GradientDrawable ?: return
        circle.mutate()
        circle.setColor(accentFill)
        val group = frame as? ViewGroup ?: return
        if (group.childCount > 0) {
            (group.getChildAt(0) as? TextView)?.setTextColor(initialsColor)
        }
    }

    private fun tintDot(dot: View, accentFill: Int) {
        val shape = dot.background as? GradientDrawable ?: return
        shape.mutate()
        shape.setColor(accentFill)
    }

    private fun replyPillBackground(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(0xFF2A2A2A.toInt())
            cornerRadius = 999f
        }
    }
}