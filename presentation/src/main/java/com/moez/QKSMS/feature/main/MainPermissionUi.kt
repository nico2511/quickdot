package dev.octoshrimpy.quik.feature.main

/**
 * Pure helpers for the main-screen permission intro and banner button label.
 */
object MainPermissionUi {

    fun shouldShowPermissionIntro(
        introAcknowledged: Boolean,
        defaultSms: Boolean,
        smsPermission: Boolean,
        contactPermission: Boolean,
        notificationPermission: Boolean,
        notificationHintDismissed: Boolean,
    ): Boolean {
        if (introAcknowledged) return false
        val needsSetup = !defaultSms ||
            !smsPermission ||
            !contactPermission ||
            (!notificationPermission && !notificationHintDismissed)
        return needsSetup
    }

    fun needsAppSettingsForPermission(
        granted: Boolean,
        hasAskedBefore: Boolean,
        canShowSystemRationale: Boolean,
    ): Boolean = !granted && hasAskedBefore && !canShowSystemRationale

    fun snackbarButtonOpensSettings(
        defaultSms: Boolean,
        smsPermission: Boolean,
        contactPermission: Boolean,
        notificationPermission: Boolean,
        smsNeedsSettings: Boolean,
        contactsNeedsSettings: Boolean,
        hasAskedForNotification: Boolean,
    ): Boolean = when {
        !defaultSms -> false
        !smsPermission -> smsNeedsSettings
        !contactPermission -> contactsNeedsSettings
        !notificationPermission -> hasAskedForNotification
        else -> false
    }
}