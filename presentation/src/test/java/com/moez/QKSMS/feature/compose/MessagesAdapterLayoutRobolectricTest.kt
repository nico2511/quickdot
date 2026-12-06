/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.preference.PreferenceManager
import android.provider.Telephony
import android.os.Looper
import android.view.View.MeasureSpec
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.common.util.TextViewStyler
import dev.octoshrimpy.quik.compat.SubscriptionManagerCompat
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.feature.compose.part.AudioBinder
import dev.octoshrimpy.quik.feature.compose.part.FileBinder
import dev.octoshrimpy.quik.feature.compose.part.ImageBinder
import dev.octoshrimpy.quik.feature.compose.part.PartsAdapter
import dev.octoshrimpy.quik.feature.compose.part.VCardBinder
import dev.octoshrimpy.quik.manager.PermissionManager
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.PhoneNumberUtils
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import io.realm.RealmResults
import javax.inject.Provider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = RobolectricQKApplication::class,
)
class MessagesAdapterLayoutRobolectricTest {

    private lateinit var activity: Activity
    private lateinit var prefs: Preferences
    private lateinit var sharedPrefs: android.content.SharedPreferences
    private lateinit var adapter: MessagesAdapter

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        GalleryStripRobolectric.ensureAppComponent()
        if (!EmojiCompat.isConfigured()) {
            EmojiCompat.init(BundledEmojiCompatConfig(context))
        }
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs = Preferences(context, RxSharedPreferences.create(sharedPrefs), sharedPrefs)

        val permissionManager = mock(PermissionManager::class.java)
        val subscriptionManager = SubscriptionManagerCompat(context, permissionManager)

        val proBillingHook = ProBillingHook(prefs, PlayStyleEnforcement())
        val colors = Colors(context, prefs, proBillingHook)
        val theme = colors.theme()

        val navigator = Navigator(activity)
        val fileBinder = FileBinder(colors, activity).apply { this.navigator = navigator }
        val audioBinder = AudioBinder(colors, activity).apply { this.navigator = navigator }
        val partsAdapter = PartsAdapter(
            colors,
            fileBinder,
            ImageBinder(colors, activity),
            audioBinder,
            VCardBinder(colors, activity),
        )
        val partsAdapterProvider = Provider { partsAdapter }

        val phoneNumberUtils = PhoneNumberUtils(context)
        val textViewStyler = TextViewStyler(prefs, colors, FontProvider(context))

        adapter = MessagesAdapter(
            subscriptionManager = subscriptionManager,
            context = activity,
            colors = colors,
            dateFormatter = DateFormatter(activity),
            partsAdapterProvider = partsAdapterProvider,
            phoneNumberUtils = phoneNumberUtils,
            prefs = prefs,
            textViewStyler = textViewStyler,
        )
        adapter.theme = theme
    }

    @Test
    fun recyclerViewLayout_chronologieOff_survivesFirstMeasureLayout() {
        sharedPrefs.edit().putBoolean("chronologieMoments", false).apply()
        bindAdapter(sampleMessages())
        layoutRecyclerView()
        assertEquals(2, adapter.itemCount)
    }

    @Test
    fun recyclerViewLayout_chronologieOn_survivesFirstMeasureLayout() {
        sharedPrefs.edit().putBoolean("chronologieMoments", true).apply()
        bindAdapter(sampleMessages())
        layoutRecyclerView()
        assertEquals(3, adapter.itemCount)
    }

    @Test
    fun recyclerViewLayout_toggleChronologieAfterAttach_survivesRelayout() {
        sharedPrefs.edit().putBoolean("chronologieMoments", false).apply()
        bindAdapter(sampleMessages())
        val recyclerView = RecyclerView(activity).also {
            it.layoutManager = LinearLayoutManager(activity)
            it.adapter = adapter
        }
        layoutRecyclerView(recyclerView)
        assertEquals(2, adapter.itemCount)

        prefs.chronologieMoments.set(true)
        idleMainLooper()
        layoutRecyclerView(recyclerView)
        assertEquals(3, adapter.itemCount)

        prefs.chronologieMoments.set(false)
        idleMainLooper()
        layoutRecyclerView(recyclerView)
        assertEquals(2, adapter.itemCount)
    }

    private fun idleMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun bindAdapter(messages: List<Message>) {
        val conversation = mock(Conversation::class.java)
        `when`(conversation.isValid).thenReturn(true)

        val results = mockRealmResults(messages)
        adapter.data = conversation to results
    }

    private fun layoutRecyclerView(recyclerView: RecyclerView = RecyclerView(activity).also {
        it.layoutManager = LinearLayoutManager(activity)
        it.adapter = adapter
    }) {
        val width = MeasureSpec.makeMeasureSpec(1080, MeasureSpec.EXACTLY)
        val height = MeasureSpec.makeMeasureSpec(1920, MeasureSpec.EXACTLY)
        recyclerView.measure(width, height)
        recyclerView.layout(0, 0, 1080, 1920)
    }

    private fun sampleMessages(): List<Message> = listOf(
        Message().apply {
            id = 90_101L
            threadId = 90_001L
            type = Message.TYPE_SMS
            boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
            address = "+33111111111"
            body = "Bonjour"
            date = 1_700_000_000_000L
        },
        Message().apply {
            id = 90_102L
            threadId = 90_001L
            type = Message.TYPE_SMS
            boxId = Telephony.Sms.MESSAGE_TYPE_SENT
            address = "+33111111111"
            body = "Réponse"
            date = 1_700_000_060_000L
        },
    )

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