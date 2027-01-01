package dev.octoshrimpy.quik.feature.conversations

import android.content.Context
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.util.Preferences

object SwipeActionLabels {

    fun labelForAction(context: Context, action: Int): String? {
        if (action == Preferences.SWIPE_ACTION_NONE) return null
        val labels = context.resources.getStringArray(R.array.settings_swipe_actions)
        val index = when (action) {
            Preferences.SWIPE_ACTION_ARCHIVE -> 1
            Preferences.SWIPE_ACTION_DELETE -> 2
            Preferences.SWIPE_ACTION_BLOCK -> 3
            Preferences.SWIPE_ACTION_CALL -> 4
            Preferences.SWIPE_ACTION_READ -> 5
            Preferences.SWIPE_ACTION_UNREAD -> 6
            Preferences.SWIPE_ACTION_SPEAK -> 7
            else -> return null
        }
        return labels.getOrNull(index)
    }
}