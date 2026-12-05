/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent

internal object GalleryStripRobolectric {
    fun ensureAppComponent() {
        try {
            appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            val app = ApplicationProvider.getApplicationContext<Application>()
            AppComponentManager.init(app)
        }
    }
}