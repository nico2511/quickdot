/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.test

import dev.octoshrimpy.quik.common.QKApplication
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent

/** Dagger minimal pour tests Robolectric — Realm initialisé dans le @Before du test si besoin. */
class RobolectricQKApplication : QKApplication() {

    override fun onCreate() {
        AppComponentManager.init(this)
        appComponent.inject(this)
    }
}