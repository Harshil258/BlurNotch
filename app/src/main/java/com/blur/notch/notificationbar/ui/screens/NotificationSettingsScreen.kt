package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.dialogs.ResetConfirmationDialog
import com.blur.notch.notificationbar.ui.dialogs.SensitiveContentDialog
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.blur.notch.notificationbar.ui.kit.AppNavRow

private val LOCK_SCREEN_ISLAND_OPTIONS = listOf(
    LockScreenPrivacyPolicy.LOCK_OFF to "Off",
    LockScreenPrivacyPolicy.LOCK_COMPACT to "Compact only",
    LockScreenPrivacyPolicy.LOCK_FULL to "Full"
)

@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit = {},
    onStyleIsland: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }

    // Core preferences
    val autoExpand by preferences.autoExpand.collectAsState(initial = true)

    // Reference settings parity preferences
    val notifShowWhileDnd by preferences.notifShowWhileDnd.collectAsState(initial = false)
    val hideSensitiveContent by preferences.hideSensitiveContent.collectAsState(initial = true)
    val notifCompactDisappearSeconds by preferences.notifCompactDisappearSeconds.collectAsState(initial = 5)
    val notifPreviewMs by preferences.notifPreviewMs.collectAsState(initial = AuroraPreferences.DEFAULT_PREVIEW_MS)
    val notifSwipeToDismiss by preferences.notifSwipeToDismiss.collectAsState(initial = false)
    val lockScreenIsland by preferences.lockScreenIsland.collectAsState(initial = LockScreenPrivacyPolicy.LOCK_COMPACT)
    val notifGameModeAllow by preferences.notifGameModeAllow.collectAsState(initial = false)
    val notifExpandSilent by preferences.notifExpandSilent.collectAsState(initial = false)
    val liveAlertMapsNav by preferences.liveAlertMapsNav.collectAsState(initial = true)
    val liveAlertAlarm by preferences.liveAlertAlarm.collectAsState(initial = true)
    val liveAlertTimer by preferences.liveAlertTimer.collectAsState(initial = true)
    val liveAlertStopwatch by preferences.liveAlertStopwatch.collectAsState(initial = true)
    val liveAlertScreenRec by preferences.liveAlertScreenRec.collectAsState(initial = true)
    val liveAlertVoiceRec by preferences.liveAlertVoiceRec.collectAsState(initial = true)
    val hideSourceApp by preferences.hideSourceApp.collectAsState(initial = true)
    val moreLiveUpdates by preferences.moreLiveUpdates.collectAsState(initial = true)
    val alertSettings by preferences.liveActivityAlertSettings.collectAsState(
        initial = com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings()
    )
    val privacyDot by preferences.liveAlertPrivacyDot.collectAsState(initial = true)
    val quietInDnd by preferences.quietDeviceAlertsInDnd.collectAsState(initial = true)

    var isSimulating by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showNotificationDisclosure by remember { mutableStateOf(false) }
    var showSensitiveContentDialog by remember { mutableStateOf(false) }

    val isExpandedPreview = autoExpand || isSimulating
    val stageTargetHeight = if (isExpandedPreview) 156.dp else 116.dp
    val previewNotifications = remember(context.packageName) {
        listOf(
            NotificationInfo(
                id = "notification_settings_preview",
                packageName = context.packageName,
                appName = "Messages",
                title = "Alex",
                text = "See you at 6?"
            )
        )
    }

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Notifications",
                subtitle = "Alerts and popup style",
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle("Notification style")
        AppListCard {
            AppSegmented(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                options = listOf("Expanded", "Compact"),
                selectedIndex = if (autoExpand) 0 else 1,
                onOptionSelected = { index -> scope.launch { preferences.setAutoExpand(index == 0) } }
            )
        }
        AppSectionSpacer()
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = if (isExpandedPreview) "Expanded" else "Compact",
            targetHeight = stageTargetHeight
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = if (isExpandedPreview) IslandDemoState.NotificationExpanded
                    else IslandDemoState.NotificationCompact,
                    notifications = previewNotifications
                )
            }
        }

        AppSectionSpacer()
        StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))
        AppSectionSpacer()

        AppSectionTitle("Ongoing activity alerts")
        AppListCard(modifier = Modifier.appReveal(2)) {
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
            AppRowDivider()
            AppToggleRow(
                title = "Maps navigation",
                subtitle = "Turn-by-turn directions",
                glyph = PillGlyph.Maps,
                checked = liveAlertMapsNav,
                onCheckedChange = { scope.launch { preferences.setLiveAlertMapsNav(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Alarms",
                subtitle = "Ringing and upcoming alarms",
                glyph = PillGlyph.Bell,
                checked = liveAlertAlarm,
                onCheckedChange = { scope.launch { preferences.setLiveAlertAlarm(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Countdown timers",
                subtitle = "Time left on running timers",
                glyph = PillGlyph.Timer,
                checked = liveAlertTimer,
                onCheckedChange = { scope.launch { preferences.setLiveAlertTimer(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Stopwatches",
                subtitle = "Elapsed time while running",
                glyph = PillGlyph.Stopwatch,
                checked = liveAlertStopwatch,
                onCheckedChange = { scope.launch { preferences.setLiveAlertStopwatch(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Screen recording",
                subtitle = "Recording time and stop button",
                glyph = PillGlyph.Record,
                checked = liveAlertScreenRec,
                onCheckedChange = { scope.launch { preferences.setLiveAlertScreenRec(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Voice recording",
                subtitle = "Recording time and stop button",
                glyph = PillGlyph.Microphone,
                checked = liveAlertVoiceRec,
                onCheckedChange = { scope.launch { preferences.setLiveAlertVoiceRec(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.settings_transfers),
                subtitle = stringResource(R.string.settings_transfers_subtitle),
                glyph = PillGlyph.NavigationStraight,
                checked = alertSettings.transfers,
                onCheckedChange = { scope.launch { preferences.setLiveAlertDownload(it) } }
            )
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.settings_system_alerts))
        AppListCard(modifier = Modifier.appReveal(2)) {
            val rows = listOf(
                SystemAlertRow(R.string.island_event_wifi, R.string.settings_wifi_subtitle, PillGlyph.Wifi, alertSettings.wifi, preferences::setLiveAlertWifi),
                SystemAlertRow(R.string.island_event_vpn, R.string.settings_vpn_subtitle, PillGlyph.Shield, alertSettings.vpn, preferences::setLiveAlertVpn),
                SystemAlertRow(R.string.island_event_usb, R.string.settings_usb_subtitle, PillGlyph.Link, alertSettings.usb, preferences::setLiveAlertUsb),
                SystemAlertRow(R.string.island_event_headphones, R.string.settings_headphones_subtitle, PillGlyph.Earbuds, alertSettings.headphones, preferences::setLiveAlertHeadphones),
                SystemAlertRow(R.string.island_event_battery_saver, R.string.settings_battery_saver_subtitle, PillGlyph.Battery, alertSettings.batterySaver, preferences::setLiveAlertBatterySaver),
                SystemAlertRow(R.string.settings_earbud_battery, R.string.settings_earbud_battery_subtitle, PillGlyph.Bluetooth, alertSettings.earbudBattery, preferences::setLiveAlertEarbudBattery),
                SystemAlertRow(R.string.settings_bluetooth_low, R.string.settings_bluetooth_low_subtitle, PillGlyph.Earbuds, alertSettings.bluetoothLow, preferences::setLiveAlertBluetoothLow),
                SystemAlertRow(R.string.island_event_battery_full, R.string.settings_battery_full_subtitle, PillGlyph.Charging, alertSettings.batteryFull, preferences::setLiveAlertBatteryFull),
                SystemAlertRow(R.string.island_event_rotation_lock, R.string.settings_rotation_lock_subtitle, PillGlyph.Rotate, alertSettings.rotationLock, preferences::setLiveAlertRotationLock),
                SystemAlertRow(R.string.island_event_location, R.string.settings_location_subtitle, PillGlyph.Location, alertSettings.location, preferences::setLiveAlertLocation),
                SystemAlertRow(R.string.settings_app_installed, R.string.settings_app_installed_subtitle, PillGlyph.Check, alertSettings.appInstalled, preferences::setLiveAlertAppInstalled),
                SystemAlertRow(R.string.settings_app_removed, R.string.settings_app_removed_subtitle, PillGlyph.Trash, alertSettings.appRemoved, preferences::setLiveAlertAppRemoved),
                SystemAlertRow(R.string.island_event_signal, R.string.settings_signal_subtitle, PillGlyph.Cellular, alertSettings.signal, preferences::setLiveAlertSignal),
                SystemAlertRow(R.string.settings_privacy_dot, R.string.settings_privacy_dot_subtitle, PillGlyph.Camera, privacyDot, preferences::setLiveAlertPrivacyDot),
                // D-123: one switch for the whole card; camera / mic dots always pass.
                SystemAlertRow(R.string.settings_quiet_in_dnd, R.string.settings_quiet_in_dnd_subtitle, PillGlyph.Moon, quietInDnd, preferences::setQuietDeviceAlertsInDnd),
            )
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

        AppSectionTitle("Timing")
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppSlider(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                title = "Preview time",
                value = notifPreviewMs / 1000f,
                valueRange = 2f..10f,
                valueFormatter = { "%.1f s".format(it) },
                onValueChange = { value ->
                    scope.launch { preferences.setNotifPreviewMs(((value * 2).roundToInt() * 500)) }
                }
            )
            AppRowDivider()
            AppSlider(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                title = "Compact delay",
                value = notifCompactDisappearSeconds.toFloat(),
                valueRange = 3f..30f,
                valueFormatter = { "${it.roundToInt()} s" },
                onValueChange = { value ->
                    scope.launch { preferences.setNotifCompactDisappearSeconds(value.roundToInt()) }
                }
            )
        }
        AppFootnote("Long messages stay up to 6 s longer.")

        AppSectionSpacer()

        AppSectionTitle("Clearing")
        AppListCard(modifier = Modifier.appReveal(4)) {
            AppToggleRow(
                title = "Also clear from notification shade",
                subtitle = "Closing a notification on the island also removes it from the shade",
                glyph = PillGlyph.Close,
                checked = notifSwipeToDismiss,
                onCheckedChange = { scope.launch { preferences.setNotifSwipeToDismiss(it) } }
            )
        }

        AppSectionSpacer()

        AppSectionTitle("Island on lock screen")
        AppListCard(modifier = Modifier.appReveal(5)) {
            AppSegmented(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                options = LOCK_SCREEN_ISLAND_OPTIONS.map { it.second },
                selectedIndex = LOCK_SCREEN_ISLAND_OPTIONS.indexOfFirst { it.first == lockScreenIsland }.coerceAtLeast(0),
                onOptionSelected = { index ->
                    scope.launch { preferences.setLockScreenIsland(LOCK_SCREEN_ISLAND_OPTIONS[index].first) }
                }
            )
            AppRowDivider()
            UnlockAnimationRows(onNavigateToPremium = onNavigateToPremium)
        }

        AppSectionSpacer()

        AppSectionTitle("Privacy and focus")
        AppListCard(modifier = Modifier.appReveal(6)) {
            AppToggleRow(
                title = "Hide sensitive content",
                subtitle = "Hide messages and codes while locked",
                glyph = PillGlyph.Shield,
                checked = hideSensitiveContent,
                onCheckedChange = { scope.launch { preferences.setHideSensitiveContent(it) } },
                onInfoClick = { showSensitiveContentDialog = true }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Show during Do Not Disturb",
                subtitle = "Allow urgent alerts",
                glyph = PillGlyph.Moon,
                checked = notifShowWhileDnd,
                onCheckedChange = { scope.launch { preferences.setNotifShowWhileDnd(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Show in games and fullscreen",
                subtitle = "Keep the island over fullscreen video and games",
                glyph = PillGlyph.Play,
                checked = notifGameModeAllow,
                onCheckedChange = { scope.launch { preferences.setNotifGameModeAllow(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Silent alerts",
                subtitle = "Include low-priority notifications",
                glyph = PillGlyph.Bell,
                checked = notifExpandSilent,
                onCheckedChange = { scope.launch { preferences.setNotifExpandSilent(it) } }
            )
        }

        AppSectionSpacer()

        AppSectionTitle("Apps")
        val blockedPackages by preferences.blockedNotificationPackages.collectAsState(initial = emptySet())
        var searchQuery by remember { mutableStateOf("") }

        AppSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search apps"
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        AppListCard(modifier = Modifier.appReveal(7)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppText(
                    text = "Apps shown in the island",
                    style = AppTheme.typography.body,
                    color = AppTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                AppStatusPill(
                    text = if (blockedPackages.isEmpty()) "All allowed" else "${blockedPackages.size} muted",
                    color = if (blockedPackages.isEmpty()) AppTheme.colors.success else AppTheme.colors.warning
                )
            }
            AppRowDivider()

            val filteredApps = popularApps.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }

            if (filteredApps.isEmpty()) {
                AppText(
                    text = "No apps match \"$searchQuery\"",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textTertiary,
                    modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
                )
            } else {
                filteredApps.forEachIndexed { index, app ->
                    val isAllowed = app.packageName !in blockedPackages
                    AppToggleRow(
                        title = app.name,
                        subtitle = if (isAllowed) "Allowed" else "Muted",
                        glyph = app.glyph,
                        checked = isAllowed,
                        onCheckedChange = { allowed ->
                            scope.launch {
                                preferences.setNotificationPackageBlocked(app.packageName, !allowed)
                            }
                        }
                    )
                    if (index < filteredApps.lastIndex) AppRowDivider()
                }
            }

        }
        if (blockedPackages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.md))
            AppButton(
                text = "Allow all apps",
                glyph = PillGlyph.Reset,
                style = AppButtonStyle.Secondary,
                onClick = {
                    scope.launch {
                        preferences.clearAllBlockedNotificationPackages()
                    }
                }
            )
        }

        AppSectionSpacer()

        AppSectionTitle("Troubleshooting")
        AppListCard(modifier = Modifier.appReveal(8)) {
            AppNavRow(
                title = "Reconnect notification access",
                glyph = PillGlyph.Rotate,
                onClick = { showNotificationDisclosure = true }
            )
            AppRowDivider()
            AppNavRow(
                title = "Reset notification settings",
                glyph = PillGlyph.Reset,
                onClick = { showResetDialog = true }
            )
        }
        AppFootnote("Notifications stopped? Battery saver may have paused notification access.")

        AppSectionSpacer()

        AppButton(
            text = if (isSimulating) "Simulating alert…" else "Test a notification",
            glyph = PillGlyph.Play,
            enabled = !isSimulating,
            onClick = {
                scope.launch {
                    isSimulating = true
                    delay(3500)
                    isSimulating = false
                }
            }
        )
        AppFootnote("Requires notification access.")
        QuietBannerPlacement(
            placement = AdPlacements.NOTIFICATION_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )

        if (showNotificationDisclosure) {
            com.blur.notch.notificationbar.ui.dialogs.PermissionExplanationSheet(
                permission = notificationAccessItem(context),
                onDismiss = { showNotificationDisclosure = false },
                onGrantClick = {
                    showNotificationDisclosure = false
                    com.blur.notch.notificationbar.service.PermissionUtils.openNotificationListenerSettings(context)
                }
            )
        }

        if (showResetDialog) {
            ResetConfirmationDialog(
                title = "Reset notification settings?",
                message = "Styles, durations, badges and muted apps go back to their defaults.",
                onDismiss = { showResetDialog = false },
                onConfirmReset = {
                    scope.launch {
                        preferences.resetNotificationSettingsToDefaults()
                    }
                }
            )
        }

        if (showSensitiveContentDialog) {
            SensitiveContentDialog(
                onDismiss = { showSensitiveContentDialog = false },
                onEnableMasking = {
                    scope.launch {
                        preferences.setHideSensitiveContent(true)
                    }
                    showSensitiveContentDialog = false
                }
            )
        }
    }
}

private class SystemAlertRow(
    @androidx.annotation.StringRes val title: Int,
    @androidx.annotation.StringRes val subtitle: Int,
    val glyph: PillGlyph,
    val checked: Boolean,
    val set: suspend (Boolean) -> Unit
)

private data class AppNotificationItem(
    val name: String,
    val packageName: String,
    val glyph: PillGlyph
)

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
