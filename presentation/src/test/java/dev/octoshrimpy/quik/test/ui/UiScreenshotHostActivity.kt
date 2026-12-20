/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import dev.octoshrimpy.quik.R

/** Robolectric host so AppCompat applies the theme before [AppCompatActivity.onCreate]. */
class UiScreenshotHostActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val themeRes = intent?.getIntExtra(EXTRA_THEME_RES, R.style.AppTheme)
            ?: pendingThemeRes
        setTheme(themeRes)
        super.onCreate(savedInstanceState)
    }

    companion object {
        const val EXTRA_THEME_RES = "ui_screenshot_theme_res"

        /** Set immediately before [org.robolectric.Robolectric.buildActivity] (test harness). */
        @JvmField
        var pendingThemeRes: Int = R.style.AppTheme
    }
}