package dev.octoshrimpy.quik.feature.main

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainPermissionUiTest {

    @Test
    fun introHiddenAfterAcknowledged() {
        assertFalse(
            MainPermissionUi.shouldShowPermissionIntro(
                introAcknowledged = true,
                defaultSms = false,
                smsPermission = false,
                contactPermission = false,
                notificationPermission = false,
                notificationHintDismissed = false,
            ),
        )
    }

    @Test
    fun introVisibleWhenSetupIncomplete() {
        assertTrue(
            MainPermissionUi.shouldShowPermissionIntro(
                introAcknowledged = false,
                defaultSms = false,
                smsPermission = true,
                contactPermission = true,
                notificationPermission = true,
                notificationHintDismissed = false,
            ),
        )
    }

    @Test
    fun permanentDenialOpensSettings() {
        assertTrue(
            MainPermissionUi.needsAppSettingsForPermission(
                granted = false,
                hasAskedBefore = true,
                canShowSystemRationale = false,
            ),
        )
        assertFalse(
            MainPermissionUi.needsAppSettingsForPermission(
                granted = false,
                hasAskedBefore = false,
                canShowSystemRationale = false,
            ),
        )
    }

    @Test
    fun snackbarOpensSettingsForSmsDenial() {
        assertTrue(
            MainPermissionUi.snackbarButtonOpensSettings(
                defaultSms = true,
                smsPermission = false,
                contactPermission = true,
                notificationPermission = true,
                smsNeedsSettings = true,
                contactsNeedsSettings = false,
                hasAskedForNotification = false,
            ),
        )
    }
}