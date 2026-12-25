package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes

private data class GestureStep(
    @StringRes val title: Int,
    @StringRes val description: Int,
    val glyph: PillGlyph
)

private val GESTURE_STEPS = listOf(
    GestureStep(R.string.w4m_help_tap_title, R.string.w4m_help_tap_desc, PillGlyph.Chat),
    GestureStep(R.string.w4m_help_hold_title, R.string.w4m_help_hold_desc, PillGlyph.Controls),
    GestureStep(R.string.w4m_help_swipe_side_title, R.string.w4m_help_swipe_side_desc, PillGlyph.ChevronRight),
    GestureStep(R.string.w4m_help_swipe_up_title, R.string.w4m_help_swipe_up_desc, PillGlyph.NavigationStraight)
)

@Composable
fun HelpGuideScreen(
    onBack: () -> Unit,
    onNavigateGestures: () -> Unit = {}
) {
    var tried by remember { mutableStateOf(false) }
    AppScreen(
        topBar = { AppTopBar(title = stringResource(R.string.w4m_help_title), onBack = onBack) }
    ) {
        AppSectionTitle(stringResource(R.string.w4m_help_try))
        AppStage(caption = stringResource(R.string.w4m_help_stage)) {
            BlurNotchPill(
                state = if (tried) IslandDemoState.MusicExpanded else IslandDemoState.MusicCompact,
                musicTrack = previewMusicTrack(LocalContext.current, PREVIEW_MUSIC_DURATION_MS / 3),
                musicIsPlaying = true,
                onExpandedChange = { tried = it }
            )
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_help_gestures))
        AppListCard {
            GESTURE_STEPS.forEachIndexed { index, step ->
                if (index > 0) AppRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppGlyphBadge(glyph = step.glyph)
                    Spacer(modifier = Modifier.width(AppTheme.spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(text = stringResource(step.title), style = AppTheme.typography.body, fontWeight = FontWeight.Medium)
                        AppText(
                            text = stringResource(step.description),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                    }
                }
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_help_customize))
        AppListCard {
            AppNavRow(
                title = stringResource(R.string.w4m_help_settings),
                subtitle = stringResource(R.string.w4m_help_settings_sub),
                glyph = PillGlyph.Controls,
                onClick = onNavigateGestures
            )
        }
        com.blur.notch.notificationbar.ui.components.QuietBannerPlacement(
            placement = com.blur.notch.notificationbar.data.premium.AdPlacements.HELP_BANNER
        )
        AppSectionSpacer()
    }
}
