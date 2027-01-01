package dev.octoshrimpy.quik.test.ui

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.MainPermissionHintBinding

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

    fun buildFirstLaunchIntro(activity: AppCompatActivity): View {
        val root = activity.layoutInflater.inflate(R.layout.main_permission_intro, null, false)
        UiScreenshotHarness.measureExact(
            root,
            UiScreenshotHarness.SCREEN_WIDTH_PX,
            UiScreenshotHarness.SCREEN_HEIGHT_PX,
        )
        return root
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
}