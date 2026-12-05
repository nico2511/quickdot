/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.content.Intent
import android.provider.Telephony
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import io.realm.RealmResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = android.app.Application::class,
)
class ComposeActivityGalleryStripRobolectricTest {

    private val threadId = 82_001L

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun composeActivity_contextPath_maquetteMms_showsGalleryStrip() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), ComposeActivity::class.java)
            .putExtra("threadId", threadId)
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        assertEquals(ComposeActivity::class.java.name, intent.component?.className)

        val composeRoot = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationAttachmentGalleryStripBinding.bind(composeRoot.findViewById(R.id.conversationAttachmentGallery))
        val binder = ConversationAttachmentGalleryBinder(activity)
        val coordinator = ConversationGalleryStripCoordinator()

        val message = Message().apply {
            id = 82_101L
            this.threadId = threadId
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            date = 1_700_100_000_000L
            parts.add(
                MmsPart().apply {
                    id = 82_201L
                    messageId = 82_101L
                    type = "image/jpeg"
                    name = "bnb-dinan-terrasse.jpg"
                },
            )
        }
        val results = mockRealmResults(listOf(message))
        val bind = ComposeAttachmentGalleryStripApplier.apply(
            content = composeRoot,
            strip = strip,
            galleryBinder = binder,
            coordinator = coordinator,
            state = ComposeState(threadId = threadId, loading = false),
            results = results,
            onGalleryItemClick = {},
            sendAsGroupBarVisible = false,
        )

        assertTrue(bind.show)
        assertEquals(View.VISIBLE, strip.root.visibility)
        assertTrue(strip.galleryCapsuleRow.childCount >= 1)
        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        strip.root.measure(width, height)
        assertTrue(strip.root.measuredHeight > 0)
    }

    @Suppress("UNCHECKED_CAST")
    private fun mockRealmResults(messages: List<Message>): RealmResults<Message> {
        val results = mock(RealmResults::class.java) as RealmResults<Message>
        `when`(results.isValid).thenReturn(true)
        `when`(results.isLoaded).thenReturn(true)
        `when`(results.size).thenReturn(messages.size)
        messages.forEachIndexed { index, message -> `when`(results[index]).thenReturn(message) }
        return results
    }
}