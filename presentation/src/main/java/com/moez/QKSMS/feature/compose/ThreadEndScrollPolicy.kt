/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** Scroll pinning for the compose thread ([stackFromEnd] lists). */
object ThreadEndScrollPolicy {

    const val PIN_TOLERANCE = 1

    fun isPinnedToEnd(
        layoutManager: LinearLayoutManager?,
        itemCount: Int,
        tolerance: Int = PIN_TOLERANCE,
    ): Boolean {
        if (layoutManager == null || itemCount <= 0) return true
        val lastVisible = layoutManager.findLastVisibleItemPosition()
        if (lastVisible == RecyclerView.NO_POSITION) return true
        return lastVisible >= itemCount - 1 - tolerance
    }

    /** True when the user has scrolled up by roughly one screen from the latest messages. */
    fun shouldShowJumpToBottom(layoutManager: LinearLayoutManager, itemCount: Int): Boolean {
        if (itemCount <= 0) return false
        val lastVisible = layoutManager.findLastVisibleItemPosition()
        val firstVisible = layoutManager.findFirstVisibleItemPosition()
        if (lastVisible == RecyclerView.NO_POSITION || firstVisible == RecyclerView.NO_POSITION) {
            return false
        }
        val screenSpan = (lastVisible - firstVisible).coerceAtLeast(1)
        return lastVisible < itemCount - 1 - screenSpan
    }

    fun scrollToEnd(recyclerView: RecyclerView, smooth: Boolean = false) {
        val count = recyclerView.adapter?.itemCount ?: return
        if (count <= 0) return
        val target = count - 1
        if (smooth) recyclerView.smoothScrollToPosition(target)
        else recyclerView.scrollToPosition(target)
    }
}