/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import dev.octoshrimpy.quik.R

object CameraCutoutDiagnostics {

    fun copyFromOverlay(context: Context, overlay: CameraPillOverlay) {
        copyText(context, overlay.diagnosticText())
    }

    fun copyFromAbout(context: Context) {
        val overlay = findOverlay(context)
        val text = overlay?.diagnosticText() ?: buildWithoutOverlay(context)
        copyText(context, text)
    }

    private fun copyText(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("quickdot-cutout", text))
        Toast.makeText(context, R.string.camera_cutout_diag_copied, Toast.LENGTH_SHORT).show()
    }

    private fun findOverlay(context: Context): CameraPillOverlay? {
        val activity = context as? android.app.Activity ?: return null
        val decor = activity.window?.decorView as? ViewGroup ?: return null
        return decor.findViewById(R.id.cameraPillOverlay)
    }

    private fun buildWithoutOverlay(context: Context): String {
        val activity = context as? android.app.Activity
        val decor = activity?.window?.decorView ?: return "no activity decor"
        val snap = DisplayCutoutSource.snapshot(decor, null, null)
        val (rw, rh) = DisplayCutoutSource.realDisplaySizePx(decor)
        val rot = decor.display?.rotation ?: -1
        val dm = decor.resources.displayMetrics
        return diagnosticHeader(decor, snap) +
            "ringHidden=true (no overlay attached)\n"
    }

    fun diagnosticHeader(decor: View, snap: DisplayCutoutSource.Snapshot): String {
        val (rw, rh) = DisplayCutoutSource.realDisplaySizePx(decor)
        val rot = decor.display?.rotation ?: -1
        val density = decor.resources.displayMetrics.density
        return header(decor, rw, rh, density, rot, snap)
    }

    private fun header(
        decor: View,
        rw: Int,
        rh: Int,
        density: Float,
        rotation: Int,
        snap: DisplayCutoutSource.Snapshot,
    ): String = buildString {
        appendLine("Quickdot camera cutout diagnostic")
        appendLine("MODEL=${Build.MODEL} DEVICE=${Build.DEVICE}")
        appendLine("display=${rw}x${rh} density=$density")
        appendLine("rotation=$rotation")
        appendLine("cutoutSource=${snap.source}")
        appendLine("rootWindowRects=${snap.rootWindowRects}")
        appendLine("overlayInsetsRects=${snap.overlayInsetsRects}")
        appendLine("displayApiRects=${snap.displayApiRects}")
        appendLine("cutoutPathBounds=${snap.cutoutPathBounds}")
        appendLine("statusBarInsetTop=${snap.statusBarInsetTop}")
    }
}