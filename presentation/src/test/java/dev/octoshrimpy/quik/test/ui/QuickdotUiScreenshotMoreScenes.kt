/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.app.Activity
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.drawerlayout.widget.DrawerLayout
import androidx.gridlayout.widget.GridLayout
import androidx.recyclerview.widget.RecyclerView
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import java.util.Calendar
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.AccentPaint
import dev.octoshrimpy.quik.feature.compose.ComposeAttachMenuChrome
import dev.octoshrimpy.quik.util.textColorOnAccent
import dev.octoshrimpy.quik.util.accentTextOnSurface
import dev.octoshrimpy.quik.common.widget.AvatarView
import dev.octoshrimpy.quik.common.widget.GroupAvatarView
import dev.octoshrimpy.quik.common.widget.RadioPreferenceView
import dev.octoshrimpy.quik.databinding.ComposeActivityBinding
import dev.octoshrimpy.quik.databinding.ThemePickerControllerBinding
import dev.octoshrimpy.quik.common.widget.PreferenceView
import dev.octoshrimpy.quik.feature.blocking.filters.MessageContentFilterOptionLabels
import dev.octoshrimpy.quik.databinding.ProRecapControllerBinding
import dev.octoshrimpy.quik.databinding.ProRecapFeatureRowBinding
import dev.octoshrimpy.quik.databinding.ProRecapPreviewAccentBinding
import dev.octoshrimpy.quik.databinding.ProRecapPreviewConversationBinding
import dev.octoshrimpy.quik.databinding.ProRecapPreviewHexBinding
import dev.octoshrimpy.quik.feature.compose.AsymmetricBubbleStyle
import dev.octoshrimpy.quik.feature.compose.BubbleUtils
import dev.octoshrimpy.quik.model.Contact
import dev.octoshrimpy.quik.model.Recipient
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import android.preference.PreferenceManager
import io.realm.Realm
import io.realm.RealmConfiguration

/** Additional UI trees for the extended screenshot harness. */
object QuickdotUiScreenshotMoreScenes {

    fun buildMainDrawer(activity: Activity): View {
        val inflater = activity.layoutInflater
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        }

        val drawerHost = inflater.inflate(R.layout.main_activity, column, false) as DrawerLayout
        val drawerFromMain = drawerHost.findViewById<View>(R.id.drawer)
        drawerHost.removeView(drawerFromMain)
        val mainRoot = drawerHost.getChildAt(0) as ViewGroup
        drawerHost.removeView(mainRoot)

        mainRoot.findViewById<View>(R.id.empty).isVisible = false
        val recycler = mainRoot.findViewById<RecyclerView>(R.id.recyclerView)
        recycler.isVisible = true
        UiScreenshotHarness.bindStaticRows(recycler, conversationRows(activity, inflater))

        val mainMax = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.58f).toInt()
        UiScreenshotHarness.clampMaxHeight(mainRoot, UiScreenshotHarness.SCREEN_WIDTH_PX, mainMax)
        column.addView(mainRoot)

        val drawer = inflater.inflate(R.layout.drawer_view, column, false)
        paintDrawerChrome(activity, drawer)
        val drawerMax = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.38f).toInt()
        UiScreenshotHarness.clampMaxHeight(drawer, UiScreenshotHarness.SCREEN_WIDTH_PX, drawerMax)
        column.addView(drawer)

        UiScreenshotHarness.measureExactWidth(column, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return column
    }

    fun buildCompose(activity: Activity): View {
        val inflater = activity.layoutInflater
        val contactsBlockHeight = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.68f).toInt()
        val composeBarHeight = 120.dpToPx(activity)
        val wrapper = android.widget.FrameLayout(activity).apply {
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        }

        val contactsRoot = inflater.inflate(R.layout.contacts_activity, wrapper, false) as ConstraintLayout
        contactsRoot.findViewById<View>(R.id.permission).isVisible = false
        contactsRoot.findViewById<View>(R.id.empty).isVisible = false
        contactsRoot.findViewById<android.widget.EditText>(R.id.search).setText("Alex")

        val contactsRv = contactsRoot.findViewById<RecyclerView>(R.id.contacts)
        UiScreenshotHarness.bindStaticRows(
            contactsRv,
            listOf(
                contactRow(activity, inflater, contactsRv, "Alex", "+33 6 00 00 00 01", 41L, "A"),
                contactRow(activity, inflater, contactsRv, "Sam", "+33 6 00 00 00 02", 42L, "S"),
                contactRow(activity, inflater, contactsRv, "Pharmacie", "+33 6 00 00 00 03", 43L, "P"),
                contactRow(activity, inflater, contactsRv, "Livraison", "+33 6 00 00 00 04", 44L, "L"),
            ),
        )
        wrapper.addView(
            contactsRoot,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                contactsBlockHeight,
            ),
        )
        UiScreenshotHarness.measureExact(contactsRoot, UiScreenshotHarness.SCREEN_WIDTH_PX, contactsBlockHeight)

        val composeBar = buildComposeInputStrip(activity, inflater)
        wrapper.addView(
            composeBar,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                composeBarHeight,
                android.view.Gravity.BOTTOM,
            ),
        )
        UiScreenshotHarness.measureExact(
            wrapper,
            UiScreenshotHarness.SCREEN_WIDTH_PX,
            contactsBlockHeight + composeBarHeight,
        )
        return wrapper
    }

    fun buildProRecap(activity: AppCompatActivity): View =
        buildProRecapInternal(activity, foss = true)

    fun buildProRecapPlayLocked(activity: AppCompatActivity): View =
        buildProRecapInternal(activity, foss = false)

    private fun buildProRecapInternal(activity: AppCompatActivity, foss: Boolean): View {
        val prefs = preferences(activity)
        prefs.theme().set(AccentPresets.COBALT)
        val colors = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        val binding = ProRecapControllerBinding.inflate(activity.layoutInflater, null, false)
        buildProRecapFeatureRows(activity, binding)
        paintProRecapPreviews(binding, colors)
        if (foss) {
            binding.statusTitle.text = activity.getString(R.string.pro_recap_foss_title)
            binding.statusSummary.text = activity.getString(R.string.pro_recap_foss_summary)
            binding.unlockedBadge.isVisible = false
            binding.proPurchaseBar.isVisible = false
        } else {
            binding.statusTitle.text = activity.getString(R.string.settings_pro_purchase)
            binding.statusSummary.text = activity.getString(R.string.settings_pro_summary)
            binding.unlockedBadge.isVisible = false
            binding.proPurchaseBar.isVisible = true
            binding.proPrice.text = "€1,00"
            binding.proPurchase.text = activity.getString(R.string.settings_pro_purchase)
            binding.proRestore.text = activity.getString(R.string.settings_pro_restore)
            binding.proPurchase.setBackgroundTint(colors.accentColor())
        }
        UiScreenshotHarness.measureExact(
            binding.root,
            UiScreenshotHarness.SCREEN_WIDTH_PX,
            UiScreenshotHarness.SCREEN_HEIGHT_PX,
        )
        return binding.root
    }

    fun buildAbout(activity: Activity): View =
        UiScreenshotHarness.inflateScrollableScreen(activity, R.layout.about_controller)

    fun buildScheduled(activity: Activity): View {
        val inflater = activity.layoutInflater
        val root = UiScreenshotHarness.inflateScrollableScreen(
            activity,
            R.layout.scheduled_activity,
            maxHeightFraction = 0.88f,
        )
        root.findViewById<View>(R.id.empty).isVisible = false
        root.findViewById<TextView>(R.id.toolbarTitle).text = activity.getString(R.string.scheduled_title)
        val messages = root.findViewById<RecyclerView>(R.id.messages)
        messages.isVisible = true
        UiScreenshotHarness.bindStaticRows(
            messages,
            listOf(
                scheduledRow(activity, inflater, messages, "Alex", "Rappel demain 10 h", "Lun. 09:00", 51L),
                scheduledRow(activity, inflater, messages, "Sam", "Message programmé ce soir", "Lun. 18:30", 52L),
            ),
        )
        UiScreenshotHarness.measureExact(
            root,
            UiScreenshotHarness.SCREEN_WIDTH_PX,
            (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.88f).toInt(),
        )
        return root
    }

    fun buildBlocking(activity: Activity): View =
        UiScreenshotHarness.inflateScrollableScreen(activity, R.layout.blocking_controller)

    fun buildBackup(activity: Activity): View {
        val root = UiScreenshotHarness.inflateScrollableScreen(activity, R.layout.backup_controller)
        paintBackupFab(activity, root)
        return root
    }

    fun buildSwipeActions(activity: Activity): View {
        val root = UiScreenshotHarness.inflateScrollableScreen(activity, R.layout.swipe_actions_controller)
        val actions = activity.resources.getStringArray(R.array.settings_swipe_actions)
        root.findViewById<TextView>(R.id.rightLabel).text = actions.getOrElse(1) { "Archive" }
        root.findViewById<TextView>(R.id.leftLabel).text = actions.getOrElse(2) { "Delete" }
        return root
    }

    fun buildNotifications(activity: Activity): View {
        val root = UiScreenshotHarness.inflateScrollableScreen(
            activity,
            R.layout.notification_prefs_activity,
            maxHeightFraction = 0.88f,
        )
        root.findViewById<TextView>(R.id.toolbarTitle)?.text =
            activity.getString(R.string.title_notification_prefs)
        return root
    }

    fun buildQkReply(activity: Activity): View {
        val inflater = activity.layoutInflater
        val root = inflater.inflate(R.layout.qkreply_activity, null, false)
        root.findViewById<TextView>(R.id.toolbarTitle).text = "Alex"
        val messages = root.findViewById<RecyclerView>(R.id.messages)
        UiScreenshotHarness.bindStaticRows(
            messages,
            listOf(
                incomingBubble(activity, inflater, messages, "Sam", "Le colis est en route."),
                incomingBubble(activity, inflater, messages, "Alex", "Merci, je suis disponible."),
            ),
        )
        root.findViewById<TextView>(R.id.message).text = "Répondre…"
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    fun buildDialog(activity: Activity): View {
        val inflater = activity.layoutInflater
        val root = inflater.inflate(R.layout.qk_dialog, null, false)
        root.findViewById<TextView>(R.id.title).apply {
            isVisible = true
            text = "Choisir un numéro"
        }
        root.findViewById<TextView>(R.id.subtitle).apply {
            isVisible = true
            text = "Alex"
        }
        val list = root.findViewById<RecyclerView>(R.id.list)
        list.isVisible = true
        UiScreenshotHarness.bindStaticRows(
            list,
            listOf(
                phoneOption(inflater, list, "+33 6 00 00 00 01", "Mobile"),
                phoneOption(inflater, list, "+33 6 00 00 00 02", "Bureau"),
            ),
        )
        root.findViewById<TextView>(R.id.positiveButton).apply {
            isVisible = true
            text = "Toujours"
        }
        root.findViewById<TextView>(R.id.negativeButton).apply {
            isVisible = true
            text = "Une fois"
        }
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    private fun buildProRecapFeatureRows(activity: Activity, binding: ProRecapControllerBinding) {
        bindFeatureRow(
            binding.featureAccent,
            R.string.pro_recap_feature_accent_title,
            R.string.pro_recap_feature_accent_summary,
        ) { parent ->
            ProRecapPreviewAccentBinding.inflate(LayoutInflater.from(parent.context), parent, true)
            parent
        }
        bindFeatureRow(
            binding.featurePalette,
            R.string.pro_recap_feature_palette_title,
            R.string.pro_recap_feature_palette_summary,
        ) { parent ->
            LayoutInflater.from(parent.context).inflate(R.layout.pro_recap_preview_palette, parent, true)
            parent
        }
        bindFeatureRow(
            binding.featureHex,
            R.string.pro_recap_feature_hex_title,
            R.string.pro_recap_feature_hex_summary,
        ) { parent ->
            ProRecapPreviewHexBinding.inflate(LayoutInflater.from(parent.context), parent, true)
            parent
        }
        bindFeatureRow(
            binding.featureConversation,
            R.string.pro_recap_feature_conversation_title,
            R.string.pro_recap_feature_conversation_summary,
        ) { parent ->
            ProRecapPreviewConversationBinding.inflate(LayoutInflater.from(parent.context), parent, true)
            parent
        }
        bindFeatureRow(
            binding.featureQuote,
            R.string.pro_recap_feature_quote_title,
            R.string.pro_recap_feature_quote_summary,
        ) { parent ->
            LayoutInflater.from(parent.context).inflate(R.layout.pro_recap_preview_quote, parent, true)
            parent
        }
    }

    private fun bindFeatureRow(
        row: ProRecapFeatureRowBinding,
        titleId: Int,
        summaryId: Int,
        previewInflater: (ViewGroup) -> ViewGroup,
    ) {
        row.featureTitle.setText(titleId)
        row.featureSummary.setText(summaryId)
        previewInflater(row.featurePreview)
    }

    private fun paintProRecapPreviews(binding: ProRecapControllerBinding, colors: Colors) {
        val accent = colors.accentColor()
        val cobalt = colors.displayAccent(colors.accents[1].color)
        val pine = colors.displayAccent(colors.accents[2].color)

        binding.featureAccent.featurePreview.findViewById<View>(R.id.previewBubble)?.setBackgroundTint(accent)
        binding.featureAccent.featurePreview.findViewById<View>(R.id.previewSend)?.setBackgroundTint(accent)

        val grid = binding.featurePalette.featurePreview.findViewById<GridLayout>(R.id.paletteGrid)
        if (grid != null && grid.childCount == 0) {
            val columnCount = 8
            val rowCount = (colors.accents.size + columnCount - 1) / columnCount
            grid.columnCount = columnCount
            grid.rowCount = rowCount
            val size = 20.dpToPx(grid.context)
            val margin = 4.dpToPx(grid.context)
            colors.accents.forEachIndexed { index, item ->
                val dot = View(grid.context).apply {
                    setBackgroundResource(R.drawable.rounded_rectangle_4dp)
                    setBackgroundTint(colors.displayAccent(item.color))
                }
                val params = GridLayout.LayoutParams().apply {
                    width = size
                    height = size
                    columnSpec = GridLayout.spec(index % columnCount)
                    rowSpec = GridLayout.spec(index / columnCount)
                    setMargins(margin, margin, margin, margin)
                }
                grid.addView(dot, params)
            }
        }

        binding.featureHex.featurePreview.findViewById<View>(R.id.hexSwatch)?.setBackgroundTint(cobalt)
        binding.featureConversation.featurePreview.findViewById<View>(R.id.avatarA)?.setBackgroundTint(accent)
        binding.featureConversation.featurePreview.findViewById<View>(R.id.avatarB)?.setBackgroundTint(pine)
        binding.featureConversation.featurePreview.findViewById<View>(R.id.bubbleB)?.setBackgroundTint(pine)
    }

    private fun buildComposeInputStrip(activity: Activity, inflater: LayoutInflater): View {
        val bar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
            setPadding(16.dpToPx(activity), 8.dpToPx(activity), 12.dpToPx(activity), 8.dpToPx(activity))
        }
        val field = inflater.inflate(R.layout.compose_activity, bar, false)
        val binding = ComposeActivityBinding.bind(field)
        binding.messageList.isVisible = false
        binding.toolbar.isVisible = false
        binding.loading.isVisible = false
        binding.messagesEmpty.isVisible = false
        binding.sendAsGroup.isVisible = false
        binding.shadeBackground.isVisible = false
        binding.attaching.isVisible = false
        binding.message.setText("Message…")
        binding.send.setBackgroundTint(ContextCompat.getColor(activity, R.color.accent))
        val onSurface = activity.resolveThemeColor(android.R.attr.textColorPrimary)
        ComposeAttachMenuChrome.applyTheme(binding, onSurface)
        UiScreenshotHarness.measureExact(field, UiScreenshotHarness.SCREEN_WIDTH_PX, 88.dpToPx(activity))
        bar.addView(
            field,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )
        return bar
    }

    private fun conversationRows(activity: Activity, inflater: LayoutInflater): List<View> {
        val parent = LinearLayout(activity)
        return listOf(
            Triple("Alex", "Prêt pour demain ?", 11L),
            Triple("Pharmacie", "Ordonnance à retirer", 12L),
            Triple("Sam", "Photo envoyée", 13L),
        ).map { (title, snippet, threadId) ->
            inflater.inflate(R.layout.conversation_list_item, parent, false).apply {
                findViewById<TextView>(R.id.title).text = title
                findViewById<TextView>(R.id.snippet).text = snippet
                findViewById<TextView>(R.id.date).text = "09:12"
                val avatars = findViewById<GroupAvatarView>(R.id.avatars)
                avatars.threadId = threadId
                avatars.monochrome = true
                avatars.recipients = realmRecipients(activity, title, threadId)
                stampInitial(avatars.findViewById(R.id.avatar1), title.first().toString())
            }
        }
    }

    private fun contactRow(
        activity: Activity,
        inflater: LayoutInflater,
        parent: ViewGroup,
        name: String,
        number: String,
        threadId: Long,
        initial: String,
    ): View {
        val row = inflater.inflate(R.layout.contact_list_item, parent, false)
        row.findViewById<TextView>(R.id.title).text = name
        row.findViewById<TextView>(R.id.subtitle).text = number
        val avatar = row.findViewById<GroupAvatarView>(R.id.avatar)
        avatar.threadId = threadId
        avatar.recipients = realmRecipients(activity, name, threadId)
        stampInitial(avatar.findViewById(R.id.avatar1), initial)
        return row
    }

    private fun scheduledRow(
        activity: Activity,
        inflater: LayoutInflater,
        parent: ViewGroup,
        name: String,
        body: String,
        date: String,
        threadId: Long,
    ): View {
        val row = inflater.inflate(R.layout.scheduled_message_list_item, parent, false)
        row.findViewById<TextView>(R.id.recipients).text = name
        row.findViewById<TextView>(R.id.body).text = body
        row.findViewById<TextView>(R.id.date).text = date
        val avatars = row.findViewById<GroupAvatarView>(R.id.avatars)
        avatars.threadId = threadId
        avatars.monochrome = true
        avatars.recipients = realmRecipients(activity, name, threadId)
        stampInitial(avatars.findViewById(R.id.avatar1), name.first().toString())
        return row
    }

    private fun phoneOption(
        inflater: LayoutInflater,
        parent: ViewGroup,
        number: String,
        label: String,
    ): View {
        val row = inflater.inflate(R.layout.phone_number_list_item, parent, false)
        row.findViewById<RadioPreferenceView>(R.id.number).apply {
            title = number
            summary = label
        }
        return row
    }

    private fun incomingBubble(
        activity: Activity,
        inflater: LayoutInflater,
        parent: ViewGroup,
        contactName: String,
        body: String,
    ): View {
        val root = inflater.inflate(R.layout.message_list_item_in, parent, false)
        root.findViewById<View>(R.id.timestamp).isVisible = false
        root.findViewById<View>(R.id.sim).isVisible = false
        root.findViewById<View>(R.id.simIndex).isVisible = false
        val bodyView = root.findViewById<TextView>(R.id.body)
        bodyView.maxWidth = BubbleUtils.bodyMaxWidthPx(activity)
        bodyView.text = body
        val bubble = root.findViewById<View>(R.id.bubble)
        val night = (activity.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        AsymmetricBubbleStyle.apply(
            bubble,
            activity,
            isOutgoing = false,
            segment = AsymmetricBubbleStyle.Segment.ONLY,
            night = night,
            customOutgoingFill = null,
            threadAccent = ContextCompat.getColor(activity, R.color.accent),
        )
        val avatar = root.findViewById<AvatarView>(R.id.avatar)
        avatar.threadId = contactName.hashCode().toLong()
        avatar.speakerInk = true
        stampInitial(avatar, contactName.first().toString())
        return root
    }

    private fun stampInitial(avatar: AvatarView, initial: String) {
        val initialView = avatar.findViewById<TextView>(R.id.initial)
        initialView.text = initial
        avatar.findViewById<ImageView>(R.id.icon).visibility = View.GONE
        initialView.visibility = View.VISIBLE
        val prefs = preferences(avatar.context as Activity)
        val colors = Colors(avatar.context, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        val ink = when {
            avatar.threadId != 0L -> textColorOnAccent(colors.accentForThread(avatar.threadId))
            avatar.speakerInk -> Colors.Theme(colors.speakerInk("ui-stamp"), colors).textPrimary
            else -> textColorOnAccent(colors.accentColor())
        }
        initialView.setTextColor(ink)
    }

    private fun paintDrawerChrome(activity: Activity, drawer: View) {
        val accent = ContextCompat.getColor(activity, R.color.accent)
        val bubble = activity.resolveThemeColor(R.attr.bubbleColor)
        val primary = activity.resolveThemeColor(android.R.attr.textColorPrimary)
        val secondary = activity.resolveThemeColor(android.R.attr.textColorSecondary)
        val states = arrayOf(
            intArrayOf(android.R.attr.state_activated),
            intArrayOf(-android.R.attr.state_activated),
        )
        val rowTint = ColorStateList(states, intArrayOf(primary, secondary))
        drawer.findViewById<ImageView>(R.id.inboxIcon).imageTintList = rowTint
        drawer.findViewById<ImageView>(R.id.archivedIcon).imageTintList = rowTint
        val night = (activity.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        drawer.findViewById<TextView>(R.id.rateOkay).setTextColor(
            accentTextOnSurface(AccentPaint.displayText(accent, night), bubble),
        )
        drawer.findViewById<ImageView>(R.id.rateIcon).setTint(accent)
    }

    private fun paintBackupFab(activity: Activity, root: View) {
        val accent = ContextCompat.getColor(activity, R.color.accent)
        val onAccent = textColorOnAccent(accent)
        val fab = root.findViewById<View>(R.id.fab)
        fab.setBackgroundTint(accent)
        root.findViewById<ImageView>(R.id.fabIcon).setTint(onAccent)
        root.findViewById<TextView>(R.id.fabLabel).setTextColor(onAccent)
    }

    private fun realmRecipients(activity: Activity, name: String, threadId: Long): List<Recipient> {
        return try {
            Realm.init(activity.applicationContext)
            val config = RealmConfiguration.Builder()
                .name("ui-screenshot-more-$threadId.realm")
                .inMemory()
                .build()
            val realm = Realm.getInstance(config)
            realm.executeTransaction {
                val contact = it.createObject(Contact::class.java, "ui-more-$threadId")
                contact.name = name
                val recipient = it.createObject(Recipient::class.java, threadId)
                recipient.address = "+3360000${threadId.toString().padStart(4, '0')}"
                recipient.contact = contact
            }
            listOf(realm.copyFromRealm(realm.where(Recipient::class.java).findFirst()!!))
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun preferences(activity: Activity): Preferences {
        val shared = PreferenceManager.getDefaultSharedPreferences(activity)
        return Preferences(activity, RxSharedPreferences.create(shared), shared)
    }

    fun buildBackupFailed(activity: Activity): View {
        val inflater = activity.layoutInflater
        val root = inflater.inflate(R.layout.backup_controller, null, false)
        val accent = ContextCompat.getColor(activity, R.color.accent)
        root.findViewById<View>(R.id.progress).isVisible = true
        root.findViewById<ImageView>(R.id.progressIcon).apply {
            setImageResource(R.drawable.qd_upload)
            setTint(accent)
        }
        root.findViewById<TextView>(R.id.progressTitle).apply {
            setText(R.string.backup_failed_title)
            setTextColor(accent)
        }
        root.findViewById<View>(R.id.progressSummary).isVisible = false
        root.findViewById<TextView>(R.id.progressErrorMessage).apply {
            isVisible = true
            text = activity.getString(R.string.backup_progress_failed)
        }
        root.findViewById<View>(R.id.progressBar).isVisible = false
        root.findViewById<View>(R.id.progressActions).isVisible = true
        root.findViewById<View>(R.id.fab).isVisible = false
        val sampleTime = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 1, 10, 45, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        root.findViewById<TextView>(R.id.lastBackup).text = activity.getString(
            R.string.backup_last_success,
            DateFormatter(activity).getLastBackupTimestamp(sampleTime),
        )
        root.findViewById<dev.octoshrimpy.quik.common.widget.PreferenceView>(R.id.location).summary =
            "Quickdot/Backups"
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    fun buildSharedDraftDialog(activity: Activity): View = qkActionListDialog(
        activity,
        activity.getString(R.string.compose_shared_draft_title),
        activity.getString(R.string.compose_shared_draft_message),
        listOf(
            activity.getString(R.string.compose_shared_draft_append),
            activity.getString(R.string.compose_shared_draft_replace),
            activity.getString(R.string.compose_shared_draft_keep),
        ),
    )

    fun buildExactAlarmDialog(activity: Activity): View = qkConfirmationDialog(
        activity,
        activity.getString(R.string.compose_exact_alarm_title),
        activity.getString(R.string.compose_exact_alarm_message),
        activity.getString(R.string.compose_exact_alarm_allow),
        activity.getString(R.string.compose_exact_alarm_continue),
        stackActionButtons = true,
    )

    /** Short-label QkDialog; default horizontal button bar (regression guard). */
    fun buildQkDialogHorizontalReference(activity: Activity): View = qkConfirmationDialog(
        activity,
        activity.getString(R.string.button_delete),
        activity.getString(R.string.compose_shared_draft_message),
        activity.getString(R.string.button_yes),
        activity.getString(R.string.button_cancel),
        stackActionButtons = false,
    )

    fun buildSchedulePickerDialog(activity: Activity): View = qkActionListDialog(
        activity,
        activity.getString(R.string.compose_schedule_picker_title),
        message = null,
        listOf(
            activity.getString(R.string.compose_schedule_in_one_hour),
            activity.getString(R.string.compose_schedule_tomorrow_9),
            activity.getString(R.string.compose_schedule_pick_date),
        ),
    )

    private fun menuActionRow(inflater: LayoutInflater, parent: ViewGroup, label: String): View {
        val row = inflater.inflate(R.layout.menu_list_item, parent, false)
        row.findViewById<View>(R.id.check).isVisible = false
        row.findViewById<TextView>(R.id.title).text = label
        return row
    }

    private fun qkActionListDialog(
        activity: Activity,
        title: String,
        message: String?,
        options: List<String>,
    ): View {
        val inflater = activity.layoutInflater
        val root = inflater.inflate(R.layout.qk_dialog, null, false)
        root.findViewById<TextView>(R.id.title).apply {
            isVisible = true
            text = title
        }
        root.findViewById<TextView>(R.id.subtitle).apply {
            isVisible = !message.isNullOrBlank()
            text = message.orEmpty()
        }
        val list = root.findViewById<RecyclerView>(R.id.list)
        list.isVisible = true
        UiScreenshotHarness.bindStaticRows(
            list,
            options.map { label -> menuActionRow(inflater, list, label) },
        )
        root.findViewById<TextView>(R.id.positiveButton).isVisible = false
        root.findViewById<TextView>(R.id.negativeButton).isVisible = false
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    private fun qkConfirmationDialog(
        activity: Activity,
        title: String,
        message: String,
        positive: String,
        negative: String,
        stackActionButtons: Boolean,
    ): View {
        val inflater = activity.layoutInflater
        val root = inflater.inflate(R.layout.qk_dialog, null, false)
        root.findViewById<TextView>(R.id.title).apply {
            isVisible = true
            text = title
        }
        root.findViewById<TextView>(R.id.subtitle).apply {
            isVisible = true
            text = message
        }
        root.findViewById<RecyclerView>(R.id.list).isVisible = false
        root.findViewById<TextView>(R.id.positiveButton).apply {
            isVisible = true
            text = positive
        }
        root.findViewById<TextView>(R.id.negativeButton).apply {
            isVisible = true
            text = negative
        }
        applyQkDialogButtonBarOrientation(root, stackActionButtons)
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    private fun applyQkDialogButtonBarOrientation(root: View, stackActionButtons: Boolean) {
        val bar = root.findViewById<LinearLayout>(R.id.buttonBar)
        bar.orientation = if (stackActionButtons) {
            LinearLayout.VERTICAL
        } else {
            LinearLayout.HORIZONTAL
        }
        val gravity = if (stackActionButtons) android.view.Gravity.END else android.view.Gravity.NO_GRAVITY
        listOf(R.id.negativeButton, R.id.positiveButton).forEach { id ->
            root.findViewById<TextView>(id).updateLayoutParams<LinearLayout.LayoutParams> {
                this.gravity = gravity
            }
        }
    }

    fun buildMainInboxSearch(activity: Activity): View {
        val inflater = activity.layoutInflater
        val drawerHost = inflater.inflate(R.layout.main_activity, null, false) as DrawerLayout
        val mainRoot = drawerHost.getChildAt(0) as ViewGroup
        mainRoot.findViewById<View>(R.id.empty).isVisible = false
        mainRoot.findViewById<View>(R.id.recyclerView).isVisible = false
        mainRoot.findViewById<android.widget.EditText>(R.id.toolbarSearch).setText("Alex")
        mainRoot.findViewById<View>(R.id.searchClear)?.isVisible = true
        val maxH = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.42f).toInt()
        UiScreenshotHarness.clampMaxHeight(mainRoot, UiScreenshotHarness.SCREEN_WIDTH_PX, maxH)
        return mainRoot
    }

    fun buildContentFiltersEmpty(activity: Activity): View =
        UiScreenshotHarness.inflateScrollableScreen(activity, R.layout.message_content_filters_controller)

    fun buildBlockedNumbersEmpty(activity: Activity): View =
        UiScreenshotHarness.inflateScrollableScreen(activity, R.layout.blocked_numbers_controller)

    fun buildContentFilterRow(activity: Activity): View {
        val inflater = activity.layoutInflater
        val wrapper = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        }
        val row = inflater.inflate(R.layout.message_content_filter_list_item, wrapper, false)
        row.findViewById<TextView>(R.id.filter).text = "Pharmacie"
        val filter = dev.octoshrimpy.quik.model.MessageContentFilter(1L, "Pharmacie", false, true, true)
        val options = MessageContentFilterOptionLabels.summarize(activity, filter)
        row.findViewById<TextView>(R.id.optionsLine).apply {
            text = options
            isVisible = options != null
        }
        wrapper.addView(row)
        val height = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.12f).toInt().coerceAtLeast(280)
        UiScreenshotHarness.measureExact(wrapper, UiScreenshotHarness.SCREEN_WIDTH_PX, height)
        return wrapper
    }

    fun buildNotificationsPrefsUxLot3(activity: Activity): View {
        val root = buildNotifications(activity)
        root.findViewById<PreferenceView>(R.id.notificationsO)?.title =
            activity.getString(R.string.settings_notifications_o_title)
        root.findViewById<View>(R.id.systemDisabledBanner)?.isVisible = true
        return root
    }

    fun buildThemeHexUxLot3(activity: Activity, variant: UiScreenshotHarness.ThemeVariant): View {
        val root = QuickdotUiScreenshotScenes.buildThemePicker(activity, variant)
        val binding = ThemePickerControllerBinding.bind(root)
        binding.hexPicker.hexInput.setText("D719")
        binding.hexPicker.hexInputError.isVisible = true
        return root
    }

    fun buildContentFilterDialog(activity: Activity): View {
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        }
        val dialog = activity.layoutInflater.inflate(R.layout.message_content_filters_add_dialog, column, false)
        dialog.findViewById<android.widget.EditText>(R.id.input).setText("spam")
        column.addView(dialog)
        val height = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.55f).toInt()
        UiScreenshotHarness.measureExact(column, UiScreenshotHarness.SCREEN_WIDTH_PX, height)
        return column
    }

}