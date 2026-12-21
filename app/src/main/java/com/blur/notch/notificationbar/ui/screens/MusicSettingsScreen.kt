package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppButton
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
fun MusicSettingsScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit,
    onStyleIsland: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLock by remember { mutableStateOf(false) }
    val preferences = remember { AuroraPreferences(context) }
    val entitlements = remember { Entitlements.getInstance(context) }

    val musicIslandEnabled by preferences.musicIslandEnabled.collectAsState(initial = true)
    val compactMusicControls by preferences.compactMusicControls.collectAsState(initial = false)
    val canUseCompactMusic by remember { entitlements.canUseFlow(Feature.COMPACT_MUSIC) }
        .collectAsState(initial = entitlements.canUse(Feature.COMPACT_MUSIC))
    val compactMusicControlsEnabled = compactMusicControls && canUseCompactMusic
    val musicLongPressVolume by preferences.musicLongPressVolume.collectAsState(initial = false)
    val onlineLyrics by preferences.onlineLyrics.collectAsState(initial = false)
    val canUseOnlineLyrics by remember { entitlements.canUseFlow(Feature.ONLINE_LYRICS) }
        .collectAsState(initial = entitlements.canUse(Feature.ONLINE_LYRICS))
    var showLyricsLock by remember { mutableStateOf(false) }

    var isExpandedPreview by remember { mutableStateOf(true) }

    val stageTargetHeight = if (isExpandedPreview && !compactMusicControlsEnabled) 238.dp else 116.dp

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Music & media",
                subtitle = "Album art and playback controls",
                onBack = onBack
            )
        }
    ) {
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = if (compactMusicControlsEnabled) "Compact controls enabled"
            else if (isExpandedPreview) "Tap the island to collapse" else "Tap the island to expand",
            targetHeight = stageTargetHeight
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = if (isExpandedPreview && !compactMusicControlsEnabled) IslandDemoState.MusicExpanded
                    else IslandDemoState.MusicCompact,
                    musicTrack = com.blur.notch.notificationbar.data.model.MusicTrack(
                        "Starboy", "The Weeknd", durationMs = 230_000L, positionMs = 96_000L
                    ),
                    musicIsPlaying = true,
                    onTap = {
                        if (!compactMusicControlsEnabled) isExpandedPreview = !isExpandedPreview
                    }
                )
            }
        }

        AppSectionSpacer()
        StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))
        AppSectionSpacer()

        AppSectionTitle("Playback and layout")
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppToggleRow(
                title = "Show island for music",
                subtitle = "Display album art whenever audio is playing",
                glyph = PillGlyph.Music,
                checked = musicIslandEnabled,
                onCheckedChange = { scope.launch { preferences.setMusicIslandEnabled(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Compact music controls",
                subtitle = if (canUseCompactMusic) {
                    "Keep playback in the smaller island"
                } else {
                    "Pro · Keep playback in the smaller island"
                },
                glyph = PillGlyph.Expand,
                checked = compactMusicControlsEnabled,
                enabled = musicIslandEnabled,
                trailingLabel = if (canUseCompactMusic) null else "PRO",
                onCheckedChange = {
                    if (canUseCompactMusic) {
                        scope.launch { preferences.setCompactMusicControls(it) }
                    } else {
                        showLock = true
                    }
                }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Long-press to adjust volume",
                subtitle = "Hold the island, then slide",
                glyph = PillGlyph.Speaker,
                checked = musicLongPressVolume,
                enabled = musicIslandEnabled,
                onCheckedChange = { scope.launch { preferences.setMusicLongPressVolume(it) } }
            )
            AppRowDivider()
            // D-141: the only setting that sends song data off the phone, so the disclosure sits on the row itself.
            AppToggleRow(
                title = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.online_lyrics_title),
                subtitle = androidx.compose.ui.res.stringResource(
                    if (canUseOnlineLyrics) com.blur.notch.notificationbar.R.string.online_lyrics_subtitle
                    else com.blur.notch.notificationbar.R.string.online_lyrics_subtitle_pro
                ),
                glyph = PillGlyph.Music,
                checked = onlineLyrics && canUseOnlineLyrics,
                enabled = musicIslandEnabled,
                trailingLabel = if (canUseOnlineLyrics) null else "PRO",
                onCheckedChange = { on ->
                    if (on && !canUseOnlineLyrics) showLyricsLock = true else scope.launch { preferences.setOnlineLyrics(on) }
                }
            )
        }

        AppSectionSpacer()

        AppButton(
            text = "Preview media playback",
            glyph = PillGlyph.Play,
            onClick = { isExpandedPreview = true }
        )
        AppFootnote("Media info comes from the app that is currently playing.")
        QuietBannerPlacement(
            placement = AdPlacements.MUSIC_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )
    }
    if (showLyricsLock) {
        com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall(
            feature = Feature.ONLINE_LYRICS,
            surface = "online_lyrics",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLyricsLock = false }
        )
    }
    if (showLock) {
        com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall(
            feature = com.blur.notch.notificationbar.data.premium.Feature.COMPACT_MUSIC,
            surface = "music_settings",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}
