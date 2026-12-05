/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.util

import android.app.Activity
import android.view.View
import androidx.core.view.ViewCompat
import dev.octoshrimpy.quik.R

object EdgeToEdge {

    /** Garde le padding barre d'état figé pendant que l'île masque les status bars. */
    fun setStatusBarInsetOverride(activity: Activity, insetTopPx: Int?) {
        activity.window.decorView.setTag(R.id.qd_status_bar_inset_override_px, insetTopPx)
        activity.findViewById<View>(R.id.toolbar)?.let { ViewCompat.requestApplyInsets(it) }
    }

    fun statusBarInsetOverridePx(activity: Activity): Int? =
        activity.window.decorView.getTag(R.id.qd_status_bar_inset_override_px) as? Int
}