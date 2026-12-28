package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.components.MiniIsland
import kotlinx.coroutines.flow.map
import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.QuietNativePlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppLargeTitle
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.blur.notch.notificationbar.data.style.IslandStyleRepository
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.screens.style.StyleIslandPreview
import com.blur.notch.notificationbar.ui.theme.Tone
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.liveactivity.deviceAlertsOn
import com.blur.notch.notificationbar.data.liveactivity.liveFamiliesOn
import com.blur.notch.notificationbar.data.liveactivity.countOn

private data class FeatureEntry(
    val title: String,
    val description: String,
    val statusText: String?,
    val glyph: PillGlyph,
    val art: @Composable () -> Unit,
    val accent: Color? = null,
    val pro: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Features tab — Capability Discovery and Management.
 * Logically organized into functional capability suites:
 * 1. Alerts & Communication
 * 2. Media & Live Activities
 * 3. Power & Device Events
 * 4. Layout & Gestures
 * 5. App Exceptions
 */
@Composable
fun StudioScreen(
    onNavigateDisplay: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateMusic: () -> Unit,
    onNavigateCalls: () -> Unit,
    onNavigateBattery: () -> Unit,
    onNavigateSound: () -> Unit,
    onNavigateQuickControl: () -> Unit,
    onNavigateGestures: () -> Unit = {},
    onNavigateHideInApps: () -> Unit = {},
    onNavigateBatteryOptimization: () -> Unit = {},
    onNavigateBluetooth: () -> Unit = {},
    onNavigateWeather: () -> Unit = {},
    onNavigateOtherNotch: () -> Unit = {},
    onOpenStyleEditor: (StyleFamily?) -> Unit = {},
    onNavigateOrderTracking: () -> Unit = {},
    onNavigateBlockedNotificationApps: () -> Unit = {},
    onNavigateBlockedMusicApps: () -> Unit = {},
    onNavigatePermissions: () -> Unit = {},
    onNavigateStyleStudio: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val preferences = remember { AuroraPreferences(context) }
    val isIslandEnabled by preferences.islandEnabled.collectAsState(initial = true)

    var overlayWorking by remember { mutableStateOf(false) }
    var notificationsWorking by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        fun refresh() {
            overlayWorking = PermissionUtils.isAccessibilityServiceWorking(context)
            notificationsWorking = PermissionUtils.isNotificationListenerWorking(context)
        }
        refresh()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val colors = AppTheme.colors

    val entitlements = remember { Entitlements.getInstance(context) }
    val proActive by entitlements.isProActive.collectAsState()
    fun proMark(feature: Feature) = !proActive && entitlements.isPro(feature)
    val soundPro = proMark(Feature.SOUND_SETTINGS)

    val callsOn by preferences.callBannerEnabled.collectAsState(initial = true)
    val musicOn by preferences.musicIslandEnabled.collectAsState(initial = true)
    val batteryOn by preferences.showBatteryNotifications.collectAsState(initial = true)
    val ringerOn by preferences.showRingerModeIndicator.collectAsState(initial = true)
    val volumeOn by preferences.showVolumeIndicator.collectAsState(initial = true)
    val quickControlsOn by remember { com.blur.notch.notificationbar.data.repository.ActionIslandRepository(context).storedConfig.map { it.isEnabled } }
        .collectAsState(initial = true)
    val hiddenApps by preferences.appHideIslandPackages.collectAsState(initial = emptySet())
    val mutedApps by preferences.blockedNotificationPackages.collectAsState(initial = emptySet())
    val ignoredMusicApps by preferences.ignoredMusicPackages.collectAsState(initial = emptySet())
    val alertSettings by preferences.liveActivityAlertSettings.collectAsState(
        initial = com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings()
    )

    val on = stringResource(R.string.feature_value_on)
    val off = stringResource(R.string.feature_value_off)
    fun onOff(value: Boolean) = if (value) on else off
    val res = androidx.compose.ui.platform.LocalResources.current
    fun apps(set: Set<String>) = set.size.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.feature_value_apps, it, it) }
    // P1 IA: "n of m on" so each row answers "what is on?" before it is opened.
    fun countValue(counts: Pair<Int, Int>) = res.getString(R.string.feature_value_count, counts.first, counts.second)
    val alertsCount = alertSettings.liveFamiliesOn().let { live ->
        val device = alertSettings.deviceAlertsOn()
        (live.first + device.first) to (live.second + device.second)
    }

    val islandOff = stringResource(R.string.w4h_status_island_off)
    val notifActionStatus = when {
        !isIslandEnabled -> islandOff
        !notificationsWorking -> stringResource(R.string.w4h_status_needs_access)
        else -> null
    }
    val overlayActionStatus = when {
        !isIslandEnabled -> islandOff
        !overlayWorking -> stringResource(R.string.w4h_status_needs_setup)
        else -> null
    }

    val callsValue = overlayActionStatus ?: onOff(callsOn)
    val musicValue = notifActionStatus ?: onOff(musicOn)
    val sections = remember(
        colors, notifActionStatus, overlayActionStatus, callsValue, musicValue, batteryOn,
        ringerOn, volumeOn, quickControlsOn, hiddenApps, mutedApps, ignoredMusicApps, alertsCount,
        soundPro, on, off
    ) {
        listOf(
            res.getString(R.string.w4h_feat_section_alerts) to listOf(
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_notifications),
                    description = res.getString(R.string.w4h_feat_notifications_desc),
                    statusText = notifActionStatus ?: countValue(alertsCount),
                    glyph = PillGlyph.Bell,
                    art = { MiniIsland(PillGlyph.Bell, value = "Alex") },
                    onClick = onNavigateNotifications
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_calls),
                    description = res.getString(R.string.w4h_feat_calls_desc),
                    statusText = callsValue,
                    glyph = PillGlyph.Phone,
                    art = { MiniIsland(PillGlyph.Phone, IslandAccent.green, "0:42") },
                    onClick = onNavigateCalls
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_bluetooth),
                    description = res.getString(R.string.w4h_feat_bluetooth_desc),
                    statusText = overlayActionStatus,
                    glyph = PillGlyph.Earbuds,
                    art = { MiniIsland(PillGlyph.Earbuds, value = "80%") },
                    onClick = onNavigateBluetooth
                )
            ),
            res.getString(R.string.w4h_feat_section_media) to listOf(
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_music),
                    description = res.getString(R.string.w4h_feat_music_desc),
                    statusText = musicValue,
                    glyph = PillGlyph.Music,
                    art = { MiniIsland(PillGlyph.Music, value = "2:14") },
                    onClick = onNavigateMusic
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_orders),
                    description = res.getString(R.string.w4h_feat_orders_desc),
                    statusText = notifActionStatus,
                    glyph = PillGlyph.Archive,
                    art = { MiniIsland(PillGlyph.Car, IslandAccent.orange, "12 min") },
                    onClick = onNavigateOrderTracking
                )
            ),
            res.getString(R.string.w4h_feat_section_power) to listOf(
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_battery),
                    description = res.getString(R.string.w4h_feat_battery_desc),
                    statusText = onOff(batteryOn),
                    glyph = PillGlyph.Battery,
                    art = { MiniIsland(PillGlyph.Charging, IslandAccent.green, "76%") },
                    onClick = onNavigateBattery
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_sound),
                    description = res.getString(R.string.w4h_feat_sound_desc),
                    statusText = countValue(listOf(ringerOn, volumeOn).countOn()),
                    glyph = PillGlyph.Speaker,
                    art = { MiniIsland(PillGlyph.Speaker, value = "60%") },
                    pro = soundPro,
                    onClick = onNavigateSound
                )
            ),
            res.getString(R.string.w4h_feat_section_layout) to listOf(
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_notch),
                    description = res.getString(R.string.w4h_feat_notch_desc),
                    statusText = null,
                    glyph = PillGlyph.Notch,
                    art = { MiniIsland(null) },
                    onClick = onNavigateDisplay
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_more_notch),
                    description = res.getString(R.string.w4h_feat_more_notch_desc),
                    statusText = null,
                    glyph = PillGlyph.Timer,
                    art = { MiniIsland(PillGlyph.Timer, IslandAccent.orange, "4:59") },
                    onClick = onNavigateOtherNotch
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_gestures),
                    description = res.getString(R.string.w4h_feat_gestures_desc),
                    statusText = null,
                    glyph = PillGlyph.Expand,
                    art = { MiniIsland(PillGlyph.Expand, value = "Tap") },
                    onClick = onNavigateGestures
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_quick_controls),
                    description = res.getString(R.string.w4h_feat_quick_controls_desc),
                    statusText = onOff(quickControlsOn),
                    glyph = PillGlyph.Controls,
                    art = { MiniIsland(PillGlyph.Torch, IslandAccent.yellow, "On") },
                    onClick = onNavigateQuickControl
                )
            ),
            res.getString(R.string.w4h_feat_section_exceptions) to listOf(
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_hide_apps),
                    description = res.getString(R.string.w4h_feat_hide_apps_desc),
                    statusText = apps(hiddenApps),
                    glyph = PillGlyph.Shield,
                    art = { MiniIsland(PillGlyph.Shield, off = true) },
                    onClick = onNavigateHideInApps
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_muted_apps),
                    description = res.getString(R.string.w4h_feat_muted_apps_desc),
                    statusText = apps(mutedApps),
                    glyph = PillGlyph.BellSlash,
                    art = { MiniIsland(PillGlyph.BellSlash, off = true) },
                    onClick = onNavigateBlockedNotificationApps
                ),
                FeatureEntry(
                    title = res.getString(R.string.w4h_feat_ignored_music),
                    description = res.getString(R.string.w4h_feat_ignored_music_desc),
                    statusText = apps(ignoredMusicApps),
                    glyph = PillGlyph.Mute,
                    art = { MiniIsland(PillGlyph.Mute, off = true) },
                    onClick = onNavigateBlockedMusicApps
                )
            )
        )
    }

    AppScreen(bottomInset = rememberDockBottomInset()) {
        AppLargeTitle(
            modifier = Modifier.appReveal(0),
            title = stringResource(R.string.w4h_features_title),
            subtitle = stringResource(R.string.w4h_features_subtitle)
        )

        StyleStudioHeroCard(onClick = onNavigateStyleStudio, modifier = Modifier.appReveal(1))
        AppSectionSpacer()

        // Calm, actionable banner if system services need attention
        if (!overlayWorking || !notificationsWorking) {
            AppCard(modifier = Modifier.appReveal(1)) {
                AppText(
                    text = if (!overlayWorking) {
                        stringResource(R.string.w4h_banner_accessibility_required)
                    } else {
                        stringResource(R.string.w4h_banner_notification_required)
                    },
                    style = AppTheme.typography.body,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(
                    text = stringResource(R.string.w4h_banner_body),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.md))
                AppButton(
                    text = stringResource(R.string.w4h_review_permissions),
                    glyph = PillGlyph.Shield,
                    style = AppButtonStyle.Secondary,
                    onClick = onNavigatePermissions
                )
            }
            AppSectionSpacer()
        }

        sections.forEachIndexed { sectionIndex, (heading, items) ->
            if (sectionIndex > 0) AppSectionSpacer()
            AppSectionTitle(heading)
            AppListCard(modifier = Modifier.appReveal(sectionIndex + 1)) {
                items.forEachIndexed { index, item ->
                    AppNavRow(
                        title = item.title,
                        subtitle = item.description,
                        value = item.statusText,
                        glyph = item.glyph,
                        accent = item.accent,
                        pro = item.pro,
                        onClick = item.onClick,
                        illustration = item.art
                    )
                    if (index < items.lastIndex) AppRowDivider()
                }
            }
            if (sectionIndex == 0) {
                QuietNativePlacement(
                    placement = AdPlacements.STUDIO_NATIVE,
                    size = NativeAdSize.Medium,
                    modifier = Modifier.padding(top = AppTheme.spacing.lg)
                )
            }
        }

        AppSectionSpacer()
        AppFootnote(stringResource(R.string.w4h_features_footnote))
    }
}

@Composable
private fun StyleStudioHeroCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { IslandStyleRepository.getInstance(context) }
    val sheet by repository.effectiveSheet.collectAsState(initial = IslandStyleSheet.Default)
    AppCard(
        modifier = modifier.semantics(mergeDescendants = true) { role = Role.Button },
        onClick = onClick
    ) {
        AppStage(targetHeight = AppTheme.size.heroArt) {
            StyleIslandPreview(
                state = IslandDemoState.MusicCompact,
                sheet = sheet,
                description = stringResource(R.string.w4h_style_hero_desc),
                onTap = onClick
            )
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = stringResource(R.string.w4h_style_hero_title),
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(
                    text = stringResource(R.string.w4h_style_hero_body),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(AppTheme.spacing.md))
            AppGlyphBadge(glyph = PillGlyph.Palette, tone = Tone.Accent, size = AppTheme.size.touchTarget)
        }
    }
}

