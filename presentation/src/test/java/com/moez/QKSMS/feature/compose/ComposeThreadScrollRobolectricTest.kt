/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.os.Looper
import android.preference.PreferenceManager
import android.provider.Telephony
import android.view.View
import android.view.View.MeasureSpec
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.common.util.TextViewStyler
import dev.octoshrimpy.quik.common.util.extensions.autoScrollToStart
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.compat.SubscriptionManagerCompat
import dev.octoshrimpy.quik.databinding.ComposeActivityBinding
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
import io.realm.RealmChangeListener
import io.realm.RealmResults
import javax.inject.Provider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doAnswer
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
class ComposeThreadScrollRobolectricTest {

    private lateinit var activity: Activity
    private lateinit var prefs: Preferences
    private lateinit var sharedPrefs: android.content.SharedPreferences
    private lateinit var adapter: MessagesAdapter
    private var realmChangeListener: RealmChangeListener<RealmResults<Message>>? = null
    private lateinit var realmResults: RealmResults<Message>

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
        adapter = MessagesAdapter(
            subscriptionManager = subscriptionManager,
            context = activity,
            colors = colors,
            dateFormatter = DateFormatter(activity),
            partsAdapterProvider = Provider { partsAdapter },
            phoneNumberUtils = PhoneNumberUtils(context),
            prefs = prefs,
            textViewStyler = TextViewStyler(prefs, colors, FontProvider(context)),
        )
        adapter.theme = colors.theme()
    }

    @Test
    fun chronologie_whenPinnedToEnd_realmRefreshScrollsToLastAdapterRow() {
        sharedPrefs.edit().putBoolean("chronologieMoments", true).apply()
        bindAdapter(twoMessageThread())
        val recyclerView = buildMessageList(heightPx = 480)
        adapter.autoScrollToStart(recyclerView)
        scrollToEnd(recyclerView)
        idleMainLooper()

        val layoutManager = recyclerView.layoutManager as LinearLayoutManager
        val countBefore = adapter.itemCount
        assertTrue(ThreadEndScrollPolicy.isPinnedToEnd(layoutManager, countBefore))

        val updated = twoMessageThread() + outgoingMessage(id = 90_103L, date = 1_700_000_120_000L)
        updateRealmMessages(updated)
        adapter.refreshThreadRowsFromRealmForTest()
        idleMainLooper()
        layoutRecyclerView(recyclerView, heightPx = 480)
        idleMainLooper()

        assertTrue(adapter.itemCount > countBefore)
        assertEquals(
            adapter.itemCount - 1,
            layoutManager.findLastVisibleItemPosition(),
        )
    }

    @Test
    fun legacy_whenPinnedToEnd_realmInsertScrollsToLastRow() {
        sharedPrefs.edit().putBoolean("chronologieMoments", false).apply()
        bindAdapter(twoMessageThread())
        val recyclerView = buildMessageList(heightPx = 480)
        adapter.autoScrollToStart(recyclerView)
        scrollToEnd(recyclerView)
        idleMainLooper()

        val layoutManager = recyclerView.layoutManager as LinearLayoutManager
        val countBefore = adapter.itemCount

        val updated = twoMessageThread() + outgoingMessage(id = 90_103L, date = 1_700_000_120_000L)
        updateRealmMessages(updated)
        adapter.notifyItemRangeInserted(countBefore, 1)
        idleMainLooper()
        layoutRecyclerView(recyclerView, heightPx = 480)
        idleMainLooper()

        assertEquals(adapter.itemCount - 1, layoutManager.findLastVisibleItemPosition())
    }

    @Test
    fun jumpToBottom_hiddenWhenPinned_shownWhenScrolledUp() {
        sharedPrefs.edit().putBoolean("chronologieMoments", false).apply()
        bindAdapter(longThread())
        val binding = inflateComposeBinding()
        val recyclerView = binding.messageList
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(activity).apply { stackFromEnd = true }
        ComposeThreadScrollCoordinator(
            messageList = recyclerView,
            jumpToBottom = binding.jumpToBottom,
            newMessageDot = binding.jumpToBottomNewMessage,
            adapter = adapter,
        ).attach()
        layoutRecyclerView(recyclerView, heightPx = 400)
        scrollToEnd(recyclerView)
        idleMainLooper()
        assertEquals(View.GONE, binding.jumpToBottom.visibility)

        recyclerView.scrollToPosition(0)
        idleMainLooper()
        layoutRecyclerView(recyclerView, heightPx = 400)
        idleMainLooper()
        assertEquals(View.VISIBLE, binding.jumpToBottom.visibility)

        binding.jumpToBottom.performClick()
        idleMainLooper()
        layoutRecyclerView(recyclerView, heightPx = 400)
        idleMainLooper()
        assertFalse(ThreadEndScrollPolicy.shouldShowJumpToBottom(
            recyclerView.layoutManager as LinearLayoutManager,
            adapter.itemCount,
        ))
    }

    @Test
    fun adapterPositionForMessage_mapsRealmIndexWhenChronologieOn() {
        sharedPrefs.edit().putBoolean("chronologieMoments", true).apply()
        bindAdapter(twoMessageThread())
        assertEquals(1, adapter.adapterPositionForMessage(90_101L))
        assertEquals(2, adapter.adapterPositionForMessage(90_102L))
    }

    private fun inflateComposeBinding(): ComposeActivityBinding {
        val root = activity.layoutInflater.inflate(R.layout.compose_activity, null, false)
        activity.setContentView(root)
        return ComposeActivityBinding.bind(root)
    }

    private fun buildMessageList(heightPx: Int): RecyclerView {
        val recyclerView = RecyclerView(activity).also {
            it.layoutManager = LinearLayoutManager(activity).apply { stackFromEnd = true }
            it.adapter = adapter
        }
        layoutRecyclerView(recyclerView, heightPx)
        return recyclerView
    }

    private fun scrollToEnd(recyclerView: RecyclerView) {
        recyclerView.scrollToPosition(adapter.itemCount - 1)
    }

    private fun bindAdapter(messages: List<Message>) {
        val conversation = mock(Conversation::class.java)
        `when`(conversation.isValid).thenReturn(true)
        realmResults = mockRealmResults(messages)
        adapter.data = conversation to realmResults
    }

    private fun updateRealmMessages(messages: List<Message>) {
        `when`(realmResults.size).thenReturn(messages.size)
        messages.forEachIndexed { index, message -> `when`(realmResults[index]).thenReturn(message) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun mockRealmResults(messages: List<Message>): RealmResults<Message> {
        val results = mock(RealmResults::class.java) as RealmResults<Message>
        `when`(results.isValid).thenReturn(true)
        `when`(results.isLoaded).thenReturn(true)
        `when`(results.size).thenReturn(messages.size)
        messages.forEachIndexed { index, message -> `when`(results[index]).thenReturn(message) }
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            realmChangeListener = invocation.arguments[0] as RealmChangeListener<RealmResults<Message>>
            null
        }.`when`(results).addChangeListener(any<RealmChangeListener<RealmResults<Message>>>())
        return results
    }

    private fun layoutRecyclerView(recyclerView: RecyclerView, heightPx: Int = 1920) {
        val width = MeasureSpec.makeMeasureSpec(1080, MeasureSpec.EXACTLY)
        val height = MeasureSpec.makeMeasureSpec(heightPx, MeasureSpec.EXACTLY)
        recyclerView.measure(width, height)
        recyclerView.layout(0, 0, 1080, heightPx)
    }

    private fun idleMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun twoMessageThread(): List<Message> = listOf(
        incomingMessage(90_101L, 1_700_000_000_000L),
        outgoingMessage(90_102L, 1_700_000_060_000L),
    )

    private fun longThread(): List<Message> {
        val base = 1_700_000_000_000L
        return (0 until 24).map { index ->
            if (index % 2 == 0) {
                incomingMessage(90_200L + index, base + index * 60_000L)
            } else {
                outgoingMessage(90_200L + index, base + index * 60_000L)
            }
        }
    }

    private fun incomingMessage(id: Long, date: Long) = Message().apply {
        this.id = id
        threadId = 90_001L
        type = Message.TYPE_SMS
        boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
        address = "+33111111111"
        body = "Message $id"
        this.date = date
    }

    private fun outgoingMessage(id: Long, date: Long) = Message().apply {
        this.id = id
        threadId = 90_001L
        type = Message.TYPE_SMS
        boxId = Telephony.Sms.MESSAGE_TYPE_SENT
        address = "+33111111111"
        body = "Reply $id"
        this.date = date
    }
}