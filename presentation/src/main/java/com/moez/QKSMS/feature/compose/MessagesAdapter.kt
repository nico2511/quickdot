/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.feature.compose

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.Spannable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.annotation.VisibleForTesting
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jakewharton.rxbinding2.view.clicks
import com.moez.QKSMS.common.QkMediaPlayer
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.base.QkRealmAdapter
import dev.octoshrimpy.quik.common.base.QkViewHolder
import dev.octoshrimpy.quik.common.util.AccentPaint
import dev.octoshrimpy.quik.common.util.AccentStartRuleDrawable
import dev.octoshrimpy.quik.common.util.BubbleTone
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.TextViewStyler
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.applyIncomingBubbleCustomAccent
import dev.octoshrimpy.quik.common.util.extensions.applySpeakerStroke
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setPadding
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.util.extensions.withAlpha
import dev.octoshrimpy.quik.compat.SubscriptionManagerCompat
import dev.octoshrimpy.quik.extensions.isSmil
import dev.octoshrimpy.quik.extensions.isText
import dev.octoshrimpy.quik.extensions.joinTo
import dev.octoshrimpy.quik.extensions.millisecondsToMinutes
import dev.octoshrimpy.quik.extensions.truncateWithEllipses
import dev.octoshrimpy.quik.feature.compose.BubbleUtils.canGroup
import dev.octoshrimpy.quik.feature.compose.BubbleUtils.getBubble
import dev.octoshrimpy.quik.feature.compose.part.PartsAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.MessagesThreadRows
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadMomentRowBinder
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine
import dev.octoshrimpy.quik.feature.extensions.isEmojiOnly
import dev.octoshrimpy.quik.databinding.ThreadMomentHeaderBinding
import dev.octoshrimpy.quik.databinding.ThreadMomentSilenceBinding
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.Recipient
import dev.octoshrimpy.quik.databinding.MessageListItemInBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding
import dev.octoshrimpy.quik.util.PhoneNumberUtils
import dev.octoshrimpy.quik.util.Preferences
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import io.reactivex.subjects.PublishSubject
import io.reactivex.subjects.Subject
import io.realm.RealmChangeListener
import io.realm.RealmResults
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Provider

class MessagesAdapter @Inject constructor(
    subscriptionManager: SubscriptionManagerCompat,
    private val context: Context,
    private val colors: Colors,
    private val dateFormatter: DateFormatter,
    private val partsAdapterProvider: Provider<PartsAdapter>,
    private val phoneNumberUtils: PhoneNumberUtils,
    private val prefs: Preferences,
    private val textViewStyler: TextViewStyler,
) : QkRealmAdapter<Message, QkViewHolder>() {
    class AudioState(
        var partId: Long = -1,
        var state: QkMediaPlayer.PlayingState = QkMediaPlayer.PlayingState.Stopped,
        var seekBarUpdater: Disposable? = null,
        var viewHolder: QkViewHolder? = null
    )

    companion object {
        private const val VIEW_TYPE_MESSAGE_IN = 0
        private const val VIEW_TYPE_MESSAGE_OUT = 1
        private const val VIEW_TYPE_MOMENT_HEADER = 2
        private const val VIEW_TYPE_MOMENT_SILENCE = 3

        private const val MAX_MESSAGE_DISPLAY_LENGTH = 5000
    }

    // click events passed back to compose view model
    val partClicks: Subject<Long> = PublishSubject.create()
    val messageLinkClicks: Subject<Uri> = PublishSubject.create()
    val cancelSendingClicks: Subject<Long> = PublishSubject.create()
    val sendNowClicks: Subject<Long> = PublishSubject.create()
    val resendClicks: Subject<Long> = PublishSubject.create()
    val partContextMenuRegistrar: Subject<View> = PublishSubject.create()
    val reactionClicks: Subject<Long> = PublishSubject.create()

    var data: Pair<Conversation, RealmResults<Message>>? = null
        set(value) {
            if (field === value) return

            field = value
            contactCache.clear()

            lastChronologieEnabled = chronologieMomentsEnabled()
            detachMomentListener()
            updateData(value?.second)
            attachMomentListener(value?.second)
            rebuildThreadRows()
        }

    private val momentRowBinder = ThreadMomentRowBinder(context, dateFormatter)
    private var threadPlan: MessagesThreadRows.Plan = MessagesThreadRows.Plan(
        useLegacyMessageList = true,
        rows = emptyList(),
    )
    private var messageById: Map<Long, Message> = emptyMap()
    private var attachedRealm: RealmResults<Message>? = null
    private var lastChronologieEnabled: Boolean? = null
    private var chronologiePrefDisposable: Disposable? = null

    private val momentRealmListener = RealmChangeListener<RealmResults<Message>> {
        refreshThreadRowsFromRealm()
    }

    private var threadRecyclerView: RecyclerView? = null

    /**
     * Safely return the conversation, if available
     */
    private val conversation: Conversation?
        get() = data?.first?.takeIf { it.isValid }

    private val contactCache = ContactCache()
    private val expanded = HashMap<Long, Boolean>()
    private val subs = subscriptionManager.activeSubscriptionInfoList

    var theme: Colors.Theme = colors.theme()

    private val audioState = AudioState()

    private fun chronologieMomentsEnabled(): Boolean = prefs.chronologieMoments.get()

    private fun applyChronologiePreferenceChange() {
        val enabled = chronologieMomentsEnabled()
        if (lastChronologieEnabled == enabled) return
        lastChronologieEnabled = enabled
        detachMomentListener()
        if (enabled) {
            attachMomentListener(data?.second)
        }
        refreshThreadRowsFromRealm()
    }

    private fun attachMomentListener(results: RealmResults<Message>?) {
        if (!chronologieMomentsEnabled()) return
        attachedRealm = results
        results?.addChangeListener(momentRealmListener)
    }

    private fun detachMomentListener() {
        attachedRealm?.removeChangeListener(momentRealmListener)
        attachedRealm = null
    }

    private fun rebuildThreadRows() {
        if (!chronologieMomentsEnabled()) {
            threadPlan = MessagesThreadRows.Plan(useLegacyMessageList = true, rows = emptyList())
            messageById = emptyMap()
            return
        }
        val results = data?.second?.takeIf { it.isLoaded && it.isValid } ?: run {
            threadPlan = MessagesThreadRows.Plan(useLegacyMessageList = true, rows = emptyList())
            return
        }
        val slices = ArrayList<ThreadSessionEngine.MessageSlice>(results.size)
        val byId = HashMap<Long, Message>(results.size)
        for (i in 0 until results.size) {
            val message = results[i] ?: continue
            if (!message.isValid) continue
            slices += ThreadSessionEngine.MessageSlice(message.id, message.date, message.isMe())
            byId[message.id] = message
        }
        messageById = byId
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        threadPlan = MessagesThreadRows.build(
            chronologieMoments = true,
            messages = slices,
            nowMillis = System.currentTimeMillis(),
            todayStartMillis = todayStart,
            formatTime = dateFormatter::getTimestamp,
            formatSessionDayTitle = { _, isToday ->
                if (isToday) context.getString(R.string.thread_day_today) else ""
            },
            silenceLabel = momentRowBinder::silenceLabel,
            marginMinutesLabel = momentRowBinder::marginMinutesLabel,
        )
    }

    @VisibleForTesting
    internal fun refreshThreadRowsFromRealmForTest() = refreshThreadRowsFromRealm()

    private fun refreshThreadRowsFromRealm() {
        val recyclerView = threadRecyclerView
        val layoutManager = recyclerView?.layoutManager as? LinearLayoutManager
        val pinnedToEnd = chronologieMomentsEnabled() &&
            ThreadEndScrollPolicy.isPinnedToEnd(layoutManager, itemCount)
        rebuildThreadRows()
        notifyDataSetChanged()
        if (pinnedToEnd && recyclerView != null) {
            recyclerView.post {
                ThreadEndScrollPolicy.scrollToEnd(recyclerView)
            }
        }
    }

    fun adapterPositionForMessage(messageId: Long): Int? {
        if (!threadPlan.useLegacyMessageList) {
            return MessagesThreadRows.adapterPositionForMessageId(threadPlan, messageId)
        }
        val results = data?.second ?: return null
        for (index in 0 until results.size) {
            if (results[index]?.id == messageId) return index
        }
        return null
    }

    private fun threadRowAt(position: Int): ThreadSessionEngine.Row? =
        threadPlan.rows.getOrNull(position)

    private fun messageRowAt(position: Int): ThreadSessionEngine.Row.Message? =
        MessagesThreadRows.messageRowAt(threadPlan, position)

    private fun adjacentMessage(position: Int, direction: Int): Message? {
        if (threadPlan.useLegacyMessageList) {
            val nextPos = position + direction
            return if (nextPos in 0 until itemCount) getItem(nextPos) else null
        }
        var p = position + direction
        while (p in 0 until itemCount) {
            messageRowAt(p)?.let { return messageById[it.slice.id] }
            p += direction
        }
        return null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QkViewHolder {
        // Use the parent's context to inflate the layout, otherwise link clicks will crash the app
        val inflater = LayoutInflater.from(parent.context)

        when (viewType) {
            VIEW_TYPE_MOMENT_HEADER -> {
                val binding = ThreadMomentHeaderBinding.inflate(inflater, parent, false)
                return QkViewHolder(binding.root)
            }
            VIEW_TYPE_MOMENT_SILENCE -> {
                val binding = ThreadMomentSilenceBinding.inflate(inflater, parent, false)
                return QkViewHolder(binding.root)
            }
        }

        val view: View
        val body: TextView
        val parts: View
        val status: View

        if (viewType == VIEW_TYPE_MESSAGE_OUT) {
            val binding = MessageListItemOutBinding.inflate(inflater, parent, false)
            view = binding.root
            body = binding.body
            parts = binding.parts
            status = binding.status
            val ink = parent.context.resolveThemeColor(android.R.attr.textColorPrimary)
            binding.cancelIcon.setTint(ink)
            binding.cancel.setTint(ink)
            val accent = colors.accentColor()
            binding.sendNowIcon.setTint(accent)
            binding.resendIcon.setTint(accent)
        } else {
            val binding = MessageListItemInBinding.inflate(inflater, parent, false)
            view = binding.root
            body = binding.body
            parts = binding.parts
            status = binding.status
        }

        body.hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
        body.maxWidth = BubbleUtils.bodyMaxWidthPx(parent.context)

        // register recycler view with compose activity for context menus
        partContextMenuRegistrar.onNext(parts)

        return QkViewHolder(view).apply {
            view.setOnClickListener {
                getItem(adapterPosition)?.let {
                    when (toggleSelection(it.id, false)) {
                        true -> view.isActivated = isSelected(it.id)
                        false -> {
                            expanded[it.id] = status.visibility != View.VISIBLE
                            notifyItemChanged(adapterPosition)
                        }
                    }
                }
            }
            view.setOnLongClickListener {
                getItem(adapterPosition)?.let {
                    toggleSelection(it.id)
                    view.isActivated = isSelected(it.id)
                }
                true
            }
        }
    }

    override fun onBindViewHolder(holder: QkViewHolder, position: Int) {
        if (!threadPlan.useLegacyMessageList) {
            when (val row = threadRowAt(position)) {
                is ThreadSessionEngine.Row.SessionHeader -> {
                    momentRowBinder.bindHeader(holder.itemView, row)
                    return
                }
                is ThreadSessionEngine.Row.Silence -> {
                    momentRowBinder.bindSilence(holder.itemView, row)
                    return
                }
                is ThreadSessionEngine.Row.Message -> Unit
                is ThreadSessionEngine.Row.SansReponse, null -> return
            }
        }

        val message = getItem(position) ?: return
        val previous = adjacentMessage(position, -1)
        val next = adjacentMessage(position, 1)
        val momentChrome = messageRowAt(position)?.chrome

        // Update the selected state
        val rowSelected = isSelected(message.id) || highlight == message.id
        val accent = colors.accentForThread(message.threadId)
        val accentText = colors.accentTextForThread(message.threadId)
        val night = colors.accentNight()
        holder.itemView.background = messageRowSelectionBackground(accent, night)
        holder.itemView.isActivated = rowSelected
        val bubbleCustom = colors.bubbleUsesThreadAccent(message.threadId)
        val ruleWidth = 3.dpToPx(context)
        holder.itemView.foreground = if (rowSelected) {
            AccentStartRuleDrawable(accent, ruleWidth)
        } else {
            null
        }

        // Get views based on message type
        val isOutgoing = message.isMe()
        val customOutgoingFill =
            if (bubbleCustom && isOutgoing) BubbleTone.outgoingFill(accent, night) else null
        val customOutgoingInk =
            customOutgoingFill?.let { BubbleTone.bodyTextForOutgoingFill(it) }
        val timestamp: TextView
        val simIndex: TextView
        val sim: ImageView
        val body: TextView
        val bubble: View
        val quote: View
        val quoteRule: View
        val quoteName: TextView
        val quoteExcerpt: TextView
        val parts: androidx.recyclerview.widget.RecyclerView
        val reactions: View
        val reactionText: TextView
        val status: TextView
        val meters: List<ImageView>
        var identity: View? = null
        val speaker = if (isOutgoing) 0 else accent

        if (isOutgoing) {
            val binding = MessageListItemOutBinding.bind(holder.itemView)
            timestamp = binding.timestamp
            simIndex = binding.simIndex
            sim = binding.sim
            body = binding.body
            bubble = binding.bubble
            quote = binding.quote
            quoteRule = binding.quoteRule
            quoteName = binding.quoteName
            quoteExcerpt = binding.quoteExcerpt
            parts = binding.parts
            reactions = binding.reactions
            reactionText = binding.reactionText
            status = binding.status
            meters = listOf(binding.meter1, binding.meter2, binding.meter3)

            // bind the cancelFrame (cancel button) and send now button
            val isCancellable = message.isSending() && message.date > System.currentTimeMillis()

            if (isCancellable) {
                binding.cancelFrame.visibility = View.VISIBLE
                binding.sendNowIcon.visibility = View.VISIBLE

                binding.cancelFrame.setOnClickListener { cancelSendingClicks.onNext(message.id) }
                binding.sendNowIcon.setOnClickListener { sendNowClicks.onNext(message.id) }

                binding.cancel.progress = 2

                val delay = when (prefs.sendDelay.get()) {
                    Preferences.SEND_DELAY_SHORT -> 3000
                    Preferences.SEND_DELAY_MEDIUM -> 5000
                    Preferences.SEND_DELAY_LONG -> 10000
                    else -> 0
                }
                val progress =
                    (1 - (message.date - System.currentTimeMillis()) / delay.toFloat()) * 100

                ObjectAnimator.ofInt(binding.cancel, "progress", progress.toInt(), 100)
                    .setDuration(message.date - System.currentTimeMillis())
                    .start()
            } else {
                binding.cancelFrame.visibility = View.GONE
                binding.sendNowIcon.visibility = View.GONE

                binding.cancelFrame.setOnClickListener(null)
                binding.sendNowIcon.setOnClickListener(null)
            }

            // bind the resend icon view
            if (message.isFailedMessage()) {
                binding.resendIcon.visibility = View.VISIBLE
                binding.resendIcon.clicks().subscribe {
                    resendClicks.onNext(message.id)
                    binding.resendIcon.visibility = View.GONE
                }
            } else {
                binding.resendIcon.visibility = View.GONE
            }

            val ink = context.resolveThemeColor(android.R.attr.textColorPrimary)
            binding.cancelIcon.setTint(ink)
            binding.cancel.setTint(ink)
            binding.sendNowIcon.setTint(accent)
            binding.resendIcon.setTint(accentText)
            body.apply {
                highlightColor = accent.withAlpha(0x33)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    textSelectHandle?.setTint(accent)
                    textSelectHandleLeft?.setTint(accent)
                    textSelectHandleRight?.setTint(accent)
                }
            }
        } else {
            val binding = MessageListItemInBinding.bind(holder.itemView)
            timestamp = binding.timestamp
            simIndex = binding.simIndex
            sim = binding.sim
            body = binding.body
            bubble = binding.bubble
            quote = binding.quote
            quoteRule = binding.quoteRule
            quoteName = binding.quoteName
            quoteExcerpt = binding.quoteExcerpt
            parts = binding.parts
            reactions = binding.reactions
            reactionText = binding.reactionText
            status = binding.status
            meters = listOf(binding.meter1, binding.meter2, binding.meter3)

            // Incoming thread avatars stay neutral; the identity rail carries accent.
            binding.avatar.apply {
                square = true
                speakerInk = false
                monochrome = true
                threadId = 0
                setRecipient(contactCache[message.address])
                setVisible(!canGroup(message, next), View.INVISIBLE)
            }
            identity = binding.identity
            identity.setBackgroundTint(accent)

            body.apply {
                highlightColor = accent.withAlpha(0x33)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    textSelectHandle?.setTint(accent)
                    textSelectHandleLeft?.setTint(accent)
                    textSelectHandleRight?.setTint(accent)
                }
            }
        }

        val subject = message.getCleansedSubject()
        val rawBody = message.getText(false)
        val quoted = QuoteText.parse(rawBody)

        var isMsgTextTruncated = false

        // A quote's first line is chrome. The bubble shows that line as a block
        // and only the reply goes through the normal body path.
        val displayText = (if (quoted != null) quoted.reply else subject.joinTo(rawBody, "\n")).let {
            isMsgTextTruncated = (it.length > MAX_MESSAGE_DISPLAY_LENGTH)

            // make subject sub-string bold, if subject is not blank
            if (quoted == null && subject.isNotBlank())
                SpannableString(it.truncateWithEllipses(MAX_MESSAGE_DISPLAY_LENGTH)).apply {
                    setSpan(
                        StyleSpan(Typeface.BOLD),
                        0,
                        subject.length,
                        Spannable.SPAN_INCLUSIVE_EXCLUSIVE
                    )
                }
            else
                it.truncateWithEllipses(MAX_MESSAGE_DISPLAY_LENGTH)
        }

        // Bind the message status
        bindStatus(status, meters, isMsgTextTruncated, message, next, speaker, accentText)

        // Bind the timestamp
        val subscription = subs.find { it.subscriptionId == message.subId }

        val showTimestamp = if (momentChrome?.isFirstInSession == true) {
            false
        } else {
            ((message.date - (previous?.date ?: 0))
                .millisecondsToMinutes() >= BubbleUtils.TIMESTAMP_THRESHOLD) ||
                (message.subId != previous?.subId) &&
                (subscription != null)
        }

        timestamp.apply {
            text = dateFormatter.getMessageTimestamp(message.date)
            setVisible(showTimestamp)
            applyDateBand(this)
        }

        simIndex.text = subscription?.simSlotIndex?.plus(1)?.toString()

        ((message.subId != previous?.subId) && (subscription != null) && (subs.size > 1)).also {
            sim.setVisible(it)
            simIndex.setVisible(it)
        }

        // Bind the grouping
        holder.itemView.setPadding(
            bottom = if (canGroup(message, next)) 0 else 16.dpToPx(context)
        )

        // Bind the body text
        // A quote needs the normal bubble so the rail and excerpt stay inside it.
        val emojiOnly = quoted == null && displayText.isEmojiOnly()
        textViewStyler.setTextSize(
            body,
            when (emojiOnly) {
                true -> TextViewStyler.SIZE_EMOJI
                false -> TextViewStyler.SIZE_PRIMARY
            }
        )

        val spanString = SpannableStringBuilder(displayText)

        when (prefs.messageLinkHandling.get()) {
            Preferences.MESSAGE_LINK_HANDLING_BLOCK -> body.autoLinkMask = 0
            Preferences.MESSAGE_LINK_HANDLING_ASK -> {
                //  manually handle link clicks if user has set to ask before opening links
                body.apply {
                    isClickable = false
                    linksClickable = false
                    movementMethod = LinkMovementMethod.getInstance()

                    Linkify.addLinks(spanString, autoLinkMask)
                }

                spanString.apply {
                    for (span in getSpans(0, length, URLSpan::class.java)) {
                        // set handler for when user touches a link into new span
                        setSpan(
                            object : ClickableSpan() {
                                override fun onClick(widget: View) {
                                    messageLinkClicks.onNext(span.url.toUri())
                                }
                            },
                            getSpanStart(span),
                            getSpanEnd(span),
                            getSpanFlags(span)
                        )

                        // remove original span
                        removeSpan(span)
                    }
                }
            }
            else -> body.movementMethod = LinkMovementMethod.getInstance()
        }

        body.apply {
            text = spanString
            setVisible(if (quoted != null) spanString.isNotBlank() else message.isSms() || spanString.isNotBlank())
            minHeight = if (quoted != null) 0 else 36.dpToPx(context)
            if (!emojiOnly) {
                val ink = when {
                    isOutgoing && customOutgoingInk != null -> customOutgoingInk
                    isOutgoing -> context.getColorCompat(R.color.bubbleOutgoingText)
                    else -> context.resolveThemeColor(android.R.attr.textColorPrimary)
                }
                setTextColor(ink)
                setLinkTextColor(
                    when {
                        isOutgoing -> ink
                        night -> accentText
                        else -> ink
                    }
                )
            }
        }

        if (quoted != null) {
            quote.setVisible(true)
            quoteRule.setBackgroundTint(accent)
            quoteName.text = quoted.name
            quoteExcerpt.text = quoted.excerpt
            if (isOutgoing) {
                val ink = customOutgoingInk
                    ?: context.getColorCompat(R.color.bubbleOutgoingText)
                quoteName.setTextColor(ink)
                quoteExcerpt.setTextColor(ink.withAlpha(0xB3))
            } else {
                quoteName.setTextColor(context.resolveThemeColor(android.R.attr.textColorPrimary))
                quoteExcerpt.setTextColor(context.getColorCompat(R.color.quoteExcerpt))
            }
        } else {
            quote.setVisible(false)
        }

        bubble.apply {
            setVisible(body.visibility == View.VISIBLE || quoted != null)
            setBackgroundResource(
                getBubble(
                    emojiOnly = emojiOnly,
                    canGroupWithPrevious = canGroup(message, previous) ||
                            message.parts.any { !it.isSmil() && !it.isText() },
                    canGroupWithNext = canGroup(message, next),
                    isMe = message.isMe()
                )
            )
            if (!emojiOnly) {
                when {
                    isOutgoing && customOutgoingFill != null ->
                        setBackgroundTint(customOutgoingFill)
                    isOutgoing ->
                        setBackgroundTint(context.getColorCompat(R.color.bubbleOutgoing))
                    bubbleCustom ->
                        applyIncomingBubbleCustomAccent(
                            BubbleTone.incomingFill(night),
                            accent,
                        )
                    else ->
                        applySpeakerStroke(
                            context.getColorCompat(R.color.bubbleIncomingFill),
                            context.getColorCompat(R.color.bubbleIncomingBorder),
                        )
                }
            }
        }

        identity?.setVisible(!emojiOnly && !isOutgoing)

        // Bind the parts
        parts.adapter = partsAdapterProvider.get().apply {
            this.theme = colors.themeForThread(message.threadId)
            setData(message, previous, next, holder, audioState)
            contextMenuValue = message.id
            clicks.subscribe(partClicks)    // part clicks gets passed back to compose view model
        }

        showEmojiReactions(reactions, reactionText, message)
    }

    private fun showEmojiReactions(reactionsContainer: View, reactionTextView: TextView, message: Message) {
        val reactions = message.emojiReactions
        val hasReactions = reactions.isNotEmpty()

        if (hasReactions) {
            val uniqueEmojis = reactions.map { it.emoji }.distinct()
            val totalCount = reactions.size

            // Show unique emojis followed by total count
            val reactionText = if (totalCount == 1) {
                uniqueEmojis.first()
            } else {
                "${uniqueEmojis.joinToString("")}\u00A0$totalCount"
            }

            reactionTextView.text = reactionText
            reactionTextView.setOnClickListener { reactionClicks.onNext(message.id) }
            reactionsContainer.setVisible(true)
        } else {
            reactionsContainer.setVisible(false)
            reactionTextView.setOnClickListener(null)
        }
    }


    private fun bindStatus(
        statusView: TextView,
        meters: List<ImageView>,
        bodyTextTruncated: Boolean,
        message: Message,
        next: Message?,
        speaker: Int,
        accentText: Int,
    ) {
        val quiet = context.resolveThemeColor(android.R.attr.textColorTertiary)
        val groupName = !message.isMe() && (conversation?.recipients?.size ?: 0) > 1
        statusView.apply {
            setTextColor(when {
                message.isFailedMessage() -> accentText
                groupName && speaker != 0 -> speaker
                else -> quiet
            })

            val simLabel = subs.find { it.subscriptionId == message.subId }
                ?.simSlotIndex
                ?.plus(1)
                ?.takeIf { subs.size > 1 }
                ?.let { context.getString(R.string.message_status_sim, it) }
            val statusText = when {
                message.isSending() -> context.getString(R.string.message_status_sending)
                message.isDelivered() -> context.getString(
                    R.string.message_status_delivered,
                    dateFormatter.getTimestamp(message.dateSent)
                )
                message.isFailedMessage() -> context.getString(R.string.message_status_failed)
                bodyTextTruncated -> context.getString(R.string.message_body_too_long_to_display)
                (!message.isMe() && (conversation?.recipients?.size ?: 0) > 1) ->
                    // incoming group message
                    "${contactCache[message.address]?.getDisplayName()} • ${
                        dateFormatter.getTimestamp(message.date)}"
                else -> dateFormatter.getTimestamp(message.date)
            }
            text = simLabel?.let { "$statusText • $it" } ?: statusText

            val age = TimeUnit.MILLISECONDS.toMinutes(
                System.currentTimeMillis() - message.date
            )

            val visible = when {
                expanded[message.id] == true -> true
                message.isSending() -> true
                message.isFailedMessage() -> true
                bodyTextTruncated -> true
                expanded[message.id] == false -> false
                ((conversation?.recipients?.size ?: 0) > 1) &&
                        !message.isMe() && next?.compareSender(message) != true -> true
                (message.isDelivered() &&
                        (next?.isDelivered() != true) &&
                        (age <= BubbleUtils.TIMESTAMP_THRESHOLD)) -> true

                else -> false
            }
            setVisible(visible)
            val marks = when {
                message.isFailedMessage() -> listOf(accentText, accentText, accentText)
                message.isDelivered() -> listOf(quiet, quiet, accentText)
                message.isSending() -> listOf(quiet, quiet.withAlpha(0x66), quiet.withAlpha(0x33))
                else -> listOf(quiet, quiet, quiet)
            }
            meters.forEachIndexed { index, mark ->
                mark.setTint(marks[index])
                mark.setVisible(visible)
            }
        }
    }

    override fun getItemCount(): Int {
        if (!threadPlan.useLegacyMessageList) {
            return threadPlan.rows.size
        }
        return super.getItemCount()
    }

    override fun getItem(index: Int): Message? {
        if (threadPlan.useLegacyMessageList) return super.getItem(index)
        val row = messageRowAt(index) ?: return null
        return messageById[row.slice.id]
    }

    override fun getItemId(position: Int): Long {
        if (!threadPlan.useLegacyMessageList) {
            return threadRowAt(position)?.stableId ?: -1
        }
        return getItem(position)?.id ?: -1
    }

    override fun getItemViewType(position: Int): Int {
        if (!threadPlan.useLegacyMessageList) {
            return when (threadRowAt(position)) {
                is ThreadSessionEngine.Row.SessionHeader -> VIEW_TYPE_MOMENT_HEADER
                is ThreadSessionEngine.Row.Silence -> VIEW_TYPE_MOMENT_SILENCE
                is ThreadSessionEngine.Row.Message -> {
                    val message = getItem(position) ?: return -1
                    when (message.isMe()) {
                        true -> VIEW_TYPE_MESSAGE_OUT
                        false -> VIEW_TYPE_MESSAGE_IN
                    }
                }
                else -> -1
            }
        }
        val message = getItem(position) ?: return -1
        return when (message.isMe()) {
            true -> VIEW_TYPE_MESSAGE_OUT
            false -> VIEW_TYPE_MESSAGE_IN
        }
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        threadRecyclerView = recyclerView
        chronologiePrefDisposable?.dispose()
        chronologiePrefDisposable = prefs.chronologieMoments.asObservable()
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe { applyChronologiePreferenceChange() }
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        if (threadRecyclerView === recyclerView) {
            threadRecyclerView = null
        }
        chronologiePrefDisposable?.dispose()
        chronologiePrefDisposable = null
        detachMomentListener()
        super.onDetachedFromRecyclerView(recyclerView)
    }

    override fun toggleSelectAll() {
        if (threadPlan.useLegacyMessageList) {
            super.toggleSelectAll()
            return
        }
        val messageIds = threadPlan.rows.filterIsInstance<ThreadSessionEngine.Row.Message>()
            .map { it.slice.id }
        val allSelected = messageIds.isNotEmpty() && messageIds.all { isSelected(it) }
        clearSelection()
        if (!allSelected) {
            messageIds.forEach { toggleSelection(it, force = true) }
        }
        notifyDataSetChanged()
    }

    fun expandMessages(messageIds: List<Long>, expand: Boolean) {
        messageIds.forEach { expanded[it] = expand }
        notifyDataSetChanged()
    }

    /** Date rule A is three quiet dots. Date rule B is the label alone, with spacing. */
    private fun applyDateBand(timestamp: TextView) {
        if (ThreadChrome.DATE_RULE_FINE) {
            val tint = context.resolveThemeColor(android.R.attr.textColorTertiary)
            timestamp.setCompoundDrawablesRelativeWithIntrinsicBounds(
                dateRule(tint),
                null,
                dateRule(tint),
                null
            )
            timestamp.compoundDrawablePadding = 6.dpToPx(context)
            timestamp.setPadding(left = 0, top = 10.dpToPx(context), right = 0, bottom = 6.dpToPx(context))
        } else {
            timestamp.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, null, null)
            timestamp.compoundDrawablePadding = 0
            val side = 16.dpToPx(context)
            timestamp.setPadding(left = side, top = 12.dpToPx(context), right = side, bottom = 8.dpToPx(context))
        }
    }

    private fun dateRule(tint: Int): Drawable? {
        return ContextCompat.getDrawable(context, R.drawable.dotted_rule_fine)?.mutate()?.also {
            it.setTint(tint)
            it.alpha = 140
        }
    }

    /**
     * Cache the contacts in a map by the address, because the messages we're binding don't have
     * a reference to the contact.
     */
    private fun messageRowSelectionBackground(accent: Int, night: Boolean): Drawable {
        val wash = AccentPaint.selectionWash(accent, night)
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_activated), ColorDrawable(wash))
            addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        }
    }

    private inner class ContactCache : HashMap<String, Recipient?>() {
        override fun get(key: String): Recipient? {
            if (super.get(key)?.isValid != true)
                set(
                    key,
                    conversation?.recipients?.firstOrNull {
                        phoneNumberUtils.compare(it.address, key)
                    }
                )

            return super.get(key)?.takeIf { it.isValid }
        }

    }
}
