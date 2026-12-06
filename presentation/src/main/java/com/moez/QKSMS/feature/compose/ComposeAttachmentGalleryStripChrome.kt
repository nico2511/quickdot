/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import timber.log.Timber

object ComposeAttachmentGalleryStripChrome {

    private const val VISIBILITY_LOG_TAG = ConversationAttachmentGallery.GalleryIndexLog.TAG

    fun setStripShown(
        strip: ConversationAttachmentGalleryStripBinding,
        shown: Boolean,
        step: String,
    ) {
        if (shown) {
            strip.galleryStripLabel.visibility = View.VISIBLE
            strip.galleryRule.visibility = View.VISIBLE
            strip.root.apply {
                visibility = View.VISIBLE
                minimumHeight = 0
                layoutParams = layoutParams?.apply {
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    if (this is ConstraintLayout.LayoutParams) {
                        topMargin = 0
                        bottomMargin = 0
                    }
                }
            }
        } else {
            strip.galleryCapsuleRow.removeAllViews()
            strip.galleryRule.visibility = View.GONE
            strip.galleryStripLabel.visibility = View.GONE
            strip.root.apply {
                visibility = View.GONE
                minimumHeight = 0
                setPadding(0, 0, 0, 0)
                layoutParams = layoutParams?.apply {
                    height = 0
                    if (this is ConstraintLayout.LayoutParams) {
                        topMargin = 0
                        bottomMargin = 0
                    }
                }
            }
        }
        val root = strip.root
        val parent = root.parent as? View
        Timber.tag(VISIBILITY_LOG_TAG).i(
            "gallery_visibility step=$step shown=$shown stripVis=${root.visibility} h=${root.height} " +
                "capsules=${strip.galleryCapsuleRow.childCount} " +
                "parent=${parent?.javaClass?.simpleName} parentVis=${parent?.visibility}",
        )
    }

    fun applyMessageListTop(
        content: ConstraintLayout,
        showGalleryStrip: Boolean,
        showSendAsGroupBar: Boolean,
    ) {
        val anchor = when {
            showSendAsGroupBar -> R.id.sendAsGroupBackground
            showGalleryStrip -> R.id.conversationAttachmentGallery
            else -> R.id.toolbar
        }
        ConstraintSet().apply {
            clone(content)
            connect(R.id.messageList, ConstraintSet.TOP, anchor, ConstraintSet.BOTTOM, 0)
            connect(R.id.messagesEmpty, ConstraintSet.TOP, anchor, ConstraintSet.BOTTOM, 0)
            applyTo(content)
        }
    }
}