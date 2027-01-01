package dev.octoshrimpy.quik.feature.blocking.filters

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.model.MessageContentFilter
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class MessageContentFilterOptionLabelsTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun summarize_joinsActiveOptions() {
        val filter = MessageContentFilter(1L, "Pharmacie", false, true, true)
        val summary = MessageContentFilterOptionLabels.summarize(context, filter)
        val sep = context.getString(dev.octoshrimpy.quik.R.string.message_content_filter_options_separator)
        assertEquals(
            context.getString(dev.octoshrimpy.quik.R.string.message_content_filter_option_regex) +
                sep +
                context.getString(dev.octoshrimpy.quik.R.string.message_content_filter_option_contacts),
            summary,
        )
    }

    @Test
    fun separator_preservesSpacesAroundMiddleDot() {
        val sep = context.getString(dev.octoshrimpy.quik.R.string.message_content_filter_options_separator)
        assertEquals(' ', sep.first())
        assertEquals(' ', sep.last())
        assertEquals("·", sep.trim())
    }

    @Test
    fun summarize_nullWhenNoOptions() {
        val filter = MessageContentFilter(1L, "spam", false, false, false)
        assertNull(MessageContentFilterOptionLabels.summarize(context, filter))
    }
}