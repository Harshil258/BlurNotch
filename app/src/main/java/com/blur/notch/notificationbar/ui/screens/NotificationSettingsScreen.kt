package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings
import com.blur.notch.notificationbar.data.liveactivity.deviceAlertsOn
import com.blur.notch.notificationbar.data.liveactivity.liveFamiliesOn
import com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.ui.dialogs.ResetConfirmationDialog
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.screens.notifications.LOCK_SCREEN_ISLAND_OPTIONS
import com.blur.notch.notificationbar.ui.screens.notifications.NotificationGroup
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** W2: Notifications summary. Preview + four cards with their current value; each opens a focused sub-screen. */
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit = {},
    onStyleIsland: () -> Unit = {},
    onOpenGroup: (NotificationGroup) -> Unit = {}
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }

    val autoExpand by preferences.autoExpand.collectAsState(initial = true)
    val blockedPackages by preferences.blockedNotificationPackages.collectAsState(initial = emptySet())
    val alertSettings by preferences.liveActivityAlertSettings.collectAsState(initial = LiveActivityAlertSettings())
    val moreLiveUpdates by preferences.moreLiveUpdates.collectAsState(initial = true)
    val hideSensitive by preferences.hideSensitiveContent.collectAsState(initial = true)
    val lockScreenIsland by preferences.lockScreenIsland.collectAsState(initial = LockScreenPrivacyPolicy.LOCK_COMPACT)

    var showResetDialog by remember { mutableStateOf(false) }
    var showNotificationDisclosure by remember { mutableStateOf(false) }

    var isExpandedPreview by remember(autoExpand) { mutableStateOf(autoExpand) }
    val previewNotifications = remember(context.packageName) {
        listOf(
            NotificationInfo(
                id = "notification_settings_preview",
                packageName = context.packageName,
                appName = res.getString(R.string.notif_group_messages),
                title = "Alex",
                text = res.getString(R.string.w4s_see_you_at_6)
            )
        )
    }

    val styleLabel = stringResource(if (autoExpand) R.string.notif_style_expanded else R.string.notif_style_compact)
    // Live = the 7 families + "More live updates"; System = the 14 device alerts.
    val (familiesOn, familiesTotal) = alertSettings.liveFamiliesOn()
    val (systemOn, systemTotal) = alertSettings.deviceAlertsOn()
    val lockLabel = stringResource(
        LOCK_SCREEN_ISLAND_OPTIONS.firstOrNull { it.first == lockScreenIsland }?.second ?: R.string.notif_lock_compact
    )
    val values = mapOf(
        NotificationGroup.MESSAGES to if (blockedPackages.isEmpty()) {
            stringResource(R.string.notif_messages_value_all, styleLabel)
        } else {
            stringResource(R.string.notif_messages_value_muted, styleLabel, blockedPackages.size)
        },
        NotificationGroup.LIVE to stringResource(
            R.string.notif_count_on, familiesOn + if (moreLiveUpdates) 1 else 0, familiesTotal + 1
        ),
        NotificationGroup.SYSTEM to stringResource(R.string.notif_count_on, systemOn, systemTotal),
        NotificationGroup.PRIVACY to stringResource(
            if (hideSensitive) R.string.notif_privacy_value_hidden else R.string.notif_privacy_value_shown, lockLabel
        )
    )

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_notifications),
                subtitle = stringResource(R.string.notif_summary_subtitle),
                onBack = onBack
            )
        }
    ) {
        AppStage(
            modifier = Modifier.appReveal(1),
            targetHeight = if (isExpandedPreview) 156.dp else 116.dp
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = if (isExpandedPreview) IslandDemoState.NotificationExpanded else IslandDemoState.NotificationCompact,
                    notifications = previewNotifications,
                    onExpandedChange = { isExpandedPreview = it }
                )
            }
        }
        PreviewSizeSwitch(isExpandedPreview) { isExpandedPreview = it }
        AppSectionSpacer()

        AppListCard(modifier = Modifier.appReveal(2)) {
            NotificationGroup.entries.forEachIndexed { index, group ->
                if (index > 0) AppRowDivider()
                AppNavRow(
                    title = stringResource(group.title),
                    subtitle = stringResource(group.subtitle),
                    value = values[group],
                    glyph = group.glyph,
                    onClick = { onOpenGroup(group) }
                )
            }
        }
        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.offers_tips_title))
        val offersOn by com.blur.notch.notificationbar.service.engagement.Engagement.enabled(context).collectAsState()
        fun notificationsAllowed(): Boolean {
            val sysEnabled = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
            return sysEnabled && (
                android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU ||
                    com.blur.notch.notificationbar.service.PermissionUtils.isPostNotificationsGranted(context)
                )
        }
        var notifGranted by remember { mutableStateOf(notificationsAllowed()) }
        var deniedOnce by remember { mutableStateOf(false) }
        val offersLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        DisposableEffect(offersLifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    notifGranted = notificationsAllowed()
                }
            }
            offersLifecycleOwner.lifecycle.addObserver(observer)
            onDispose { offersLifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val notifPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { granted ->
            notifGranted = granted && notificationsAllowed()
            if (notifGranted) {
                deniedOnce = false
                com.blur.notch.notificationbar.service.engagement.Engagement.markAsked(context)
                com.blur.notch.notificationbar.service.engagement.Engagement.setEnabled(context, true)
            } else {
                deniedOnce = true
                com.blur.notch.notificationbar.service.engagement.Engagement.setEnabled(context, false)
            }
        }
        fun openAppNotifSettings() {
            runCatching {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }
        }
        val blocked = (deniedOnce || offersOn) && !notifGranted
        AppListCard {
            com.blur.notch.notificationbar.ui.kit.AppToggleRow(
                title = stringResource(R.string.offers_tips_title),
                subtitle = stringResource(
                    if (blocked) R.string.offers_tips_blocked
                    else R.string.offers_tips_subtitle
                ),
                checked = offersOn && notifGranted,
                glyph = PillGlyph.Bell,
                onCheckedChange = { enable ->
                    if (!enable) {
                        com.blur.notch.notificationbar.service.engagement.Engagement.setEnabled(context, false)
                        return@AppToggleRow
                    }
                    com.blur.notch.notificationbar.service.engagement.Engagement.markAsked(context)
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                        !com.blur.notch.notificationbar.service.PermissionUtils.isPostNotificationsGranted(context)
                    ) {
                        if (deniedOnce) openAppNotifSettings()
                        else notifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else if (!notificationsAllowed()) {
                        openAppNotifSettings()
                    } else {
                        deniedOnce = false
                        notifGranted = true
                        com.blur.notch.notificationbar.service.engagement.Engagement.setEnabled(context, true)
                    }
                }
            )
        }
        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.notif_section_troubleshooting))
        AppListCard(modifier = Modifier.appReveal(6)) {
            AppNavRow(
                title = stringResource(R.string.w4s_reconnect_notification_access),
                glyph = PillGlyph.Rotate,
                onClick = { showNotificationDisclosure = true }
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_reset_notification_settings),
                glyph = PillGlyph.Reset,
                onClick = { showResetDialog = true }
            )
        }
        AppFootnote(stringResource(R.string.w4s_notifications_stopped_battery_saver_may))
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
                title = stringResource(R.string.w4s_reset_notification_settings_2),
                message = stringResource(R.string.w4s_styles_durations_badges_and_muted_apps),
                onDismiss = { showResetDialog = false },
                onConfirmReset = { scope.launch { preferences.resetNotificationSettingsToDefaults() } }
            )
        }
    }
}
