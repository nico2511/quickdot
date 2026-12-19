/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.max

/**
 * Plein écran (barre d'état masquée) pour l'île caméra, sans toucher aux transitions de phase.
 * Préserve l'inset haut du contenu via [getInsetsIgnoringVisibility].
 */
object CameraPillSystemUi {

    fun sync(window: Window, cameraPillEnabled: Boolean) {
        if (cameraPillEnabled) {
            applyDisplayCutoutMode(window)
            hideStatusBars(window)
        } else {
            showStatusBars(window)
        }
    }

    fun sync(activity: AppCompatActivity, cameraPillEnabled: Boolean) {
        sync(activity.window, cameraPillEnabled)
        installContentInsetListener(activity, cameraPillEnabled)
        ViewCompat.requestApplyInsets(activity.findViewById(android.R.id.content) ?: activity.window.decorView)
    }

    fun applyDisplayCutoutMode(window: Window) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val attrs = window.attributes
        if (attrs.layoutInDisplayCutoutMode == mode) return
        window.attributes = attrs.apply { layoutInDisplayCutoutMode = mode }
    }

    fun hideStatusBars(window: Window) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView) ?: return
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    fun showStatusBars(window: Window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView) ?: return
        controller.show(WindowInsetsCompat.Type.statusBars())
    }

    fun installContentInsetListener(activity: AppCompatActivity, cameraPillEnabled: Boolean) {
        val content = activity.findViewById<View>(android.R.id.content) ?: return
        installContentInsetListener(content, cameraPillEnabled)
    }

    fun installContentInsetListener(content: View, cameraPillEnabled: Boolean) {
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val types = WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime()
            val visible = insets.getInsets(types)
            val top = contentTopInsetPx(insets, cameraPillEnabled, visible.top)
            view.setPadding(visible.left, top, visible.right, visible.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    fun contentTopInsetPx(
        insets: WindowInsetsCompat,
        cameraPillEnabled: Boolean,
        visibleTopPx: Int = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime(),
        ).top,
    ): Int {
        if (!cameraPillEnabled) return visibleTopPx
        val statusIgnored = insets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars()).top
        val cutoutTop = insets.getInsets(WindowInsetsCompat.Type.displayCutout()).top
        return max(visibleTopPx, max(statusIgnored, cutoutTop))
    }
}