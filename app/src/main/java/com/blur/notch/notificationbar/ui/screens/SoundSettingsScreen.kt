package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.padding

@Composable
fun SoundSettingsScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit,
    onStyleIsland: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLock by remember { mutableStateOf(false) }
    val preferences = remember { AuroraPreferences(context) }
    val entitlements = remember { Entitlements.getInstance(context) }
    val canUseSound by remember { entitlements.canUseFlow(Feature.SOUND_SETTINGS) }
        .collectAsState(initial = entitlements.canUse(Feature.SOUND_SETTINGS))
    val soundLocked = !canUseSound
    val showRingerMode by preferences.showRingerModeIndicator.collectAsState(initial = true)
    val showVolume by preferences.showVolumeIndicator.collectAsState(initial = true)
    val showMute by preferences.muteIndicatorEnabled.collectAsState(initial = true)
    val showVibrate by preferences.vibrateIndicatorEnabled.collectAsState(initial = true)
    var isExpandedPreview by remember { mutableStateOf(false) }

    val stageTargetHeight = if (isExpandedPreview && showRingerMode) 156.dp else 116.dp

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_sound),
                subtitle = stringResource(R.string.w4s_ringer_and_volume_indicators),
                onBack = onBack
            )
        }
    ) {
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = stringResource(when {
                showRingerMode -> R.string.w4s_ringer_mode_indicator
                showVolume -> R.string.w4s_volume_indicator
                else -> R.string.w4s_indicators_off
            }),
            targetHeight = stageTargetHeight
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = when {
                        showRingerMode -> if (isExpandedPreview) IslandDemoState.RingerModeExpanded else IslandDemoState.SilentModeCompact
                        showVolume -> IslandDemoState.MediaVolumeCompact
                        else -> IslandDemoState.Minimal
                    },
                    onExpandedChange = { isExpandedPreview = it },
                    mediaVolumeHudLevel = 0.64f,
                    ringerMode = com.blur.notch.notificationbar.data.model.RingerModeType.SILENT
                )
            }
        }

        AppSectionSpacer()
        StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))
        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_indicators))
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_ringer_mode_indicator),
                subtitle = stringResource(R.string.w4s_show_normal_silent_and_vibrate_changes),
                glyph = PillGlyph.Bell,
                checked = showRingerMode,
                trailingLabel = if (soundLocked) stringResource(R.string.pro_mark) else null,
                onCheckedChange = {
                    if (soundLocked) showLock = true
                    else scope.launch { preferences.setShowRingerModeIndicator(it) }
                }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_mute_indicator),
                subtitle = stringResource(R.string.w4s_show_the_island_when_the_phone),
                glyph = PillGlyph.BellSlash,
                checked = showMute,
                enabled = showRingerMode,
                trailingLabel = if (soundLocked) stringResource(R.string.pro_mark) else null,
                onCheckedChange = {
                    if (soundLocked) showLock = true
                    else scope.launch { preferences.setMuteIndicatorEnabled(it) }
                }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_vibrate_indicator),
                subtitle = stringResource(R.string.w4s_show_the_island_when_the_phone_2),
                glyph = PillGlyph.Waveform,
                checked = showVibrate,
                enabled = showRingerMode,
                trailingLabel = if (soundLocked) stringResource(R.string.pro_mark) else null,
                onCheckedChange = {
                    if (soundLocked) showLock = true
                    else scope.launch { preferences.setVibrateIndicatorEnabled(it) }
                }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_volume_indicator),
                subtitle = stringResource(R.string.w4s_show_live_ringer_and_media_volume),
                glyph = PillGlyph.Speaker,
                checked = showVolume,
                trailingLabel = if (soundLocked) stringResource(R.string.pro_mark) else null,
                onCheckedChange = {
                    if (soundLocked) showLock = true
                    else scope.launch { preferences.setShowVolumeIndicator(it) }
                }
            )
        }

        AppSectionSpacer()

        AppFootnote(stringResource(R.string.w4s_sound_events_are_observed_locally_the))
        QuietBannerPlacement(
            placement = AdPlacements.SOUND_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )
    }
    if (showLock) {
        com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall(
            feature = com.blur.notch.notificationbar.data.premium.Feature.SOUND_SETTINGS,
            surface = "sound_settings",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}
