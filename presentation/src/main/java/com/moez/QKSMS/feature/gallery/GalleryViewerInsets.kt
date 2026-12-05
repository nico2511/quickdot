/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.gallery

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import dev.octoshrimpy.quik.databinding.GalleryActivityBinding

object GalleryViewerInsets {

    fun applyMediaPadding(binding: GalleryActivityBinding) {
        val toolbarHeight = binding.toolbar.layoutParams.height
            .takeIf { it > 0 }
            ?: (56 * binding.root.resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.pager) { view, insets ->
            val topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.updatePadding(top = topInset + toolbarHeight)
            insets
        }
        ViewCompat.requestApplyInsets(binding.pager)
    }

    data class LayoutMetrics(
        val statusBarInsetPx: Int,
        val toolbarTopPx: Int,
        val pagerPaddingTopPx: Int,
        val firstImageTopPx: Int?,
    )

    fun measure(binding: GalleryActivityBinding, imageInPager: View?): LayoutMetrics {
        val pager = binding.pager
        val inset = pager.paddingTop - binding.toolbar.height
        return LayoutMetrics(
            statusBarInsetPx = inset.coerceAtLeast(0),
            toolbarTopPx = binding.toolbar.top,
            pagerPaddingTopPx = pager.paddingTop,
            firstImageTopPx = imageInPager?.top,
        )
    }
}