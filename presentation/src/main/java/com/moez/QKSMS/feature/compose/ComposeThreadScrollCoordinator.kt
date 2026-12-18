/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Jump-to-bottom control and new-message hint while the user reads older thread history.
 */
class ComposeThreadScrollCoordinator(
    private val messageList: RecyclerView,
    private val jumpToBottom: View,
    private val newMessageDot: View,
    private val adapter: RecyclerView.Adapter<*>,
) {

    private var pendingNewMessages = false
    private var previousItemCount = 0

    fun attach() {
        previousItemCount = adapter.itemCount
        jumpToBottom.visibility = View.GONE
        newMessageDot.visibility = View.GONE

        jumpToBottom.setOnClickListener {
            ThreadEndScrollPolicy.scrollToEnd(messageList, smooth = true)
            pendingNewMessages = false
            updateNewMessageDot()
            messageList.post { updateJumpVisibility() }
        }

        messageList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                updateJumpVisibility()
            }
        })

        adapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
                onDataSetPossiblyGrew()
            }

            override fun onChanged() {
                onDataSetPossiblyGrew()
            }

            private fun onDataSetPossiblyGrew() {
                val lm = messageList.layoutManager as? LinearLayoutManager ?: return
                val count = adapter.itemCount
                val grew = count > previousItemCount
                previousItemCount = count
                messageList.post {
                    if (grew && !ThreadEndScrollPolicy.isPinnedToEnd(lm, count)) {
                        pendingNewMessages = true
                        updateNewMessageDot()
                    }
                    updateJumpVisibility()
                }
            }
        })
    }

    private fun updateJumpVisibility() {
        val lm = messageList.layoutManager as? LinearLayoutManager ?: return
        val count = adapter.itemCount
        val show = ThreadEndScrollPolicy.shouldShowJumpToBottom(lm, count)
        jumpToBottom.visibility = if (show) View.VISIBLE else View.GONE
        if (!show || ThreadEndScrollPolicy.isPinnedToEnd(lm, count)) {
            if (ThreadEndScrollPolicy.isPinnedToEnd(lm, count)) {
                pendingNewMessages = false
            }
            updateNewMessageDot()
        } else {
            updateNewMessageDot()
        }
    }

    private fun updateNewMessageDot() {
        val visible = pendingNewMessages && jumpToBottom.visibility == View.VISIBLE
        newMessageDot.visibility = if (visible) View.VISIBLE else View.GONE
    }
}