package dev.octoshrimpy.quik.feature.conversations

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.Preferences
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class SwipeActionLabelsTest {

    @Test
    fun labelMatchesSettingsArray() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val actions = context.resources.getStringArray(dev.octoshrimpy.quik.R.array.settings_swipe_actions)
        assertEquals(
            actions[Preferences.SWIPE_ACTION_ARCHIVE],
            SwipeActionLabels.labelForAction(context, Preferences.SWIPE_ACTION_ARCHIVE),
        )
        assertEquals(
            actions[Preferences.SWIPE_ACTION_BLOCK],
            SwipeActionLabels.labelForAction(context, Preferences.SWIPE_ACTION_BLOCK),
        )
    }
}