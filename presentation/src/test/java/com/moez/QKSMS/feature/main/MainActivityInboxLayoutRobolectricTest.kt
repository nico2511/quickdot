/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.main

import android.app.Activity
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = android.app.Application::class,
    qualifiers = "en",
)
class MainActivityInboxLayoutRobolectricTest {

    private lateinit var activity: Activity

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
    }

    @Test
    fun mainActivity_layoutResourcesExist() {
        assertNotEquals(0, R.layout.main_activity)
        assertNotEquals(0, R.drawable.thread_dots)
        assertNotEquals(0, R.drawable.search_field_outline)
        assertNotEquals(0, R.id.headerChrome)
        assertNotEquals(0, R.id.unreadFilter)
        assertNotEquals(0, R.id.simPill)
    }

    @Test
    fun conversationRow_dividerSpansFullWidthInLayout() {
        val projectRoot = System.getProperty("user.dir")
        val layoutFile = File(projectRoot, "src/main/res/layout/conversation_list_item.xml")
        assertNotNull("layout file missing", layoutFile.takeIf { it.exists() })
        val xml = layoutFile.readText()
        assert(!xml.contains("android:layout_marginStart=\"84dp\"")) {
            "divider should span full width without avatar inset"
        }
        assert(xml.contains("@color/conversationListDivider")) {
            "divider should use themed list separator color"
        }
    }
}