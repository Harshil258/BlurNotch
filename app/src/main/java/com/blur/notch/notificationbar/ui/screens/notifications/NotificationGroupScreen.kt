package com.blur.notch.notificationbar.ui.screens.notifications

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings
import com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.dialogs.SensitiveContentDialog
import com.blur.notch.notificationbar.ui.island.system.SystemEventType
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.screens.CalendarCountdownRow
import com.blur.notch.notificationbar.ui.screens.StyleThisIslandCard
import com.blur.notch.notificationbar.ui.screens.UnlockAnimationRows
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** W2: the four focused Notifications sub-screens the summary opens. */
enum class NotificationGroup(@StringRes val title: Int, @StringRes val subtitle: Int, val glyph: PillGlyph) {
    MESSAGES(R.string.notif_group_messages, R.string.notif_group_messages_subtitle, PillGlyph.Chat),
    LIVE(R.string.notif_group_live, R.string.notif_group_live_subtitle, PillGlyph.Timer),
    SYSTEM(R.string.notif_group_system, R.string.notif_group_system_subtitle, PillGlyph.Wifi),
    PRIVACY(R.string.notif_group_privacy, R.string.notif_group_privacy_subtitle, PillGlyph.Shield)
}

internal val LOCK_SCREEN_ISLAND_OPTIONS = listOf(
    LockScreenPrivacyPolicy.LOCK_OFF to R.string.notif_lock_off,
    LockScreenPrivacyPolicy.LOCK_COMPACT to R.string.notif_lock_compact,
    LockScreenPrivacyPolicy.LOCK_FULL to R.string.notif_lock_full
)

@Composable
fun NotificationGroupScreen(
    group: NotificationGroup,
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit = {},
    onStyleIsland: () -> Unit = {}
) {
    AppScreen(
        topBar = {
            AppTopBar(title = stringResource(group.title), subtitle = stringResource(group.subtitle), onBack = onBack)
        }
    ) {
        val context = LocalContext.current
        val preferences = remember(context) { AuroraPreferences(context) }
        when (group) {
            NotificationGroup.MESSAGES -> MessagesContent(preferences, onStyleIsland)
            NotificationGroup.LIVE -> LiveContent(preferences, onNavigateToPremium)
            NotificationGroup.SYSTEM -> SystemAlertsContent(preferences)
            NotificationGroup.PRIVACY -> PrivacyContent(preferences, onNavigateToPremium)
        }
    }
}

@Composable
private fun MessagesContent(preferences: AuroraPreferences, onStyleIsland: () -> Unit) {
    val scope = rememberCoroutineScope()
    val autoExpand by preferences.autoExpand.collectAsState(initial = true)
    val previewMs by preferences.notifPreviewMs.collectAsState(initial = AuroraPreferences.DEFAULT_PREVIEW_MS)
    val compactSeconds by preferences.notifCompactDisappearSeconds.collectAsState(initial = 5)
    val swipeToDismiss by preferences.notifSwipeToDismiss.collectAsState(initial = false)
    val gameMode by preferences.notifGameModeAllow.collectAsState(initial = false)
    val expandSilent by preferences.notifExpandSilent.collectAsState(initial = false)

    AppSectionTitle(stringResource(R.string.notif_section_style))
    AppListCard(modifier = Modifier.appReveal(1)) {
        AppSegmented(
            modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
            options = listOf(stringResource(R.string.notif_style_expanded), stringResource(R.string.notif_style_compact)),
            selectedIndex = if (autoExpand) 0 else 1,
            onOptionSelected = { index -> scope.launch { preferences.setAutoExpand(index == 0) } }
        )
    }
    AppSectionSpacer()
    StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))
    AppSectionSpacer()

    AppSectionTitle(stringResource(R.string.notif_section_timing))
    AppListCard(modifier = Modifier.appReveal(2)) {
        AppSlider(
            modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
            title = stringResource(R.string.w4s_preview_time),
            value = previewMs / 1000f,
            valueRange = 2f..10f,
            valueFormatter = { "%.1f s".format(it) },
            onValueChange = { value -> scope.launch { preferences.setNotifPreviewMs((value * 2).roundToInt() * 500) } }
        )
        AppRowDivider()
        AppSlider(
            modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
            title = stringResource(R.string.w4s_compact_delay),
            value = compactSeconds.toFloat(),
            valueRange = 3f..30f,
            valueFormatter = { "${it.roundToInt()} s" },
            onValueChange = { value -> scope.launch { preferences.setNotifCompactDisappearSeconds(value.roundToInt()) } }
        )
    }
    AppFootnote(stringResource(R.string.w4s_long_messages_stay_up_to_6))
    AppSectionSpacer()

    AppSectionTitle(stringResource(R.string.notif_section_behaviour))
    AppListCard(modifier = Modifier.appReveal(3)) {
        AppToggleRow(
            title = stringResource(R.string.w4s_silent_alerts),
            subtitle = stringResource(R.string.w4s_include_low_priority_notifications),
            glyph = PillGlyph.Bell,
            checked = expandSilent,
            onCheckedChange = { scope.launch { preferences.setNotifExpandSilent(it) } }
        )
        AppRowDivider()
        AppToggleRow(
            title = stringResource(R.string.w4s_show_in_games_and_fullscreen),
            subtitle = stringResource(R.string.w4s_keep_the_island_over_fullscreen_video),
            glyph = PillGlyph.Play,
            checked = gameMode,
            onCheckedChange = { scope.launch { preferences.setNotifGameModeAllow(it) } }
        )
        AppRowDivider()
        AppToggleRow(
            title = stringResource(R.string.w4s_also_clear_from_notification_shade),
            subtitle = stringResource(R.string.w4s_closing_a_notification_on_the_island),
            glyph = PillGlyph.Close,
            checked = swipeToDismiss,
            onCheckedChange = { scope.launch { preferences.setNotifSwipeToDismiss(it) } }
        )
    }
    AppSectionSpacer()
    AppsSection(preferences)
}

@Composable
private fun AppsSection(preferences: AuroraPreferences) {
    val scope = rememberCoroutineScope()
    val blockedPackages by preferences.blockedNotificationPackages.collectAsState(initial = emptySet())
    var searchQuery by remember { mutableStateOf("") }

    AppSectionTitle(stringResource(R.string.notif_section_apps))
    AppSearchField(query = searchQuery, onQueryChange = { searchQuery = it }, placeholder = stringResource(R.string.gesture_search_apps))
    Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
    val filteredApps = popularApps.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.packageName.contains(searchQuery, ignoreCase = true)
    }
    AppListCard(modifier = Modifier.appReveal(4)) {
        if (filteredApps.isEmpty()) {
            AppText(
                text = stringResource(R.string.w4s_no_apps_match, searchQuery),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textTertiary,
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
            )
        }
        filteredApps.forEachIndexed { index, app ->
            if (index > 0) AppRowDivider()
            val isAllowed = app.packageName !in blockedPackages
            AppToggleRow(
                title = app.name,
                subtitle = if (isAllowed) stringResource(R.string.w4s_allowed) else stringResource(R.string.w4s_muted),
                glyph = app.glyph,
                checked = isAllowed,
                onCheckedChange = { allowed -> scope.launch { preferences.setNotificationPackageBlocked(app.packageName, !allowed) } }
            )
        }
    }
    if (blockedPackages.isNotEmpty()) {
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        AppButton(
            text = stringResource(R.string.w4s_allow_all_apps),
            glyph = PillGlyph.Reset,
            style = AppButtonStyle.Secondary,
            onClick = { scope.launch { preferences.clearAllBlockedNotificationPackages() } }
        )
    }
}

@Composable
private fun LiveContent(preferences: AuroraPreferences, onNavigateToPremium: () -> Unit) {
    val scope = rememberCoroutineScope()
    val hideSourceApp by preferences.hideSourceApp.collectAsState(initial = true)
    val moreLiveUpdates by preferences.moreLiveUpdates.collectAsState(initial = true)
    val s by preferences.liveActivityAlertSettings.collectAsState(initial = LiveActivityAlertSettings())

    AppSectionTitle(stringResource(R.string.notif_section_live_behaviour))
    AppListCard(modifier = Modifier.appReveal(1)) {
        AppToggleRow(
            title = stringResource(R.string.settings_hide_source_app),
            subtitle = stringResource(R.string.settings_hide_source_app_subtitle),
            glyph = PillGlyph.Expand,
            checked = hideSourceApp,
            onCheckedChange = { scope.launch { preferences.setHideSourceApp(it) } }
        )
        AppRowDivider()
        AppToggleRow(
            title = stringResource(R.string.settings_more_live_updates),
            subtitle = stringResource(R.string.settings_more_live_updates_subtitle),
            glyph = PillGlyph.Sparkles,
            checked = moreLiveUpdates,
            onCheckedChange = { scope.launch { preferences.setMoreLiveUpdates(it) } }
        )
        AppRowDivider()
        CalendarCountdownRow(onNavigateToPremium = onNavigateToPremium)
    }
    AppSectionSpacer()

    AppSectionTitle(stringResource(R.string.notif_section_live_families))
    AppListCard(modifier = Modifier.appReveal(2)) {
        val rows = listOf(
            ToggleSpec(stringResource(R.string.w4s_maps_navigation), stringResource(R.string.w4s_turn_by_turn_directions), PillGlyph.Maps, s.mapsNavigation, preferences::setLiveAlertMapsNav),
            ToggleSpec(stringResource(R.string.w4s_alarms), stringResource(R.string.w4s_ringing_and_upcoming_alarms), PillGlyph.Bell, s.alarm, preferences::setLiveAlertAlarm),
            ToggleSpec(stringResource(R.string.w4s_countdown_timers), stringResource(R.string.w4s_time_left_on_running_timers), PillGlyph.Timer, s.timer, preferences::setLiveAlertTimer),
            ToggleSpec(stringResource(R.string.w4s_stopwatches), stringResource(R.string.w4s_elapsed_time_while_running), PillGlyph.Stopwatch, s.stopwatch, preferences::setLiveAlertStopwatch),
            ToggleSpec(stringResource(R.string.w4s_screen_recording), stringResource(R.string.w4s_recording_time_and_stop_button), PillGlyph.Record, s.screenRecording, preferences::setLiveAlertScreenRec),
            ToggleSpec(stringResource(R.string.w4s_voice_recording), stringResource(R.string.w4s_recording_time_and_stop_button), PillGlyph.Microphone, s.voiceRecording, preferences::setLiveAlertVoiceRec),
            ToggleSpec(stringResource(R.string.settings_transfers), stringResource(R.string.settings_transfers_subtitle),
                PillGlyph.NavigationStraight, s.transfers, preferences::setLiveAlertDownload),
        )
        rows.forEachIndexed { index, row ->
            if (index > 0) AppRowDivider()
            AppToggleRow(
                title = row.title,
                subtitle = row.subtitle,
                glyph = row.glyph,
                checked = row.checked,
                onCheckedChange = { scope.launch { row.set(it) } }
            )
        }
    }
}

@Composable
private fun SystemAlertsContent(preferences: AuroraPreferences) {
    val scope = rememberCoroutineScope()
    val s by preferences.liveActivityAlertSettings.collectAsState(initial = LiveActivityAlertSettings())
    val privacyDot by preferences.liveAlertPrivacyDot.collectAsState(initial = true)
    val quietInDnd by preferences.quietDeviceAlertsInDnd.collectAsState(initial = true)
    val onlyUnlocked by preferences.deviceAlertsOnlyUnlocked.collectAsState(initial = emptySet())

    // type = SystemEventType gated in SystemEventMonitor; null = no "Only when unlocked" (not published there).
    val rows = listOf(
        SystemAlertRow(R.string.island_event_wifi, R.string.settings_wifi_subtitle, PillGlyph.Wifi, s.wifi, preferences::setLiveAlertWifi, SystemEventType.WIFI),
        SystemAlertRow(R.string.island_event_vpn, R.string.settings_vpn_subtitle, PillGlyph.Shield, s.vpn, preferences::setLiveAlertVpn, SystemEventType.VPN),
        SystemAlertRow(R.string.island_event_usb, R.string.settings_usb_subtitle, PillGlyph.Link, s.usb, preferences::setLiveAlertUsb, SystemEventType.USB),
        SystemAlertRow(R.string.island_event_usb_device, R.string.settings_usb_device_subtitle, PillGlyph.Link, s.usbDevice, preferences::setLiveAlertUsbDevice, SystemEventType.USB_DEVICE),
        SystemAlertRow(R.string.island_event_headphones, R.string.settings_headphones_subtitle, PillGlyph.Earbuds, s.headphones, preferences::setLiveAlertHeadphones, SystemEventType.HEADPHONES),
        SystemAlertRow(R.string.settings_earbud_battery, R.string.settings_earbud_battery_subtitle, PillGlyph.Bluetooth, s.earbudBattery, preferences::setLiveAlertEarbudBattery, null),
        SystemAlertRow(R.string.settings_bluetooth_low, R.string.settings_bluetooth_low_subtitle, PillGlyph.Earbuds, s.bluetoothLow, preferences::setLiveAlertBluetoothLow, SystemEventType.BLUETOOTH_LOW),
        SystemAlertRow(R.string.island_event_battery_saver, R.string.settings_battery_saver_subtitle, PillGlyph.Battery, s.batterySaver, preferences::setLiveAlertBatterySaver, SystemEventType.BATTERY_SAVER),
        SystemAlertRow(R.string.island_event_battery_full, R.string.settings_battery_full_subtitle, PillGlyph.Charging, s.batteryFull, preferences::setLiveAlertBatteryFull, SystemEventType.BATTERY_FULL),
        SystemAlertRow(R.string.island_event_rotation_lock, R.string.settings_rotation_lock_subtitle, PillGlyph.Rotate, s.rotationLock, preferences::setLiveAlertRotationLock, SystemEventType.ROTATION_LOCK),
        SystemAlertRow(R.string.island_event_location, R.string.settings_location_subtitle, PillGlyph.Location, s.location, preferences::setLiveAlertLocation, SystemEventType.LOCATION),
        SystemAlertRow(R.string.island_event_signal, R.string.settings_signal_subtitle, PillGlyph.Cellular, s.signal, preferences::setLiveAlertSignal, SystemEventType.SIGNAL),
        SystemAlertRow(R.string.settings_app_installed, R.string.settings_app_installed_subtitle, PillGlyph.Check, s.appInstalled, preferences::setLiveAlertAppInstalled, SystemEventType.APP_INSTALLED),
        SystemAlertRow(R.string.settings_app_removed, R.string.settings_app_removed_subtitle, PillGlyph.Trash, s.appRemoved, preferences::setLiveAlertAppRemoved, SystemEventType.APP_REMOVED),
        SystemAlertRow(R.string.settings_privacy_dot, R.string.settings_privacy_dot_subtitle, PillGlyph.Camera, privacyDot, preferences::setLiveAlertPrivacyDot, null),
    )

    AppSectionTitle(stringResource(R.string.notif_section_alerts))
    AppListCard(modifier = Modifier.appReveal(1)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) AppRowDivider()
            AppToggleRow(
                title = stringResource(row.title),
                subtitle = stringResource(row.subtitle),
                glyph = row.glyph,
                checked = row.checked,
                onCheckedChange = { scope.launch { row.set(it) } }
            )
        }
    }
    AppSectionSpacer()

    AppSectionTitle(stringResource(R.string.notif_section_focus))
    AppListCard(modifier = Modifier.appReveal(2)) {
        // D-123: one switch for the whole card; camera / mic dots always pass.
        AppToggleRow(
            title = stringResource(R.string.settings_quiet_in_dnd),
            subtitle = stringResource(R.string.settings_quiet_in_dnd_subtitle),
            glyph = PillGlyph.Moon,
            checked = quietInDnd,
            onCheckedChange = { scope.launch { preferences.setQuietDeviceAlertsInDnd(it) } }
        )
    }
    AppSectionSpacer()

    // W3: per alert, default off; only alerts that are on can be held back.
    AppSectionTitle(stringResource(R.string.notif_section_only_unlocked))
    val lockable = rows.filter { it.type != null && it.checked }
    AppListCard(modifier = Modifier.appReveal(3)) {
        if (lockable.isEmpty()) {
            AppText(
                text = stringResource(R.string.notif_only_unlocked_empty),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textTertiary,
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
            )
        }
        lockable.forEachIndexed { index, row ->
            if (index > 0) AppRowDivider()
            val name = row.type!!.name
            val on = name in onlyUnlocked
            AppToggleRow(
                title = stringResource(row.title),
                subtitle = stringResource(if (on) R.string.notif_only_unlocked_on else R.string.notif_only_unlocked_off),
                glyph = PillGlyph.Lock,
                checked = on,
                onCheckedChange = { scope.launch { preferences.setDeviceAlertOnlyUnlocked(name, it) } }
            )
        }
    }
    AppFootnote(stringResource(R.string.notif_only_unlocked_footnote))
}

@Composable
private fun PrivacyContent(preferences: AuroraPreferences, onNavigateToPremium: () -> Unit) {
    val scope = rememberCoroutineScope()
    val hideSensitive by preferences.hideSensitiveContent.collectAsState(initial = true)
    val showWhileDnd by preferences.notifShowWhileDnd.collectAsState(initial = false)
    val lockScreenIsland by preferences.lockScreenIsland.collectAsState(initial = LockScreenPrivacyPolicy.LOCK_COMPACT)
    var showSensitiveDialog by remember { mutableStateOf(false) }

    AppSectionTitle(stringResource(R.string.notif_section_content))
    AppListCard(modifier = Modifier.appReveal(1)) {
        AppToggleRow(
            title = stringResource(R.string.w4s_hide_sensitive_content),
            subtitle = stringResource(R.string.w4s_hide_messages_and_codes_while_locked),
            glyph = PillGlyph.Shield,
            checked = hideSensitive,
            onCheckedChange = { scope.launch { preferences.setHideSensitiveContent(it) } },
            onInfoClick = { showSensitiveDialog = true }
        )
        AppRowDivider()
        AppToggleRow(
            title = stringResource(R.string.w4s_show_during_do_not_disturb),
            subtitle = stringResource(R.string.w4s_allow_urgent_alerts),
            glyph = PillGlyph.Moon,
            checked = showWhileDnd,
            onCheckedChange = { scope.launch { preferences.setNotifShowWhileDnd(it) } }
        )
    }
    AppSectionSpacer()

    AppSectionTitle(stringResource(R.string.notif_section_lock_screen))
    AppListCard(modifier = Modifier.appReveal(2)) {
        AppSegmented(
            modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
            options = LOCK_SCREEN_ISLAND_OPTIONS.map { stringResource(it.second) },
            selectedIndex = LOCK_SCREEN_ISLAND_OPTIONS.indexOfFirst { it.first == lockScreenIsland }.coerceAtLeast(0),
            onOptionSelected = { index -> scope.launch { preferences.setLockScreenIsland(LOCK_SCREEN_ISLAND_OPTIONS[index].first) } }
        )
        AppRowDivider()
        UnlockAnimationRows(onNavigateToPremium = onNavigateToPremium)
    }

    if (showSensitiveDialog) {
        SensitiveContentDialog(
            onDismiss = { showSensitiveDialog = false },
            onEnableMasking = {
                scope.launch { preferences.setHideSensitiveContent(true) }
                showSensitiveDialog = false
            }
        )
    }
}

private class ToggleSpec(
    val title: String,
    val subtitle: String,
    val glyph: PillGlyph,
    val checked: Boolean,
    val set: suspend (Boolean) -> Unit
)

private class SystemAlertRow(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val glyph: PillGlyph,
    val checked: Boolean,
    val set: suspend (Boolean) -> Unit,
    val type: SystemEventType?
)

private data class AppNotificationItem(val name: String, val packageName: String, val glyph: PillGlyph)

private val popularApps = listOf(
    AppNotificationItem("WhatsApp", "com.whatsapp", PillGlyph.Chat),
    AppNotificationItem("Instagram", "com.instagram.android", PillGlyph.Sparkles),
    AppNotificationItem("Telegram", "org.telegram.messenger", PillGlyph.Chat),
    AppNotificationItem("Google Messages", "com.google.android.apps.messaging", PillGlyph.Chat),
    AppNotificationItem("Gmail", "com.google.android.gm", PillGlyph.Bell),
    AppNotificationItem("Google Pay", "com.google.android.apps.nbu.paisa.user", PillGlyph.Shield),
    AppNotificationItem("PhonePe", "com.phonepe.app", PillGlyph.Shield),
    AppNotificationItem("Paytm", "net.one97.paytm", PillGlyph.Shield),
    AppNotificationItem("Spotify", "com.spotify.music", PillGlyph.Music),
    AppNotificationItem("YouTube", "com.google.android.youtube", PillGlyph.Play)
)
