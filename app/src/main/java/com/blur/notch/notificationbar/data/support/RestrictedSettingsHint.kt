package com.blur.notch.notificationbar.data.support

/**
 * P1-12: Android 13+ greys out Accessibility for apps installed outside an app store ("restricted
 * setting"). After a try that left the service off, setup explains how to allow it.
 */
object RestrictedSettingsHint {
    private const val PLAY_STORE = "com.android.vending"
    private const val TIRAMISU = 33

    fun shows(sdk: Int, triedAccessibility: Boolean, accessibilityOn: Boolean, installer: String?): Boolean =
        sdk >= TIRAMISU && triedAccessibility && !accessibilityOn && installer != PLAY_STORE
}
