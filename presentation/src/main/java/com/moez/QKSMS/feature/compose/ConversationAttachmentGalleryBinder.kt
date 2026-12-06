/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.moez.QKSMS.contentproviders.MmsPartProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.util.GlideApp
import javax.inject.Inject

class ConversationAttachmentGalleryBinder @Inject constructor(
    private val context: Context,
) {

    fun bind(
        strip: ConversationAttachmentGalleryStripBinding,
        items: List<ConversationAttachmentGallery.Item>,
        onItemClick: (ConversationAttachmentGallery.Item) -> Unit,
    ) {
        if (items.isEmpty()) {
            return
        }
        val cellContext = strip.root.context
        strip.galleryStripLabel.setText(R.string.compose_gallery_label)
        strip.galleryRule.setVisible(true)
        strip.galleryCapsuleRow.removeAllViews()
        val inflater = LayoutInflater.from(cellContext)
        val partUriResolver = MmsPartProvider()
        val iconTint = cellContext.resolveThemeColor(android.R.attr.textColorSecondary)
        for (item in items) {
            val cell = inflater.inflate(R.layout.conversation_attachment_gallery_item, strip.galleryCapsuleRow, false)
            val thumb = cell.findViewById<ImageView>(R.id.galleryThumb)
            val icon = cell.findViewById<ImageView>(R.id.galleryKindIcon)
            val fallbackContent = cell.findViewById<LinearLayout>(R.id.galleryFallbackContent)
            val fallbackIcon = cell.findViewById<ImageView>(R.id.galleryFallbackIcon)
            val fileLabel = cell.findViewById<TextView>(R.id.galleryFileLabel)
            when (item.kind) {
                ConversationAttachmentGallery.ThumbKind.IMAGE,
                ConversationAttachmentGallery.ThumbKind.VIDEO,
                -> {
                    fallbackContent.isVisible = false
                    thumb.isVisible = true
                    icon.isVisible = item.kind == ConversationAttachmentGallery.ThumbKind.VIDEO
                    if (item.kind == ConversationAttachmentGallery.ThumbKind.VIDEO) {
                        icon.setImageResource(R.drawable.qd_play)
                        icon.setTint(iconTint)
                    }
                    thumb.setImageDrawable(null)
                    val loadUri = item.partId?.takeIf { it > 0L }?.let { partId ->
                        partUriResolver.getUriForMmsPartId(
                            cellContext,
                            partId,
                            item.partName ?: "maquette.jpg",
                        )
                    } ?: item.thumbUri?.let(Uri::parse)
                    if (loadUri != null) {
                        GlideApp.with(cellContext).load(loadUri).centerCrop().into(thumb)
                    }
                }
                ConversationAttachmentGallery.ThumbKind.AUDIO -> bindIconCell(
                    thumb, icon, fallbackContent, fallbackIcon, fileLabel, iconTint,
                    R.drawable.qd_volume, item.label,
                )
                ConversationAttachmentGallery.ThumbKind.VCARD -> bindIconCell(
                    thumb, icon, fallbackContent, fallbackIcon, fileLabel, iconTint,
                    R.drawable.qd_person, shortFallbackLabel(item.label),
                )
                ConversationAttachmentGallery.ThumbKind.FILE -> bindIconCell(
                    thumb, icon, fallbackContent, fallbackIcon, fileLabel, iconTint,
                    R.drawable.qd_folder, shortFallbackLabel(item.label),
                )
            }
            cell.setOnClickListener { onItemClick(item) }
            strip.galleryCapsuleRow.addView(cell)
        }
    }

    private fun shortFallbackLabel(label: String): String {
        val trimmed = label.trim()
        if (trimmed.length <= 6) return trimmed
        return trimmed.take(5) + "…"
    }

    private fun bindIconCell(
        thumb: ImageView,
        icon: ImageView,
        fallbackContent: View,
        fallbackIcon: ImageView,
        fileLabel: TextView,
        iconTint: Int,
        iconRes: Int,
        label: String,
    ) {
        thumb.isVisible = true
        thumb.setImageDrawable(null)
        icon.isVisible = false
        fallbackContent.isVisible = true
        fallbackIcon.setImageResource(iconRes)
        fallbackIcon.setTint(iconTint)
        fileLabel.isVisible = label.isNotEmpty()
        fileLabel.text = label
    }
}