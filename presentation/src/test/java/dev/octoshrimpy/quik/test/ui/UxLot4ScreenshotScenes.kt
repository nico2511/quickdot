package dev.octoshrimpy.quik.test.ui

import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.databinding.MainPermissionHintBinding
import dev.octoshrimpy.quik.databinding.MainPermissionIntroBinding
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.ProBillingHook
import dev.octoshrimpy.quik.util.textColorOnAccent
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint

object UxLot4ScreenshotScenes {

    /** Master state: default-SMS hint band only (no intro overlay). */
    fun buildFirstLaunchBefore(activity: AppCompatActivity): View {
        val root = activity.layoutInflater.inflate(R.layout.main_permission_hint, null, false)
        val binding = MainPermissionHintBinding.bind(root)
        binding.snackbarTitle.setText(R.string.main_default_sms_title)
        binding.snackbarMessage.setText(R.string.main_default_sms_message)
        binding.snackbarButton.setText(R.string.main_default_sms_change)
        binding.snackbarDismiss.isVisible = false
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    fun buildFirstLaunchIntro(
        activity: AppCompatActivity,
        heightPx: Int = UiScreenshotHarness.SCREEN_HEIGHT_PX,
    ): View {
        val binding = MainPermissionIntroBinding.inflate(activity.layoutInflater, null, false)
        paintIntroChrome(activity, binding)
        UiScreenshotHarness.measureExact(
            binding.root,
            UiScreenshotHarness.SCREEN_WIDTH_PX,
            heightPx,
        )
        return binding.root
    }

    private fun paintIntroChrome(activity: AppCompatActivity, binding: MainPermissionIntroBinding) {
        val prefs = QuickdotUiScreenshotScenes.preferencesForScreenshot(activity)
        prefs.theme().set(AccentPresets.COBALT)
        val accent = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement())).accentColor()
        binding.introContinue.setBackgroundTint(accent)
        binding.introContinue.setTextColor(textColorOnAccent(accent))
        binding.introTitle.setTextColor(activity.resolveThemeColor(android.R.attr.textColorPrimary))
    }

    fun buildPermissionOpenSettings(activity: AppCompatActivity): View {
        val root = activity.layoutInflater.inflate(R.layout.main_permission_hint, null, false)
        val binding = MainPermissionHintBinding.bind(root)
        binding.snackbarTitle.setText(R.string.main_permission_required)
        binding.snackbarMessage.setText(R.string.main_permission_sms)
        binding.snackbarButton.setText(R.string.main_permission_open_settings)
        binding.snackbarDismiss.isVisible = false
        UiScreenshotHarness.measureExactWidth(root, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return root
    }

    fun buildProRecapPlayLocked(activity: AppCompatActivity): View =
        QuickdotUiScreenshotMoreScenes.buildProRecapPlayLocked(activity)

    fun buildConversationSwipe(activity: AppCompatActivity, variant: UiScreenshotHarness.ThemeVariant): View =
        UxLot4SwipeCapture.renderSwipedRow(activity, variant)

    fun buildDrawerInboxActive(activity: AppCompatActivity, legacyForegroundBug: Boolean): View {
        val root = activity.layoutInflater.inflate(R.layout.drawer_view, null, false)
        val inbox = root.findViewById<View>(R.id.inbox)
        val inboxIcon = root.findViewById<ImageView>(R.id.inboxIcon)
        inbox.isActivated = true
        if (legacyForegroundBug) {
            val out = TypedValue()
            activity.theme.resolveAttribute(android.R.attr.selectableItemBackground, out, true)
            inbox.foreground = ContextCompat.getDrawable(activity, out.resourceId)
        }
        val prefs = QuickdotUiScreenshotScenes.preferencesForScreenshot(activity)
        prefs.theme().set(AccentPresets.COBALT)
        val accent = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement())).accentColor()
        tintDrawerAccentMarks(root, accent)
        val states = arrayOf(
            intArrayOf(android.R.attr.state_activated),
            intArrayOf(-android.R.attr.state_activated),
        )
        inboxIcon.imageTintList = ColorStateList(
            states,
            intArrayOf(
                activity.resolveThemeColor(android.R.attr.textColorPrimary),
                activity.resolveThemeColor(android.R.attr.textColorSecondary),
            ),
        )
        val drawerWidth = (320 * activity.resources.displayMetrics.density).toInt()
        UiScreenshotHarness.measureExact(root, drawerWidth, (UiScreenshotHarness.SCREEN_HEIGHT_PX * 0.92f).toInt())
        return root
    }

    private fun tintDrawerAccentMarks(root: View, color: Int) {
        if (root.tag == "accentMark") {
            root.backgroundTintList = ColorStateList.valueOf(color)
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                tintDrawerAccentMarks(root.getChildAt(i), color)
            }
        }
    }
}