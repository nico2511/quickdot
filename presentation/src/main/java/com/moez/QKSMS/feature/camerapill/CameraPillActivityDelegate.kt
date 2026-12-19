/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.uber.autodispose.android.lifecycle.AndroidLifecycleScopeProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.util.Preferences
import javax.inject.Inject

/**
 * Pastille dans le [android.view.Window.getDecorView] (plein écran), alignée sur le cutout écran.
 */
class CameraPillActivityDelegate @Inject constructor(
    private val prefs: Preferences,
    private val bridge: CameraPillBridge,
    private val navigator: Navigator,
    private val calibrationPreferences: CameraPillCalibrationPreferences,
    private val colors: Colors,
    private val fontProvider: FontProvider,
) {

    private var overlay: CameraPillOverlay? = null

    fun attachIfEnabled(activity: AppCompatActivity) {
        syncSystemUi(activity)
        if (!prefs.cameraPillEnabled.get()) return
        attach(activity)
    }

    fun syncSystemUi(activity: AppCompatActivity) {
        CameraPillSystemUi.sync(activity, prefs.cameraPillEnabled.get())
    }

    /** Masque la pastille pour ne pas capter les appuis (ex. tiroir navigation ouvert). */
    fun setHostObscured(obscured: Boolean) {
        overlay?.visibility = if (obscured) View.GONE else View.VISIBLE
    }

    internal fun overlayForTest(): CameraPillOverlay? = overlay

    private fun attach(activity: AppCompatActivity) {
        val decor = activity.window.decorView as ViewGroup
        decor.findViewWithTag<ViewGroup>(TAG_OVERLAY)?.let { decor.removeView(it) }

        val overlayElevationPx = 16f * activity.resources.displayMetrics.density
        val pill = CameraPillOverlay(activity).apply {
            calibrationPreferences = calibrationPreferences
            id = R.id.cameraPillOverlay
            tag = TAG_OVERLAY
            isClickable = false
            isFocusable = false
            clipChildren = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            elevation = overlayElevationPx
            translationZ = overlayElevationPx
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        decor.addView(pill)
        pill.bindIslandTheme(colors, fontProvider)
        overlay = pill

        val scope = AndroidLifecycleScopeProvider.from(activity, Lifecycle.Event.ON_DESTROY)
        pill.bind(
            bridge = bridge,
            scopeProvider = scope,
            onOpenThread = { threadId -> navigator.showConversation(threadId) },
            onReply = { threadId -> navigator.showConversation(threadId) },
            onOtpCopied = { _ -> },
            onContentPadding = { /* overlay only; no content padding */ },
        )
        activity.lifecycle.addObserver(
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_DESTROY -> {
                        pill.unbind()
                        decor.removeView(pill)
                        overlay = null
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        syncSystemUi(activity)
                        pill.requestPlacementUpdate()
                    }
                    else -> Unit
                }
            },
        )
    }

    private companion object {
        const val TAG_OVERLAY = "quickdot_camera_pill_overlay"
    }
}