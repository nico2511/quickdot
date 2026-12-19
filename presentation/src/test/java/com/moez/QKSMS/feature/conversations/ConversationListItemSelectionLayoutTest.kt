package dev.octoshrimpy.quik.feature.conversations

import android.graphics.drawable.RippleDrawable
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class ConversationListItemSelectionLayoutTest {

    @Test
    @Config(qualifiers = "")
    fun lightTheme_activatedRow_hasRippleBackgroundWithoutForeground() {
        assertActivatedRowHasNoOpaqueForeground(R.style.AppTheme)
    }

    @Test
    @Config(qualifiers = "night")
    fun darkTheme_activatedRow_hasRippleBackgroundWithoutForeground() {
        assertActivatedRowHasNoOpaqueForeground(R.style.AppTheme)
    }

    @Test
    @Config(qualifiers = "night")
    fun blackOledTheme_activatedRow_hasRippleBackgroundWithoutForeground() {
        assertActivatedRowHasNoOpaqueForeground(R.style.AppTheme_Black)
    }

    private fun assertActivatedRowHasNoOpaqueForeground(themeRes: Int) {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(themeRes)
        val root = LayoutInflater.from(activity)
            .inflate(R.layout.conversation_list_item, FrameLayout(activity), false)

        assertNull("Press/sel ripple must not sit in foreground over row content", root.foreground)

        root.isActivated = true
        root.refreshDrawableState()

        assertNull("Activated multi-select must not add an opaque foreground", root.foreground)
        assertTrue(root.background is RippleDrawable)

        val avatars = root.findViewById<android.view.View>(R.id.avatars)
        val title = root.findViewById<android.view.View>(R.id.title)
        assertNotNull(avatars)
        assertNotNull(title)
        assertTrue(avatars.visibility == android.view.View.VISIBLE)
        assertTrue(title.visibility == android.view.View.VISIBLE)
    }
}