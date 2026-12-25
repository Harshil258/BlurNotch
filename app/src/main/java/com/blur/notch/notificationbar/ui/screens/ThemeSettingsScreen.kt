package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.AppThemeMode

@Composable
fun ThemeSettingsScreen(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit
) {
    val context = LocalContext.current
    val entitlements = remember { Entitlements.getInstance(context) }
    val canUseTheme by remember { entitlements.canUseFlow(Feature.THEME_SETTINGS) }
        .collectAsState(initial = entitlements.canUse(Feature.THEME_SETTINGS))
    val themeLocked = !canUseTheme
    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_theme),
                subtitle = stringResource(R.string.w4s_choose_how_the_app_looks),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(stringResource(R.string.settings_preview))
        AppStage(modifier = Modifier.appReveal(1)) {
            val open = remember { androidx.compose.runtime.mutableStateOf(false) }
            UserIslandStyle {
                BlurNotchPill(
                    state = if (open.value) IslandDemoState.MusicExpanded else IslandDemoState.MusicCompact,
                    musicTrack = previewMusicTrack(androidx.compose.ui.platform.LocalContext.current),
                    onExpandedChange = { open.value = it }
                )
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.style_tab_appearance))
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppThemeMode.entries.forEachIndexed { index, option ->
                ThemeOptionRow(
                    mode = option,
                    selected = option == themeMode,
                    locked = themeLocked,
                    onClick = {
                        if (themeLocked) onNavigateToPremium() else onThemeModeChange(option)
                    }
                )
                if (index < AppThemeMode.entries.lastIndex) AppRowDivider()
            }
        }
        AppFootnote(stringResource(R.string.w4s_system_follows_your_device_light_and))
        QuietBannerPlacement(
            placement = AdPlacements.THEME_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )
    }
}

@Composable
private fun ThemeOptionRow(
    mode: AppThemeMode,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val glyph = when (mode) {
            AppThemeMode.System -> PillGlyph.Settings
            AppThemeMode.Light -> PillGlyph.SunMax
            AppThemeMode.Dark -> PillGlyph.Moon
        }
        AppGlyphBadge(glyph = glyph)
        Spacer(modifier = Modifier.width(AppTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(text = mode.label, style = AppTheme.typography.body, fontWeight = FontWeight.Medium)
                if (locked) {
                    AppStatusPill(
                        text = stringResource(R.string.pro_mark),
                        color = AppTheme.colors.pro,
                        showDot = false,
                        modifier = Modifier.padding(start = AppTheme.spacing.sm)
                    )
                }
            }
            AppText(
                text = when (mode) {
                    AppThemeMode.System -> stringResource(R.string.w4s_match_your_device)
                    AppThemeMode.Light -> stringResource(R.string.w4s_light_backgrounds)
                    AppThemeMode.Dark -> stringResource(R.string.w4s_dark_backgrounds)
                },
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary
            )
        }
        if (selected) {
            PillIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.accent, size = AppTheme.layout.iconSmall)
        }
    }
}
