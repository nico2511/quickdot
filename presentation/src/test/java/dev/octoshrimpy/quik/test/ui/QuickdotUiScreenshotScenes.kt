/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.test.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.widget.AvatarView
import dev.octoshrimpy.quik.common.widget.GroupAvatarView
import dev.octoshrimpy.quik.databinding.ComposeActivityBinding
import dev.octoshrimpy.quik.databinding.ThemePickerControllerBinding
import dev.octoshrimpy.quik.feature.themepicker.ThemePickerUiBinder
import dev.octoshrimpy.quik.feature.camerapill.CameraPillIslandVisualCapture
import dev.octoshrimpy.quik.feature.camerapill.CameraPillNothing3aTestSupport
import dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay
import dev.octoshrimpy.quik.feature.compose.AsymmetricBubbleStyle
import dev.octoshrimpy.quik.feature.compose.BubbleUtils
import dev.octoshrimpy.quik.feature.compose.ComposeAttachMenuChrome
import dev.octoshrimpy.quik.util.textColorOnAccent
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadMomentRowBinder
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine
import dev.octoshrimpy.quik.model.Contact
import dev.octoshrimpy.quik.model.Recipient
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import android.preference.PreferenceManager
import io.realm.Realm
import io.realm.RealmConfiguration
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import android.os.Looper
import kotlin.math.min

/** Builds representative UI trees for screenshot capture. */
object QuickdotUiScreenshotScenes {

    data class ConversationListCaptureMeta(val selectedRowTop: Int, val selectedRowBottom: Int)

    fun buildConversationList(activity: Activity): Pair<View, ConversationListCaptureMeta> {
        val inflater = activity.layoutInflater
        val rows = listOf(
            RowSpec("Alex", "Prêt pour demain ?", false, 11L),
            RowSpec("Pharmacie", "Ordonnance à retirer", true, 12L),
            RowSpec("Sam", "Photo envoyée", false, 13L),
            RowSpec("Livraison", "Colis en route", true, 14L),
            RowSpec("Banque", "Solde disponible", false, 15L),
        )
        val list = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        }
        var selectedTop = 0
        var selectedBottom = 0
        rows.forEachIndexed { index, spec ->
            val row = inflater.inflate(R.layout.conversation_list_item, list, false)
            row.findViewById<TextView>(R.id.title).text = spec.title
            row.findViewById<TextView>(R.id.snippet).text = spec.snippet
            row.findViewById<TextView>(R.id.date).text = if (index % 2 == 0) "09:4$index" else "Hier"
            row.isActivated = spec.selected
            row.refreshDrawableState()
            val avatars = row.findViewById<GroupAvatarView>(R.id.avatars)
            avatars.threadId = spec.threadId
            avatars.monochrome = true
            bindMonochromeAvatar(avatars, spec.title, spec.threadId, activity)
            if (spec.selected && selectedTop == 0) {
                list.addView(row)
                UiScreenshotHarness.measureExactWidth(list, UiScreenshotHarness.SCREEN_WIDTH_PX)
                selectedTop = row.top
                selectedBottom = row.bottom
            } else {
                list.addView(row)
            }
        }
        UiScreenshotHarness.measureExactWidth(list, UiScreenshotHarness.SCREEN_WIDTH_PX)
        if (selectedBottom == 0) {
            selectedBottom = list.getChildAt(1).bottom
            selectedTop = list.getChildAt(1).top
        }
        return list to ConversationListCaptureMeta(selectedTop, selectedBottom)
    }

    fun buildThread(activity: Activity): View {
        val inflater = activity.layoutInflater
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        }
        val moment = inflater.inflate(R.layout.thread_moment_header, column, false)
        val binder = ThreadMomentRowBinder(activity, DateFormatter(activity))
        binder.bindHeader(
            moment,
            ThreadSessionEngine.Row.SessionHeader(
                sessionIndex = 0,
                startMillis = 1_704_000_000_000L,
                endMillis = 1_704_000_600_000L,
                messageCount = 4,
                isToday = true,
            ),
        )
        column.addView(moment)

        val incoming = inflater.inflate(R.layout.message_list_item_in, column, false)
        bindIncomingMessage(activity, incoming, "Sam", "Le colis est arrivé à l'entrepôt.")
        column.addView(incoming)

        val outgoing = inflater.inflate(R.layout.message_list_item_out, column, false)
        bindOutgoingMessage(activity, outgoing, "Parfait, merci !")
        column.addView(outgoing)

        val composeRoot = inflater.inflate(R.layout.compose_activity, column, false) as ConstraintLayout
        val binding = ComposeActivityBinding.bind(composeRoot)
        binding.messageList.isVisible = false
        binding.toolbar.isVisible = false
        binding.sendAsGroup.isVisible = false
        binding.loading.isVisible = false
        binding.messagesEmpty.isVisible = false
        binding.message.setText("Répondre…")
        ComposeAttachMenuChrome.applyTheme(
            binding,
            activity.resolveThemeColor(android.R.attr.textColorPrimary),
        )
        column.addView(composeRoot)

        UiScreenshotHarness.measureExactWidth(column, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return column
    }

    fun buildConversationDetails(activity: Activity): View {
        val inflater = activity.layoutInflater
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
            setPadding(0, 8.dpToPx(activity), 0, 8.dpToPx(activity))
        }
        val people = inflater.inflate(R.layout.conversation_recipient_list_item, column, false)
        people.findViewById<TextView>(R.id.section).isVisible = true
        people.findViewById<TextView>(R.id.name).text = "Alex"
        people.findViewById<TextView>(R.id.address).text = "+33 6 00 00 00 01"
        val avatar = people.findViewById<AvatarView>(R.id.avatar)
        avatar.threadId = 21L
        avatar.monochrome = true
        stampInitial(avatar, "A")
        column.addView(people)

        column.addView(inflater.inflate(R.layout.conversation_info_settings, column, false))
        column.addView(inflater.inflate(R.layout.conversation_info_section, column, false))

        UiScreenshotHarness.measureExactWidth(column, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return column
    }

    fun buildThemePicker(activity: Activity, variant: UiScreenshotHarness.ThemeVariant): View {
        val prefs = preferences(activity)
        prefs.theme().set(AccentPresets.COBALT)
        val colors = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        val root = activity.layoutInflater.inflate(R.layout.theme_picker_controller, null, false)
        val binding = ThemePickerControllerBinding.bind(root)
        ThemePickerUiBinder.populateSwatches(
            context = activity,
            grid = binding.swatches,
            colors = colors,
            showLocks = false,
            onPresetSelected = {},
            onLockedClick = {},
        )
        val hexBinding = ThemePickerUiBinder.HexBinding()
        val previewNight = variant != UiScreenshotHarness.ThemeVariant.LIGHT
        ThemePickerUiBinder.applyTheme(binding, colors, AccentPresets.COBALT, hexBinding, previewNight)
        ThemePickerUiBinder.setAccentLocks(binding, showLocks = false)
        binding.proNote.isVisible = false
        binding.resetConversationAccent.isVisible = false
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    fun buildThreadOutgoingStatus(activity: Activity): View {
        val root = activity.layoutInflater.inflate(R.layout.message_list_item_out, null, false)
        val status = root.findViewById<TextView>(R.id.status)
        status.text = activity.getString(R.string.message_status_failed)
        status.isVisible = true
        root.findViewById<View>(R.id.resendIcon).isVisible = true
        root.findViewById<TextView>(R.id.body).text = "À demain, Alex."
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    fun buildDrawer(activity: Activity): View {
        val root = activity.layoutInflater.inflate(R.layout.drawer_view, null, false)
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        val maxHeight = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.92f).toInt()
        if (root.measuredHeight > maxHeight) {
            UiScreenshotHarness.measureExact(root, UiScreenshotHarness.SCREEN_WIDTH_PX, maxHeight)
        }
        return root
    }

    fun buildSettings(activity: Activity): View {
        val root = activity.layoutInflater.inflate(R.layout.settings_controller, null, false)
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        val maxHeight = (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.82f).toInt()
        if (root.measuredHeight > maxHeight) {
            UiScreenshotHarness.measureExact(root, UiScreenshotHarness.SCREEN_WIDTH_PX, maxHeight)
        }
        return root
    }

    fun buildCameraIsland(activity: Activity, variant: UiScreenshotHarness.ThemeVariant): View {
        val prefs = preferences(activity)
        prefs.theme().set(AccentPresets.COBALT)
        when (variant) {
            UiScreenshotHarness.ThemeVariant.LIGHT -> {
                prefs.nightMode.set(Preferences.NIGHT_MODE_OFF)
                prefs.black.set(false)
            }
            UiScreenshotHarness.ThemeVariant.DARK -> {
                prefs.nightMode.set(Preferences.NIGHT_MODE_ON)
                prefs.black.set(false)
            }
            UiScreenshotHarness.ThemeVariant.BLACK_OLED -> {
                prefs.nightMode.set(Preferences.NIGHT_MODE_ON)
                prefs.black.set(true)
            }
        }
        val colors = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        val fonts = FontProvider(activity)

        val compact = renderIslandSlice(variant, activity, colors, fonts) {
            it.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        }
        val expanded = renderIslandSlice(variant, activity, colors, fonts) {
            it.renderModelForTest(
                CameraPillController.UiModel(
                    phase = CameraPillController.Phase.INCOMING_HOLD,
                    firstName = "Garage",
                    initials = "G",
                    threadId = 7L,
                ),
            )
        }
        val cropH = 380
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        }
        panel.addView(bitmapView(activity, cropBitmap(compact, cropH), "Compacte"))
        panel.addView(bitmapView(activity, cropBitmap(expanded, cropH), "Déployée"))
        compact.recycle()
        expanded.recycle()
        UiScreenshotHarness.measureExactWidth(panel, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return panel
    }

    private fun renderIslandSlice(
        variant: UiScreenshotHarness.ThemeVariant,
        activity: Activity,
        colors: Colors,
        fonts: FontProvider,
        render: (CameraPillOverlay) -> Unit,
    ): Bitmap {
        val themeRes = when (variant) {
            UiScreenshotHarness.ThemeVariant.LIGHT, UiScreenshotHarness.ThemeVariant.DARK ->
                R.style.AppTheme
            UiScreenshotHarness.ThemeVariant.BLACK_OLED -> R.style.AppTheme_Black
        }
        UiScreenshotHarness.applyRobolectricQualifiers(variant)
        val pillActivity = Robolectric.buildActivity(
            UiScreenshotHostActivity::class.java,
            Intent().putExtra(UiScreenshotHostActivity.EXTRA_THEME_RES, themeRes),
        ).setup().get()
        UiScreenshotHarness.applyXxhdpiPhoneMetrics(pillActivity)
        pillActivity.setContentView(
            android.widget.FrameLayout(pillActivity).apply {
                setBackgroundColor(activity.resolveThemeColor(android.R.attr.windowBackground))
            },
        )
        val decor = pillActivity.window.decorView as ViewGroup
        val w = UiScreenshotHarness.SCREEN_WIDTH_PX
        val h = UiScreenshotHarness.SCREEN_HEIGHT_PX
        val overlay = CameraPillOverlay(pillActivity).apply {
            bindIslandThemeForTest(colors, fonts)
            layoutParams = android.widget.FrameLayout.LayoutParams(w, h)
        }
        decor.addView(overlay)
        UiScreenshotHarness.measureExact(decor, w, h)
        CameraPillNothing3aTestSupport.attachDefaultCalibration(overlay, pillActivity.applicationContext)
        val coarseRect = android.graphics.Rect(454, 0, 540, 126)
        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f),
            statusBarInsetTop = 126,
        )
        overlay.setAnimatorScaleOverrideForTest(1f)
        overlay.resetPhaseAnimationStateForTest()
        render(overlay)
        shadowOf(Looper.getMainLooper()).idle()
        return UiScreenshotHarness.renderToBitmap(decor)
    }

    private fun cropBitmap(source: Bitmap, height: Int): Bitmap {
        val h = min(height, source.height)
        return Bitmap.createBitmap(source, 0, 0, source.width, h)
    }

    private fun bitmapView(activity: Activity, bitmap: Bitmap, label: String): View {
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8.dpToPx(activity), 0, 4.dpToPx(activity))
            val caption = TextView(activity).apply {
                text = label
                setTextColor(activity.resolveThemeColor(android.R.attr.textColorSecondary))
                textSize = 12f
            }
            addView(caption)
            addView(
                android.widget.ImageView(activity).apply {
                    setImageBitmap(bitmap)
                    adjustViewBounds = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    )
                },
            )
        }
    }

    private fun bindIncomingMessage(activity: Activity, root: View, contactName: String, body: String) {
        root.findViewById<View>(R.id.timestamp).isVisible = false
        root.findViewById<View>(R.id.sim).isVisible = false
        root.findViewById<View>(R.id.simIndex).isVisible = false
        val bodyView = root.findViewById<TextView>(R.id.body)
        bodyView.maxWidth = BubbleUtils.bodyMaxWidthPx(activity)
        bodyView.text = body
        val bubble = root.findViewById<View>(R.id.bubble)
        val night = (activity.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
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
        avatar.threadId = 31L
        avatar.speakerInk = true
        stampInitial(avatar, contactName.first().toString())
    }

    private fun bindOutgoingMessage(activity: Activity, root: View, body: String) {
        root.findViewById<View>(R.id.timestamp).isVisible = false
        root.findViewById<View>(R.id.sim).isVisible = false
        root.findViewById<View>(R.id.simIndex).isVisible = false
        val bodyView = root.findViewById<TextView>(R.id.body)
        bodyView.maxWidth = BubbleUtils.bodyMaxWidthPx(activity)
        bodyView.text = body
        val bubble = root.findViewById<View>(R.id.bubble)
        bubble.setBackgroundResource(R.drawable.message_only)
        bubble.backgroundTintList = ContextCompat.getColorStateList(activity, R.color.bubbleOutgoing)
        val bubbleInk = ContextCompat.getColor(activity, R.color.bubbleOutgoingText)
        bodyView.setTextColor(bubbleInk)
        bodyView.setLinkTextColor(bubbleInk)
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
    }

    private fun bindMonochromeAvatar(
        avatars: GroupAvatarView,
        displayName: String,
        threadId: Long,
        activity: Activity,
    ) {
        avatars.recipients = realmRecipients(activity, displayName, threadId)
        stampInitial(avatars.findViewById(R.id.avatar1), displayName.first().toString())
    }

    private fun stampInitial(avatar: AvatarView, initial: String) {
        val initialView = avatar.findViewById<TextView>(R.id.initial)
        initialView.text = initial
        avatar.findViewById<View>(R.id.icon).visibility = View.GONE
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

    private fun realmRecipients(activity: Activity, name: String, threadId: Long): List<Recipient> {
        return try {
            Realm.init(activity.applicationContext)
            val config = RealmConfiguration.Builder()
                .name("ui-screenshot-${threadId}.realm")
                .inMemory()
                .build()
            val realm = Realm.getInstance(config)
            realm.executeTransaction {
                val contact = it.createObject(Contact::class.java, "ui-$threadId")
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

    fun preferencesForScreenshot(activity: Activity): Preferences = preferences(activity)

    private fun preferences(activity: Activity): Preferences {
        val shared = PreferenceManager.getDefaultSharedPreferences(activity)
        return Preferences(activity, RxSharedPreferences.create(shared), shared)
    }

    private data class RowSpec(
        val title: String,
        val snippet: String,
        val selected: Boolean,
        val threadId: Long,
    )

    fun assertIslandOptionalQuality(file: java.io.File) {
        val distinct = CameraPillIslandVisualCapture.distinctColorCount(file)
        assert(distinct >= 6) { "camera island too flat ($distinct colors)" }
    }
}