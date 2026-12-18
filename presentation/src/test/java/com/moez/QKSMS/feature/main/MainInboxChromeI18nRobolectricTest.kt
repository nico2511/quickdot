/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.main

import android.app.Activity
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = android.app.Application::class,
)
class MainInboxChromeI18nRobolectricTest {

    private lateinit var activity: Activity

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
    }

    @Test
    fun unreadFilterContentDescription_togglesWithLocale() {
        assertEquals(
            activity.getString(R.string.main_filter_unread_cd),
            MainInboxChrome.unreadFilterContentDescription(activity, active = false),
        )
        assertEquals(
            activity.getString(R.string.main_filter_unread_cd_active),
            MainInboxChrome.unreadFilterContentDescription(activity, active = true),
        )
    }
}