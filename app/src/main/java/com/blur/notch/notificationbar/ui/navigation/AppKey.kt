package com.blur.notch.notificationbar.ui.navigation

import com.blur.notch.notificationbar.data.model.StartupRoute
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.ui.screens.BlacklistMode
import com.blur.notch.notificationbar.ui.screens.notifications.NotificationGroup
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppKey : NavKey {
    @Serializable data object LanguageSelection : AppKey
    @Serializable data object Onboarding : AppKey
    @Serializable data object SetupPermission : AppKey
    @Serializable data object MainHub : AppKey
    @Serializable data object ActionIslandEditor : AppKey

    @Serializable data object Premium : AppKey
    @Serializable data object DisplaySettings : AppKey
    @Serializable data object Language : AppKey
    @Serializable data object NotificationSettings : AppKey
    /** W2: one focused sub-screen of Notifications. */
    @Serializable data class NotificationGroupSettings(val group: NotificationGroup) : AppKey
    @Serializable data object MusicSettings : AppKey
    @Serializable data object CallSettings : AppKey
    @Serializable data object BatterySettings : AppKey
    @Serializable data object SoundSettings : AppKey
    @Serializable data object ThemeSettings : AppKey
    @Serializable data object QuickControl : AppKey
    @Serializable data object PermissionHub : AppKey
    @Serializable data object ComponentGallery : AppKey
    @Serializable data object About : AppKey
    @Serializable data object Feedback : AppKey
    @Serializable data object Gestures : AppKey
    @Serializable data object HideInApps : AppKey
    @Serializable data object BatteryOptimization : AppKey
    @Serializable data object BluetoothSettings : AppKey
    @Serializable data object WeatherSettings : AppKey
    @Serializable data object OtherNotchSettings : AppKey
    @Serializable data object FAQ : AppKey
    @Serializable data object HelpGuide : AppKey
    @Serializable data object OrderTracking : AppKey
    @Serializable data object GiveUsTreat : AppKey
    @Serializable data object ReferralProgram : AppKey
    @Serializable data class AppBlacklist(val mode: BlacklistMode) : AppKey
    @Serializable data object StyleStudio : AppKey
    /** Null family = the global style. */
    @Serializable data class StyleEditor(val family: StyleFamily? = null) : AppKey
    /** D-90: [source] is the analytics source (first_activation, display_settings, home_tip). */
    @Serializable data class CameraAlignment(val source: String) : AppKey
}

fun startupStack(route: StartupRoute): List<AppKey> = when (route) {
    StartupRoute.LANGUAGE_SELECTION -> listOf(AppKey.LanguageSelection)
    StartupRoute.ONBOARDING -> listOf(AppKey.Onboarding)
    StartupRoute.MAIN_HUB -> listOf(AppKey.MainHub)
    StartupRoute.ACTION_ISLAND_EDITOR -> listOf(AppKey.MainHub, AppKey.ActionIslandEditor)
}

// Same analytics names the enum routes reported; null = the hub reports its own tab.
fun AppKey.screenName(): String? = when (this) {
    AppKey.MainHub -> null
    AppKey.LanguageSelection -> "language_selection"
    AppKey.Onboarding -> "onboarding"
    AppKey.SetupPermission -> "permission_hub"
    AppKey.ActionIslandEditor -> "action_island_editor"
    AppKey.StyleStudio -> "style_studio"
    is AppKey.StyleEditor -> "style_editor"
    is AppKey.CameraAlignment -> "camera_alignment"
    is AppKey.NotificationGroupSettings -> "subscreen_notifications_${group.name.lowercase()}"
    is AppKey.AppBlacklist -> if (mode == BlacklistMode.NOTIFICATIONS) {
        "subscreen_blockednotificationapps"
    } else {
        "subscreen_blockedmusicapps"
    }
    else -> "subscreen_${toString().lowercase()}"
}

// App-open ads stay off in the setup flow, the editors (overlay + style) and screens that send the user to system Settings.
val AppKey.blocksAppOpenAd: Boolean
    get() = this == AppKey.LanguageSelection || this == AppKey.Onboarding ||
        this == AppKey.SetupPermission || this == AppKey.ActionIslandEditor || this == AppKey.Premium ||
        this == AppKey.PermissionHub || this == AppKey.BatteryOptimization ||
        this == AppKey.StyleStudio || this is AppKey.StyleEditor || this is AppKey.CameraAlignment

fun MutableList<NavKey>.openOrBringForward(key: AppKey) {
    val index = indexOf(key)
    if (index >= 0 && index == lastIndex) return
    if (index >= 0) removeAt(index)
    add(key)
}

fun MutableList<NavKey>.resetTo(key: AppKey) {
    add(key)
    while (size > 1) removeAt(0)
}

fun MutableList<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}
