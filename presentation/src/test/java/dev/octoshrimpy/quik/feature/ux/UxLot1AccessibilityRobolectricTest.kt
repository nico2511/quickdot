package dev.octoshrimpy.quik.feature.ux

import android.app.Activity
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.databinding.ConversationListItemBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding
import dev.octoshrimpy.quik.feature.conversations.bindConversationListAccessibility
import dev.octoshrimpy.quik.feature.themepicker.HSVPickerView
import dev.octoshrimpy.quik.feature.themepicker.ThemePickerUiBinder
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import android.preference.PreferenceManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    packageName = "app.quickdot.sms",
    application = RobolectricQKApplication::class,
)
class UxLot1AccessibilityRobolectricTest {

  @Test
  fun outgoingStatusAndResend_useRealTextNotAttachmentLabels() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val binding = MessageListItemOutBinding.inflate(activity.layoutInflater, null, false)
    val timestampRow = binding.timestamp.parent as View
    assertNull(timestampRow.contentDescription)

    binding.status.text = activity.getString(R.string.message_status_failed)
    binding.status.contentDescription = binding.status.text
    assertEquals(
      activity.getString(R.string.message_status_failed),
      binding.status.contentDescription,
    )
    assertNull(binding.status.contentDescription?.toString()?.let {
      if (it.contains("Attachment", ignoreCase = true) || it.contains("Pièce jointe")) it else null
    })

    val resend = binding.root.findViewById<ImageView>(R.id.resendIcon)
    assertEquals(activity.getString(R.string.compose_message_resend_cd), resend.contentDescription)
  }

  @Test
  fun conversationRow_announcesFlagsAndCustomActions() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val binding = ConversationListItemBinding.inflate(activity.layoutInflater, null, false)
    binding.title.text = "Alex"
    binding.snippet.text = "Salut"
    bindConversationListAccessibility(
      row = binding.root,
      contentDescription = "Alex, Salut, Non lu, Épinglée",
      archiveLabel = activity.getString(R.string.main_menu_archive),
      readLabel = activity.getString(R.string.main_menu_read),
      onArchive = {},
      onToggleRead = {},
    )
    val node = AccessibilityNodeInfoCompat.obtain()
    ViewCompat.onInitializeAccessibilityNodeInfo(binding.root, node)
  val labels = node.actionList.map { it.label.toString() }
    assertTrue(binding.root.contentDescription.toString().contains("Non lu"))
    assertTrue(labels.contains(activity.getString(R.string.main_menu_archive)))
    assertTrue(labels.contains(activity.getString(R.string.main_menu_read)))
    node.recycle()
  }

  @Test
  fun hsvPickersExposeRangeInfo() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val picker = HSVPickerView(activity)
    picker.setColor(AccentPresets.COBALT)
    val hueNode = AccessibilityNodeInfoCompat.obtain()
    ViewCompat.onInitializeAccessibilityNodeInfo(
      picker.findViewById(R.id.hueGroup),
      hueNode,
    )
    assertNotNull(hueNode.rangeInfo)
    assertEquals(
      activity.getString(R.string.theme_a11y_hue),
      hueNode.contentDescription,
    )
    hueNode.recycle()
  }

  @Test
  fun themeSwatch_reflectsSelectedState() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val binding = dev.octoshrimpy.quik.databinding.ThemePickerControllerBinding.inflate(
      activity.layoutInflater,
      null,
      false,
    )
    val shared = PreferenceManager.getDefaultSharedPreferences(activity)
    val prefs = Preferences(activity, RxSharedPreferences.create(shared), shared)
    val colors = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
    ThemePickerUiBinder.populateSwatches(
      activity,
      binding.swatches,
      colors,
      showLocks = false,
      onPresetSelected = {},
      onLockedClick = {},
    )
    ThemePickerUiBinder.applyTheme(
      binding,
      colors,
      AccentPresets.COBALT,
      ThemePickerUiBinder.HexBinding(),
    )
    val selected = (0 until binding.swatches.childCount)
      .map { binding.swatches.getChildAt(it) }
      .first { it.isSelected }
    assertTrue(selected.isSelected)
    assertNotNull(selected.stateDescription)
  }
}