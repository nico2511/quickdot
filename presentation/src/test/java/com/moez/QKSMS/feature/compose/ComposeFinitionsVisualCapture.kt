/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ComposeActivityBinding
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import java.io.File
import java.io.FileOutputStream

/** Renders compose UI slices to PNG for PR evidence (not committed to the repo). */
object ComposeFinitionsVisualCapture {

    fun captureAll(activity: Activity, outputDir: File) {
        outputDir.mkdirs()
        captureAttachMenuGalleryLabel(activity, File(outputDir, "01-menu-galerie.png"))
        captureGalleryStrip(activity, File(outputDir, "02-bande-galerie.png"))
        captureAttachmentPreview(activity, File(outputDir, "03-apercu-pj.png"))
    }

    fun captureAttachMenuGalleryLabel(activity: Activity, out: File) {
        val root =
            LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
                as ConstraintLayout
        val binding = ComposeActivityBinding.bind(root)
        val onSurface = Color.WHITE
        ComposeAttachMenuChrome.applyTheme(binding, onSurface)
        ComposeAttachMenuChrome.applyOpenState(binding, attaching = true, 24f, 8f)
        val ids = intArrayOf(R.id.gallery, R.id.galleryLabel, R.id.contact, R.id.contactLabel)
        val slice = View(activity)
        slice.layout(0, 0, 320, 400)
        slice.measure(
            View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
        )
        slice.layout(0, 0, 320, 400)
        val host = ConstraintLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            layoutParams = ConstraintLayout.LayoutParams(320, 400)
        }
        for (id in ids) {
            val v = binding.root.findViewById<View>(id)
            (v.parent as? android.view.ViewGroup)?.removeView(v)
            host.addView(v)
            when (id) {
                R.id.gallery, R.id.contact -> v.translationY = if (id == R.id.contact) 0f else 64f
                R.id.galleryLabel, R.id.contactLabel ->
                    v.translationY = if (id == R.id.contactLabel) 0f else 64f
            }
        }
        host.measure(
            View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
        )
        host.layout(0, 0, 320, 400)
        writeBitmap(host, out)
    }

    fun captureGalleryStrip(activity: Activity, out: File) {
        val root =
            LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
                as ConstraintLayout
        val strip =
            ConversationAttachmentGalleryStripBinding.bind(
                root.findViewById(R.id.conversationAttachmentGallery),
            )
        val items = listOf(
            ConversationAttachmentGallery.Item(
                1L, 10L, ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", 0L, null,
            ),
            ConversationAttachmentGallery.Item(
                2L, 20L, ConversationAttachmentGallery.ThumbKind.VCARD,
                "carte", 0L, null,
            ),
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
        ComposeAttachmentGalleryStripChrome.setStripShown(strip, shown = true, step = "visual_capture")
        val width = View.MeasureSpec.makeMeasureSpec(412, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        strip.root.measure(width, height)
        strip.root.layout(0, 0, strip.root.measuredWidth, strip.root.measuredHeight)
        writeBitmap(strip.root, out)
    }

    fun captureAttachmentPreview(activity: Activity, out: File) {
        val item =
            LayoutInflater.from(activity).inflate(R.layout.attachment_file_list_item, null, false)
        item.findViewById<ImageView>(R.id.thumbnail).setImageResource(R.drawable.gallery_thumb_placeholder)
        val width = View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY)
        item.measure(width, height)
        item.layout(0, 0, item.measuredWidth, item.measuredHeight)
        val host = android.widget.FrameLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#121212"))
            addView(item)
        }
        host.measure(width, height)
        host.layout(0, 0, host.measuredWidth, host.measuredHeight)
        writeBitmap(host, out)
    }

    private fun writeBitmap(view: View, out: File) {
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}