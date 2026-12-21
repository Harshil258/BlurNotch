package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.R

import androidx.compose.ui.res.stringResource

import androidx.compose.ui.res.pluralStringResource

import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.QuietNativePlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.service.notification.NotificationListenerService
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.blur.notch.notificationbar.data.analytics.AnalyticsEventNames
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.model.IslandActivationPolicy
import com.blur.notch.notificationbar.data.model.IslandActivationStatus
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.service.IslandNotificationListener
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.service.health.IslandHealth
import com.blur.notch.notificationbar.service.health.IslandHealthIssue
import com.blur.notch.notificationbar.service.health.IslandPause
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.HomePremiumStatusCard
import com.blur.notch.notificationbar.ui.components.IslandActivationCard
import com.blur.notch.notificationbar.ui.components.HomeMonetization
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.dialogs.AccessibilityDisclosureSheet
import com.blur.notch.notificationbar.ui.dialogs.AdRewardDialog
import com.blur.notch.notificationbar.ui.dialogs.TrialUnlockedDialog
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
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Island tab — Home Dashboard.
 * Focused strictly on service health, active island status, permissions,
 * and fast shortcuts into Live, Features, and Display calibration.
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
    val entitlementManager = remember { EntitlementManager.getInstance(context) }
    val entitlementSnapshot by entitlementManager.entitlement.collectAsState()

    var showRewardDialog by remember { mutableStateOf(false) }
    var showTrialUnlockedDialog by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }

    val isIslandEnabled by preferences.islandEnabled.collectAsState(initial = true)
    val showOnLockScreen by preferences.showOnLockScreen.collectAsState(initial = true)
    val hideSensitiveContent by preferences.hideSensitiveContent.collectAsState(initial = true)
    val isTimerActive by IslandStateManager.timerRunning.collectAsState(initial = false)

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
        val issue = health.stoppedIssue.takeIf { isIslandEnabled }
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
            islandEnabled = isIslandEnabled
        )
    }

    AppScreen(bottomInset = rememberDockBottomInset()) {
        // ---------------------------------------------------------------
        // 1. Brand & Dashboard Header
        // ---------------------------------------------------------------
        AppLargeTitle(
            title = "Blur notch notification bar",
            subtitle = "Service status, readiness, and quick actions"
        )

        stoppedIssue?.let { issue ->
            AppCard {
                AppText(
                    text = "Island stopped — Android turned off ${issue.label}",
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.md))
                AppButton(
                    text = "Fix",
                    onClick = {
                        when {
                            issue == IslandHealthIssue.ACCESSIBILITY -> showAccessibilityDisclosure = true
                            hasNotificationGranted -> {
                                runCatching {
                                    NotificationListenerService.requestRebind(
                                        ComponentName(context, IslandNotificationListener::class.java)
                                    )
                                }
                                refreshHealth()
                            }
                            else -> onNavigatePermissions()
                        }
                    }
                )
            }
            AppSectionSpacer()
        }

        // ---------------------------------------------------------------
        // 2. Primary Service Control
        // ---------------------------------------------------------------
        IslandActivationCard(
            snapshot = activationSnapshot,
            onPrimaryAction = {
                when (activationSnapshot.status) {
                    IslandActivationStatus.SETUP_REQUIRED,
                    IslandActivationStatus.PERMISSION_NEEDED -> onNavigatePermissions()
                    IslandActivationStatus.SERVICE_PAUSED -> showAccessibilityDisclosure = true
                    IslandActivationStatus.READY_OFF -> {
                        analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_STATE_TOGGLED, mapOf("enabled" to true))
                        scope.launch { preferences.setIslandEnabled(true) }
                    }
                    IslandActivationStatus.RUNNING -> {
                        analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_STATE_TOGGLED, mapOf("enabled" to false))
                        scope.launch { preferences.setIslandEnabled(false) }
                    }
                    else -> onNavigatePermissions()
                }
            },
            onToggle = { enabled ->
                analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_STATE_TOGGLED, mapOf("enabled" to enabled))
                scope.launch { preferences.setIslandEnabled(enabled) }
            },
            modifier = Modifier.appReveal(0)
        )

        // D-90: until the user confirms the camera fit, a dismissible nudge for 3 days after the island first showed.
        if (activationSnapshot.isRunning && CameraAlignmentPolicy.showTip(alignmentTipSince, System.currentTimeMillis())) {
            AppSectionSpacer()
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AppText(text = "Not over your camera?", style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                        Spacer(Modifier.height(AppTheme.spacing.xs))
                        AppText(
                            text = "Line the island up with your camera in a few taps.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                    }
                    AppIconButton(
                        glyph = PillGlyph.Close,
                        onClick = { scope.launch { preferences.dismissCameraAlignmentTip() } },
                        contentDescription = "Dismiss"
                    )
                }
                Spacer(Modifier.height(AppTheme.spacing.md))
                AppButton(text = "Align it", glyph = PillGlyph.Camera, style = AppButtonStyle.Secondary, onClick = onAlignCamera)
            }
        }

        AppSectionSpacer()
        AppListCard {
            AppToggleRow(
                title = "Pause island",
                subtitle = if (islandPaused) "Hidden everywhere until you turn this off" else "Hide it for a while, e.g. in banking apps. Also in Quick Settings.",
                checked = islandPaused,
                onCheckedChange = { IslandPause.set(context, it) },
                glyph = PillGlyph.Pause
            )
        }

        // R-26: optional keep-alive health; never the one-tap exemption request.
        val heartbeatStale = heartbeatAt > 0L && System.currentTimeMillis() - heartbeatAt > HEARTBEAT_STALE_MS
        val stopsThisWeek = health.stopsThisWeek
        if (activationSnapshot.isRunning && (!batteryExempt || heartbeatStale || stopsThisWeek > 0)) {
            AppSectionSpacer()
            AppListCard {
                AppNavRow(
                    title = when {
                        stopsThisWeek > 0 -> pluralStringResource(R.plurals.health_stopped_week, stopsThisWeek, stopsThisWeek)
                        heartbeatStale -> "Island was stopped by the system"
                        else -> "Keep running"
                    },
                    subtitle = if (stopsThisWeek > 0) stringResource(R.string.health_stopped_week_subtitle)
                        else "Allow unrestricted battery so Android doesn't close the island",
                    glyph = PillGlyph.Battery,
                    accent = AppTheme.colors.warning,
                    onClick = onNavigateBatteryOptimization
                )
            }
        }

        HomeMonetization(
            islandReady = activationSnapshot.isRunning,
            onNavigateToPremium = onNavigateToPremium,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )

        AppSectionSpacer()

        // ---------------------------------------------------------------
        // 3. Read-Only Current Island Status Snapshot
        // ---------------------------------------------------------------
        AppSectionTitle("Current activity")
        AppCard(modifier = Modifier.appReveal(1)) {
            val statusLabel = when {
                activationSnapshot.isRunning && isTimerActive -> "Timer active"
                activationSnapshot.isRunning -> "Idle & listening"
                activationSnapshot.status == IslandActivationStatus.READY_OFF -> "Turned off"
                activationSnapshot.status == IslandActivationStatus.SERVICE_PAUSED -> "Service paused"
                else -> "Setup needed"
            }
            val statusColor = when {
                activationSnapshot.isRunning -> AppTheme.colors.success
                activationSnapshot.status == IslandActivationStatus.READY_OFF -> AppTheme.colors.textTertiary
                else -> AppTheme.colors.warning
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = if (activationSnapshot.isRunning) {
                            if (isTimerActive) "Live timer running on island" else "Island capsule ready at top"
                        } else {
                            "Overlay is not active"
                        },
                        style = AppTheme.typography.h3,
                        color = AppTheme.colors.textPrimary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                    AppText(
                        text = buildString {
                            append(if (showOnLockScreen) "Lock screen: On" else "Lock screen: Off")
                            append(" · ")
                            append(if (hideSensitiveContent) "Privacy shield: On" else "Privacy shield: Off")
                        },
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                AppStatusPill(text = statusLabel, color = statusColor)
            }

            Spacer(modifier = Modifier.height(AppTheme.spacing.md))

            // Read-only hardware capsule representation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(AppTheme.radius.lg))
                    .background(AppTheme.colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                BlurNotchPill(
                    state = when {
                        activationSnapshot.isRunning && isTimerActive -> IslandDemoState.TimerCompact
                        activationSnapshot.isRunning -> IslandDemoState.Minimal
                        else -> IslandDemoState.Idle
                    },
                    timerRunning = isTimerActive,
                    onTap = {}
                )
            }

            Spacer(modifier = Modifier.height(AppTheme.spacing.md))

            AppButton(
                text = "Test experiences in Live",
                glyph = PillGlyph.Play,
                style = AppButtonStyle.Secondary,
                onClick = onNavigateLive
            )
        }

        AppSectionSpacer()

        // ---------------------------------------------------------------
        // 4. Real System & Permission Health
        // ---------------------------------------------------------------
        AppSectionTitle("System status")
        AppListCard(modifier = Modifier.appReveal(2)) {
            val overlayValue = when {
                hasAccessibilityGranted && hasAccessibilityConnected -> "Connected"
                hasAccessibilityGranted -> "Paused"
                else -> "Required"
            }
            AppNavRow(
                title = "Overlay & accessibility",
                subtitle = if (hasAccessibilityConnected) {
                    "Drawing over apps around the camera cutout"
                } else {
                    "Enable Accessibility service to display the island"
                },
                value = overlayValue,
                glyph = PillGlyph.Notch,
                accent = if (hasAccessibilityConnected) AppTheme.colors.success else AppTheme.colors.warning,
                onClick = {
                    if (hasAccessibilityGranted && !hasAccessibilityConnected) {
                        showAccessibilityDisclosure = true
                    } else {
                        onNavigatePermissions()
                    }
                }
            )
            AppRowDivider()
            val notifValue = when {
                hasNotificationGranted && hasNotificationConnected -> "Connected"
                hasNotificationGranted -> "Reconnecting"
                else -> "Action needed"
            }
            AppNavRow(
                title = "Notification access",
                subtitle = if (hasNotificationConnected) {
                    "Reading media, calls, and alerts on-device"
                } else {
                    "Allow access so music and alerts appear on the island"
                },
                value = notifValue,
                glyph = PillGlyph.Bell,
                accent = if (hasNotificationConnected) AppTheme.colors.success else AppTheme.colors.accent,
                onClick = onNavigatePermissions
            )
        }

        AppSectionSpacer()

        // ---------------------------------------------------------------
        // 5. Purposeful Shortcuts to Other Tabs & Calibration
        // ---------------------------------------------------------------
        // D-101: Home's one ad, Medium, with a section between it and the Pro card.
        QuietNativePlacement(
            placement = AdPlacements.PLAYGROUND_NATIVE,
            size = NativeAdSize.Medium,
            modifier = Modifier.padding(bottom = AppTheme.spacing.lg),
            footer = {
                AppTextButton(
                    text = stringResource(R.string.remove_ads_link),
                    onClick = onNavigateToPremium,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        )
        AppSectionTitle("Calibration")
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppNavRow(
                title = "Notch alignment",
                subtitle = "Fit the island to the front camera",
                glyph = PillGlyph.Notch,
                onClick = onNavigateDisplaySettings
            )
        }
        AppSectionSpacer()
        HomePremiumStatusCard(
            snapshot = entitlementSnapshot,
            onNavigateToPremium = onNavigateToPremium,
            onOpenRewardDialog = { showRewardDialog = true },
            onOpenTrialDialog = { showTrialUnlockedDialog = true },
            modifier = Modifier.appReveal(4)
        )
        AppSectionSpacer()
        AppFootnote("Blur notch notification bar processes notifications and calls locally on your device.")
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

    if (showRewardDialog) {
        AdRewardDialog(
            onDismiss = { showRewardDialog = false },
            onNavigateToPremium = onNavigateToPremium
        )
    }

    if (showTrialUnlockedDialog) {
        TrialUnlockedDialog(
            remainingDays = entitlementSnapshot.remainingDays,
            onDismiss = { showTrialUnlockedDialog = false },
            onExplore = {
                showTrialUnlockedDialog = false
                onNavigateToPremium()
            }
        )
    }
}

private const val HEARTBEAT_STALE_MS = 30 * 60_000L
private const val STOPPED_BANNER_DELAY_MS = 1_500L
