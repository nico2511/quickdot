/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.RectF
import android.os.Build
import android.util.DisplayMetrics
import android.util.Log
import android.view.View
import android.view.WindowManager
import androidx.core.view.WindowInsetsCompat
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacement
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect

object DisplayCutoutSource {

    private const val TAG = "QuickdotCutout"

    data class Snapshot(
        val rectsUsed: List<CutoutRect>,
        val source: String,
        val rootWindowRects: List<CutoutRect>,
        val overlayInsetsRects: List<CutoutRect>,
        val displayApiRects: List<CutoutRect>,
        val cutoutPathBounds: RectF?,
        val cutoutPathBoundsDomain: CutoutPathBounds?,
        val statusBarInsetTop: Int,
    )

    /** Préfère toujours le cutout du decorView ([View.getRootWindowInsets], coords fenêtre). */
    fun snapshot(
        decorView: View,
        decorInsets: WindowInsetsCompat?,
        overlayInsets: WindowInsetsCompat?,
    ): Snapshot {
        val rootInsets = decorInsets ?: ViewCompatSafe.rootInsets(decorView)
        val rootRects = rootInsets?.displayCutout?.boundingRects
            ?.map { CutoutRect(it.left, it.top, it.right, it.bottom) }
            .orEmpty()

        val overlayRects = overlayInsets?.displayCutout?.boundingRects
            ?.map { CutoutRect(it.left, it.top, it.right, it.bottom) }
            .orEmpty()

        val displayRects = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            decorView.context.display?.cutout?.boundingRects
                ?.map { CutoutRect(it.left, it.top, it.right, it.bottom) }
                .orEmpty()
        } else {
            emptyList()
        }

        val (used, source) = when {
            rootRects.isNotEmpty() -> rootRects to "decorView.rootWindowInsets"
            displayRects.isNotEmpty() -> displayRects to "Display.getCutout"
            overlayRects.isNotEmpty() -> overlayRects to "overlayWindowInsets"
            else -> emptyList<CutoutRect>() to "none"
        }

        val statusTop = rootInsets?.let { insets ->
            CameraPillSystemUi.contentTopInsetPx(
                insets,
                cameraPillEnabled = true,
                visibleTopPx = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top,
            )
        } ?: overlayInsets?.let { insets ->
            CameraPillSystemUi.contentTopInsetPx(
                insets,
                cameraPillEnabled = true,
                visibleTopPx = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top,
            )
        } ?: 0

        return Snapshot(
            rectsUsed = used,
            source = source,
            rootWindowRects = rootRects,
            overlayInsetsRects = overlayRects,
            displayApiRects = displayRects,
            cutoutPathBounds = cutoutPathBoundsRect(rootInsets)
                ?: cutoutPathBoundsRect(overlayInsets),
            cutoutPathBoundsDomain = cutoutPathBounds(rootInsets)
                ?: cutoutPathBounds(overlayInsets),
            statusBarInsetTop = statusTop,
        )
    }

    fun cutoutPathBounds(insets: WindowInsetsCompat?): CutoutPathBounds? {
        val rect = cutoutPathBoundsRect(insets) ?: return null
        return CutoutPathBounds(rect.left, rect.top, rect.right, rect.bottom)
    }

    private fun cutoutPathBoundsRect(insets: WindowInsetsCompat?): RectF? {
        if (insets == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val platform = insets.toWindowInsets() ?: return null
        val cutout = platform.displayCutout ?: return null
        val path = cutout.cutoutPath ?: return null
        val bounds = RectF()
        path.computeBounds(bounds, true)
        if (bounds.width() <= 0f || bounds.height() <= 0f) return null
        return bounds
    }

    fun realDisplaySizePx(decorView: View): Pair<Int, Int> {
        val dm = DisplayMetrics()
        val wm = decorView.context.getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            return bounds.width() to bounds.height()
        }
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(dm)
        return dm.widthPixels to dm.heightPixels
    }

    fun logCutoutAndPlacement(
        snapshot: Snapshot,
        overlayOriginX: Int,
        overlayOriginY: Int,
        overlayWidth: Int,
        placement: CameraCutoutPlacement,
    ) {
        Log.d(
            TAG,
            "source=${snapshot.source} cutoutUsed=${snapshot.rectsUsed} root=${snapshot.rootWindowRects} " +
                "overlayInsets=${snapshot.overlayInsetsRects} display=${snapshot.displayApiRects} " +
                "pathBounds=${snapshot.cutoutPathBounds} statusBar=${snapshot.statusBarInsetTop} " +
                "overlayOrigin=($overlayOriginX,$overlayOriginY) overlayWidth=$overlayWidth " +
                "showRing=${placement.showRing} ringOverlay=(${placement.centerXInOverlay},${placement.centerYInOverlay}) " +
                "diameter=${placement.ringDiameterPx}",
        )
    }
}

private object ViewCompatSafe {
    fun rootInsets(view: View): WindowInsetsCompat? {
        val root = view.rootView ?: return null
        return androidx.core.view.ViewCompat.getRootWindowInsets(root)
    }
}