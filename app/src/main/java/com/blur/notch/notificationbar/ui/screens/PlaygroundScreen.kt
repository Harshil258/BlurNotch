package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.data.model.IslandInteractionPolicy
import com.blur.notch.notificationbar.R

import androidx.compose.ui.res.stringResource

import androidx.compose.ui.res.pluralStringResource

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.service.notification.NotificationListenerService
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.blur.notch.notificationbar.data.analytics.AnalyticsEventNames
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.model.IslandActivationPolicy
import com.blur.notch.notificationbar.data.model.IslandActivationStatus
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.service.IslandNotificationListener
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.service.health.IslandHealth
import com.blur.notch.notificationbar.service.health.IslandHealthIssue
import com.blur.notch.notificationbar.service.health.IslandHealthLog
import com.blur.notch.notificationbar.service.health.IslandPause
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.HomeMonetization
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.dialogs.AccessibilityDisclosureSheet
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.data.model.CameraAlignmentPolicy
import com.blur.notch.notificationbar.ui.kit.AppLargeTitle
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppInfoRow
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Island tab — Home (W2-Home). One job: "Is my island working?" Status hero (state once + one primary),
 * live preview stage, controls, stop history (W3), and at most one sales surface. Notch alignment lives in Features.
 */
@Composable
fun PlaygroundScreen(
    onNavigateDisplaySettings: () -> Unit,
    onNavigateNotificationSettings: () -> Unit = {},
    onNavigateMusicSettings: () -> Unit = {},
    onNavigateCallSettings: () -> Unit = {},
    onNavigateBatterySettings: () -> Unit = {},
    onNavigateSoundSettings: () -> Unit = {},
    onNavigateQuickControl: () -> Unit = {},
    onNavigatePermissions: () -> Unit,
    onNavigateVault: () -> Unit,
    onNavigateToPremium: () -> Unit = {},
    onNavigateFeatures: () -> Unit = {},
    onNavigateLive: () -> Unit = {},
    onNavigateBatteryOptimization: () -> Unit = {},
    onAlignCamera: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    val analyticsTracker = remember { FirebaseAnalyticsTracker(context) }

    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var showHealthDetail by remember { mutableStateOf(false) }
    var showTapChoice by remember { mutableStateOf(false) }
    var healthRevision by remember { mutableIntStateOf(0) }

    // null until DataStore answers: the hero says "Checking…" instead of flashing the wrong state.
    val isIslandEnabled by preferences.islandEnabled.collectAsState(initial = null)
    val tapAction by preferences.islandTapAction.collectAsState(initial = IslandInteractionPolicy.TAP_OPEN_APP)
    val showOnLockScreen by preferences.showOnLockScreen.collectAsState(initial = true)
    val hideSensitiveContent by preferences.hideSensitiveContent.collectAsState(initial = true)

    val health by IslandHealth.state.collectAsState()
    val hasAccessibilityGranted = health.accessibilityEnabled
    val hasAccessibilityConnected = health.accessibilityConnected
    val hasNotificationGranted = health.listenerEnabled
    val hasNotificationConnected = health.listenerConnected
    val batteryExempt = health.batteryExempt
    val heartbeatAt by preferences.islandHeartbeatAt.collectAsState(initial = 0L)
    val islandPaused by remember { IslandPause.paused(context) }.collectAsState()
    val alignmentTipSince by preferences.cameraAlignmentTipSince.collectAsState(initial = null)

    fun refreshHealth() {
        IslandHealth.refresh(context)
    }

    // Hold the banner briefly: on a cold start the accessibility service reconnects a moment after resume.
    var stoppedIssue by remember { mutableStateOf<IslandHealthIssue?>(null) }
    LaunchedEffect(health.stoppedIssue, isIslandEnabled) {
        val issue = health.stoppedIssue.takeIf { isIslandEnabled == true }
        if (issue == null) stoppedIssue = null else {
            delay(STOPPED_BANNER_DELAY_MS)
            stoppedIssue = issue
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        refreshHealth()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshHealth()
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                refreshHealth()
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(PermissionUtils.ACTION_PERMISSIONS_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val activationSnapshot = remember(
        hasAccessibilityGranted,
        hasAccessibilityConnected,
        hasNotificationGranted,
        hasNotificationConnected,
        isIslandEnabled
    ) {
        IslandActivationPolicy.evaluate(
            overlayGranted = hasAccessibilityGranted,
            overlayConnected = hasAccessibilityConnected,
            notificationsGranted = hasNotificationGranted,
            notificationsConnected = hasNotificationConnected,
            islandEnabled = isIslandEnabled == true
        )
    }

    fun setIslandEnabled(enabled: Boolean) {
        analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_STATE_TOGGLED, mapOf("enabled" to enabled))
        scope.launch { preferences.setIslandEnabled(enabled) }
    }

    // W2-Home: one status hero answers "Is my island working?"; its title is the state, shown once.
    val hero = when {
        isIslandEnabled == null -> HomeHero(stringResource(R.string.home_hero_checking), null, null) {}
        stoppedIssue != null -> HomeHero(
            stringResource(R.string.home_hero_stopped),
            stringResource(R.string.home_hero_stopped_sub, stoppedIssue!!.label),
            stringResource(R.string.home_action_fix)
        ) {
            when {
                stoppedIssue == IslandHealthIssue.ACCESSIBILITY -> showAccessibilityDisclosure = true
                hasNotificationGranted -> {
                    runCatching {
                        NotificationListenerService.requestRebind(ComponentName(context, IslandNotificationListener::class.java))
                    }
                    refreshHealth()
                }
                else -> onNavigatePermissions()
            }
        }
        activationSnapshot.status == IslandActivationStatus.SERVICE_PAUSED -> HomeHero(
            stringResource(R.string.home_hero_stopped),
            stringResource(R.string.home_hero_service_paused_sub),
            stringResource(R.string.home_action_fix)
        ) { showAccessibilityDisclosure = true }
        activationSnapshot.status == IslandActivationStatus.READY_OFF -> HomeHero(
            stringResource(R.string.home_hero_off),
            stringResource(R.string.home_hero_off_sub),
            stringResource(R.string.home_action_turn_on)
        ) { setIslandEnabled(true) }
        activationSnapshot.isRunning && islandPaused -> HomeHero(
            stringResource(R.string.home_hero_paused),
            stringResource(R.string.home_hero_paused_sub),
            stringResource(R.string.home_action_resume)
        ) { IslandPause.set(context, false) }
        activationSnapshot.isRunning -> HomeHero(
            stringResource(R.string.home_hero_live),
            stringResource(R.string.home_hero_live_sub),
            null
        ) {}
        else -> HomeHero(
            stringResource(R.string.home_hero_setup),
            stringResource(
                when {
                    !hasAccessibilityGranted && !hasNotificationGranted -> R.string.home_setup_both
                    !hasAccessibilityGranted -> R.string.home_setup_accessibility
                    else -> R.string.home_setup_notifications
                }
            ),
            stringResource(R.string.home_action_set_up)
        ) { onNavigatePermissions() }
    }
    val live = activationSnapshot.isRunning && !islandPaused && stoppedIssue == null

    AppScreen(bottomInset = rememberDockBottomInset()) {
        AppLargeTitle(title = hero.title, subtitle = hero.subtitle)

        // The real island with sample music: open and close it here exactly as on the phone.
        AppStage(modifier = Modifier.appReveal(0)) {
            var heroOpen by remember { mutableStateOf(false) }
            UserIslandStyle {
                BlurNotchPill(
                    state = if (heroOpen) IslandDemoState.MusicExpanded else IslandDemoState.MusicCompact,
                    musicTrack = previewMusicTrack(androidx.compose.ui.platform.LocalContext.current),
                    mainContentDescription = hero.title,
                    onExpandedChange = { heroOpen = it }
                )
            }
        }

        hero.action?.let { action ->
            Spacer(Modifier.height(AppTheme.spacing.md))
            AppButton(text = action, onClick = hero.onAction, glyph = PillGlyph.Power, style = AppButtonStyle.Primary)
        }

        // D-90: until the user confirms the camera fit, a dismissible nudge for 3 days after the island first showed.
        if (live && CameraAlignmentPolicy.showTip(alignmentTipSince, System.currentTimeMillis())) {
            AppSectionSpacer()
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AppText(text = stringResource(R.string.w4h_camera_tip_title), style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                        Spacer(Modifier.height(AppTheme.spacing.xs))
                        AppText(
                            text = stringResource(R.string.w4h_camera_tip_body),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                    }
                    AppIconButton(
                        glyph = PillGlyph.Close,
                        onClick = { scope.launch { preferences.dismissCameraAlignmentTip() } },
                        contentDescription = stringResource(R.string.w4h_dismiss)
                    )
                }
                Spacer(Modifier.height(AppTheme.spacing.md))
                AppButton(text = stringResource(R.string.w4h_align_it), glyph = PillGlyph.Camera, style = AppButtonStyle.Secondary, onClick = onAlignCamera)
            }
        }

        // Controls once the island is set up: master switch, pause, and a way to see it work.
        if (activationSnapshot.isRunning) {
            AppSectionSpacer()
            AppListCard(modifier = Modifier.appReveal(1)) {
                AppToggleRow(
                    title = stringResource(R.string.home_master_title),
                    subtitle = buildString {
                        append(stringResource(if (showOnLockScreen) R.string.w4h_lock_screen_on else R.string.w4h_lock_screen_off))
                        append(stringResource(R.string.w4h_dot_separator))
                        append(stringResource(if (hideSensitiveContent) R.string.w4h_privacy_on else R.string.w4h_privacy_off))
                    },
                    checked = true,
                    onCheckedChange = { setIslandEnabled(it) },
                    glyph = PillGlyph.Power
                )
                AppRowDivider()
                AppToggleRow(
                    title = stringResource(R.string.w4h_pause_island),
                    subtitle = stringResource(R.string.w4h_pause_island_sub),
                    checked = islandPaused,
                    onCheckedChange = { IslandPause.set(context, it) },
                    glyph = PillGlyph.Pause
                )
                AppRowDivider()
                AppNavRow(
                    title = stringResource(R.string.w4m_gest_tap_notification_to),
                    value = stringResource(
                        if (tapAction == IslandInteractionPolicy.TAP_EXPAND) R.string.w4m_gest_expand else R.string.w4m_gest_open_app
                    ),
                    glyph = PillGlyph.Expand,
                    onClick = { showTapChoice = true }
                )
                AppRowDivider()
                AppNavRow(
                    title = stringResource(R.string.home_try_live),
                    glyph = PillGlyph.Play,
                    onClick = onNavigateLive
                )
            }

            // R-26 / W3-StopHistory: is Android closing it? Never the one-tap exemption request.
            val heartbeatStale = heartbeatAt > 0L && System.currentTimeMillis() - heartbeatAt > HEARTBEAT_STALE_MS
            val stopsWeek = health.stopsThisWeek
            val stopsDay = remember(health, healthRevision) { IslandHealthLog.stopsLastDay(context) }
            AppSectionSpacer()
            AppSectionTitle(stringResource(R.string.home_health_section))
            AppListCard(modifier = Modifier.appReveal(2)) {
                when {
                    stopsDay > 0 || stopsWeek > 0 || heartbeatStale -> AppNavRow(
                        title = when {
                            stopsDay > 0 -> pluralStringResource(R.plurals.home_stopped_day, stopsDay, stopsDay)
                            stopsWeek > 0 -> pluralStringResource(R.plurals.health_stopped_week, stopsWeek, stopsWeek)
                            else -> stringResource(R.string.w4h_island_stopped_by_system)
                        },
                        subtitle = stringResource(R.string.health_stopped_week_subtitle),
                        value = stringResource(R.string.home_action_fix),
                        glyph = PillGlyph.Battery,
                        accent = AppTheme.colors.warning,
                        onClick = { showHealthDetail = true }
                    )
                    !batteryExempt -> AppNavRow(
                        title = stringResource(R.string.w4h_keep_running),
                        subtitle = stringResource(R.string.w4h_keep_running_sub),
                        glyph = PillGlyph.Battery,
                        accent = AppTheme.colors.warning,
                        onClick = onNavigateBatteryOptimization
                    )
                    // Empty state: the honest answer, not filler.
                    else -> AppInfoRow(
                        title = stringResource(R.string.home_health_ok_title),
                        value = stringResource(R.string.home_health_ok_value),
                        valueColor = AppTheme.colors.success
                    )
                }
            }
        }

        // W2-Home: the visit's single sales surface (trial/expiry > upsell card > ad).
        HomeMonetization(
            islandReady = live,
            onNavigateToPremium = onNavigateToPremium,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )

        // A5: one-time calm inline ask after setup; default NO, never stacked over an ad or dialog.
        val offersOn by com.blur.notch.notificationbar.service.engagement.Engagement.enabled(context).collectAsState()
        val offersAsked by com.blur.notch.notificationbar.service.engagement.Engagement.hasAsked(context).collectAsState()
        val offersPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { granted ->
            com.blur.notch.notificationbar.service.engagement.Engagement.markAsked(context)
            com.blur.notch.notificationbar.service.engagement.Engagement.setEnabled(context, granted)
        }
        if (live && !offersAsked && !offersOn && !showTapChoice && !showHealthDetail) {
            AppCard(modifier = Modifier.padding(top = AppTheme.spacing.md)) {
                Column {
                    AppText(
                        text = stringResource(R.string.offers_tips_ask_title),
                        style = AppTheme.typography.h3,
                        color = AppTheme.colors.textPrimary
                    )
                    Spacer(Modifier.height(AppTheme.spacing.xs))
                    AppText(
                        text = stringResource(R.string.offers_tips_ask_body),
                        style = AppTheme.typography.body,
                        color = AppTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(AppTheme.spacing.md))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppButton(
                            text = stringResource(R.string.offers_tips_ask_no),
                            style = AppButtonStyle.Secondary,
                            onClick = {
                                com.blur.notch.notificationbar.service.engagement.Engagement.markAsked(context)
                                com.blur.notch.notificationbar.service.engagement.Engagement.setEnabled(context, false)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.padding(horizontal = AppTheme.spacing.xs))
                        AppButton(
                            text = stringResource(R.string.offers_tips_ask_yes),
                            style = AppButtonStyle.Primary,
                            onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                    !PermissionUtils.isPostNotificationsGranted(context)
                                ) {
                                    offersPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    com.blur.notch.notificationbar.service.engagement.Engagement.markAsked(context)
                                    com.blur.notch.notificationbar.service.engagement.Engagement.setEnabled(context, true)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        AppSectionSpacer()
        AppFootnote(stringResource(R.string.w4h_local_processing_footnote))
    }

    if (showTapChoice) {
        AppSheet(
            onDismiss = { showTapChoice = false },
            title = stringResource(R.string.w4m_gest_tap_notification_to),
            showClose = true
        ) {
            TapBehaviorPicker(tapAction) { scope.launch { preferences.setIslandTapAction(it) } }
        }
    }

    if (showHealthDetail) {
        val stopsDay = remember(healthRevision) { IslandHealthLog.stopsLastDay(context) }
        AppSheet(
            onDismiss = { showHealthDetail = false },
            title = stringResource(R.string.home_health_sheet_title),
            subtitle = stringResource(R.string.home_health_sheet_body),
            glyph = PillGlyph.Battery,
            accent = AppTheme.colors.warning,
            actions = {
                AppDialogActions(
                    primary = stringResource(R.string.home_action_fix),
                    onPrimary = {
                        showHealthDetail = false
                        onNavigateBatteryOptimization()
                    },
                    secondary = stringResource(R.string.home_health_clear),
                    onSecondary = {
                        IslandHealthLog.clear(context)
                        refreshHealth()
                        healthRevision += 1
                        showHealthDetail = false
                    }
                )
            }
        ) {
            AppInfoRow(title = stringResource(R.string.home_health_last_day), value = stopsDay.toString())
            AppInfoRow(title = stringResource(R.string.home_health_last_week), value = health.stopsThisWeek.toString())
        }
    }

    if (showAccessibilityDisclosure) {
        AccessibilityDisclosureSheet(
            isGranted = hasAccessibilityGranted,
            onDismiss = { showAccessibilityDisclosure = false },
            onAgree = {
                showAccessibilityDisclosure = false
                PermissionUtils.openAccessibilitySettings(context)
            }
        )
    }
}

private class HomeHero(val title: String, val subtitle: String?, val action: String?, val onAction: () -> Unit)

private const val HEARTBEAT_STALE_MS = 30 * 60_000L
private const val STOPPED_BANNER_DELAY_MS = 1_500L
