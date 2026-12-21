package com.blur.notch.notificationbar.ui.screens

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
    val weatherOn by preferences.weatherEnabled.collectAsState(initial = true)
    val batteryOn by preferences.showBatteryNotifications.collectAsState(initial = true)
    val ringerOn by preferences.showRingerModeIndicator.collectAsState(initial = true)
    val volumeOn by preferences.showVolumeIndicator.collectAsState(initial = true)
    val quickControlsOn by preferences.quickControlsEnabled.collectAsState(initial = true)
    val hiddenApps by preferences.appHideIslandPackages.collectAsState(initial = emptySet())
    val mutedApps by preferences.blockedNotificationPackages.collectAsState(initial = emptySet())
    val ignoredMusicApps by preferences.ignoredMusicPackages.collectAsState(initial = emptySet())
    val alertSettings by preferences.liveActivityAlertSettings.collectAsState(
        initial = com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings()
    )

    val on = stringResource(R.string.feature_value_on)
    val off = stringResource(R.string.feature_value_off)
    fun onOff(value: Boolean) = if (value) on else off
    val res = context.resources
    fun apps(set: Set<String>) = set.size.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.feature_value_apps, it, it) }
    // P1 IA: "n of m on" so each row answers "what is on?" before it is opened.
    fun countValue(counts: Pair<Int, Int>) = res.getString(R.string.feature_value_count, counts.first, counts.second)
    val alertsCount = alertSettings.liveFamiliesOn().let { live ->
        val device = alertSettings.deviceAlertsOn()
        (live.first + device.first) to (live.second + device.second)
    }

    val notifActionStatus = when {
        !isIslandEnabled -> "Island off"
        !notificationsWorking -> "Needs access"
        else -> null
    }
    val overlayActionStatus = when {
        !isIslandEnabled -> "Island off"
        !overlayWorking -> "Needs setup"
        else -> null
    }

    val callsValue = overlayActionStatus ?: onOff(callsOn)
    val musicValue = notifActionStatus ?: onOff(musicOn)
    val sections = remember(
        colors, notifActionStatus, overlayActionStatus, callsValue, musicValue, weatherOn, batteryOn,
        ringerOn, volumeOn, quickControlsOn, hiddenApps, mutedApps, ignoredMusicApps, alertsCount,
        soundPro, on, off
    ) {
        listOf(
            "Alerts & communication" to listOf(
                FeatureEntry(
                    title = "Notifications",
                    description = "Messages, ongoing activities and device alerts on the island",
                    statusText = notifActionStatus ?: countValue(alertsCount),
                    glyph = PillGlyph.Bell,
                    onClick = onNavigateNotifications
                ),
                FeatureEntry(
                    title = "Phone calls",
                    description = "Caller identity, live call duration, and quick actions",
                    statusText = callsValue,
                    glyph = PillGlyph.Phone,
                    onClick = onNavigateCalls
                ),
                FeatureEntry(
                    title = "Bluetooth & earbuds",
                    description = "Accessory connection popups",
                    statusText = overlayActionStatus,
                    glyph = PillGlyph.Earbuds,
                    onClick = onNavigateBluetooth
                )
            ),
            "Media & live activities" to listOf(
                FeatureEntry(
                    title = "Music & media",
                    description = "Album art and media transport controls",
                    statusText = musicValue,
                    glyph = PillGlyph.Music,
                    onClick = onNavigateMusic
                ),
                FeatureEntry(
                    title = "Order tracking",
                    description = "Follow food and parcel deliveries from supported apps",
                    statusText = notifActionStatus,
                    glyph = PillGlyph.Controls,
                    onClick = onNavigateOrderTracking
                ),
                FeatureEntry(
                    title = "Weather",
                    description = "Display live conditions and temperature updates in the pill",
                    statusText = onOff(weatherOn),
                    glyph = PillGlyph.Sparkles,
                    onClick = onNavigateWeather
                )
            ),
            "Power & device events" to listOf(
                FeatureEntry(
                    title = "Battery & charging",
                    description = "Charging alerts and low-battery warnings",
                    statusText = onOff(batteryOn),
                    glyph = PillGlyph.Battery,
                    onClick = onNavigateBattery
                ),
                FeatureEntry(
                    title = "Sound",
                    description = "Ringer mode switches and volume adjustment indicators",
                    statusText = countValue(listOf(ringerOn, volumeOn).countOn()),
                    glyph = PillGlyph.Speaker,
                    pro = soundPro,
                    onClick = onNavigateSound
                )
            ),
            "Layout & gestures" to listOf(
                FeatureEntry(
                    title = "Notch alignment",
                    description = "Position the island around your front camera",
                    statusText = null,
                    glyph = PillGlyph.Notch,
                    onClick = onNavigateDisplay
                ),
                FeatureEntry(
                    title = "More notch options",
                    description = "Auto-hide timer, idle widgets and fullscreen",
                    statusText = null,
                    glyph = PillGlyph.Sparkles,
                    onClick = onNavigateOtherNotch
                ),
                FeatureEntry(
                    title = "Gestures",
                    description = "Customize tap, long-press, and swipe actions on the pill",
                    statusText = null,
                    glyph = PillGlyph.Controls,
                    onClick = onNavigateGestures
                ),
                FeatureEntry(
                    title = "Quick controls",
                    description = "System toggles, sliders, and app shortcuts inside the island",
                    statusText = onOff(quickControlsOn),
                    glyph = PillGlyph.Controls,
                    onClick = onNavigateQuickControl
                )
            ),
            "App exceptions" to listOf(
                FeatureEntry(
                    title = "Hide in selected apps",
                    description = "Automatically hide the island while chosen apps are open",
                    statusText = apps(hiddenApps),
                    glyph = PillGlyph.Shield,
                    onClick = onNavigateHideInApps
                ),
                FeatureEntry(
                    title = "Muted notification apps",
                    description = "Prevent specific apps from expanding notification banners",
                    statusText = apps(mutedApps),
                    glyph = PillGlyph.Shield,
                    onClick = onNavigateBlockedNotificationApps
                ),
                FeatureEntry(
                    title = "Ignored music apps",
                    description = "Exclude selected media players from appearing on the island",
                    statusText = apps(ignoredMusicApps),
                    glyph = PillGlyph.Shield,
                    onClick = onNavigateBlockedMusicApps
                )
            )
        )
    }

    AppScreen(bottomInset = rememberDockBottomInset()) {
        AppLargeTitle(
            modifier = Modifier.appReveal(0),
            title = "Features",
            subtitle = "Choose what the island reacts to and customize behaviors"
        )

        StyleStudioHeroCard(onClick = onNavigateStyleStudio, modifier = Modifier.appReveal(1))
        AppSectionSpacer()

        // Calm, actionable banner if system services need attention
        if (!overlayWorking || !notificationsWorking) {
            AppCard(modifier = Modifier.appReveal(1)) {
                AppText(
                    text = if (!overlayWorking) {
                        "Accessibility service required for live features"
                    } else {
                        "Notification access required for media and alerts"
                    },
                    style = AppTheme.typography.body,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(
                    text = "You can customize any feature below. Enable permissions to let them show on your screen.",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.md))
                AppButton(
                    text = "Review permissions",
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
                        onClick = item.onClick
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
        AppFootnote("Use the Live tab anytime to preview and test these features.")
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
                description = "Your island in its current style",
                onTap = onClick
            )
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "Island Style Studio",
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(
                    text = "Colours, gradients, motion and presets for every island",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(AppTheme.spacing.md))
            AppGlyphBadge(glyph = PillGlyph.Palette, tone = Tone.Accent, size = AppTheme.size.touchTarget)
        }
    }
}

