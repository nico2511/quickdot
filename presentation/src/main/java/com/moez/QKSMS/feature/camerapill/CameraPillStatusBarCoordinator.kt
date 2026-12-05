/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.octoshrimpy.quik.common.util.EdgeToEdge

internal class CameraPillStatusBarCoordinator(
    private val activity: AppCompatActivity,
) : CameraPillStatusBarHost {

    private val insetsController: WindowInsetsControllerCompat =
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)

    private var islandActive = false
    private var pendingShowAfterCollapse = false
    private var pinnedInsetTop = 0

    @Volatile
    internal var hideInvocations = 0

    @Volatile
    internal var showInvocations = 0

    internal fun resetInvocationCountsForTest() {
        hideInvocations = 0
        showInvocations = 0
    }

  internal fun statusBarsHiddenForTest(): Boolean = islandActive

    override fun onIslandActive() {
        if (islandActive) return
        islandActive = true
        pendingShowAfterCollapse = false
        val decor = activity.window.decorView
        val live = ViewCompat.getRootWindowInsets(decor)
            ?.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout())
            ?.top ?: pinnedInsetTop
        pinnedInsetTop = live.coerceAtLeast(0)
        EdgeToEdge.setStatusBarInsetOverride(activity, pinnedInsetTop)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.statusBars())
        hideInvocations++
    }

    override fun onIslandIdle(immediate: Boolean) {
        if (!islandActive) {
            pendingShowAfterCollapse = false
            return
        }
        if (immediate) {
            showStatusBarsNow()
        } else {
            pendingShowAfterCollapse = true
        }
    }

    override fun onCollapseAnimationFinished() {
        if (pendingShowAfterCollapse) {
            showStatusBarsNow()
        }
    }

    override fun forceShowForLifecycle() {
        pendingShowAfterCollapse = false
        if (islandActive || pinnedInsetTop > 0) {
            showStatusBarsNow()
        }
    }

    private fun showStatusBarsNow() {
        val wasHiding = islandActive || pinnedInsetTop > 0
        islandActive = false
        pendingShowAfterCollapse = false
        EdgeToEdge.setStatusBarInsetOverride(activity, null)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        pinnedInsetTop = 0
        if (wasHiding) {
            showInvocations++
        }
    }
}