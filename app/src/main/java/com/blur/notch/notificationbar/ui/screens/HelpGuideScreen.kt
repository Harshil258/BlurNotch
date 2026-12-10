package com.blur.notch.notificationbar.ui.screens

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

private data class GestureStep(
    val title: String,
    val description: String,
    val glyph: PillGlyph
)

private val GESTURE_STEPS = listOf(
    GestureStep("Tap", "Open the app or expand the alert", PillGlyph.Chat),
    GestureStep("Touch and hold", "Show quick controls like flashlight and camera", PillGlyph.Controls),
    GestureStep("Double tap", "Run the shortcut you choose", PillGlyph.Lock),
    GestureStep("Swipe left or right", "Dismiss an alert or skip a track", PillGlyph.ChevronRight),
    GestureStep("Swipe up", "Collapse an expanded island", PillGlyph.NavigationStraight)
)

@Composable
fun HelpGuideScreen(
    onBack: () -> Unit,
    onNavigateGestures: () -> Unit = {}
) {
    AppScreen(
        topBar = { AppTopBar(title = "Gestures guide", onBack = onBack) }
    ) {
        AppSectionTitle("Try it")
        AppStage(caption = "Tap the island") {
            BlurNotchPill(
                state = IslandDemoState.Minimal,
                modifier = Modifier,
                onTap = {}
            )
        }

        AppSectionSpacer()
        AppSectionTitle("Gestures")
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
                    AppGlyphBadge(glyph = step.glyph, tint = AppTheme.colors.accent)
                    Spacer(modifier = Modifier.width(AppTheme.spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(text = step.title, style = AppTheme.typography.body, fontWeight = FontWeight.Medium)
                        AppText(
                            text = step.description,
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                    }
                }
            }
        }

        AppSectionSpacer()
        AppSectionTitle("Customize")
        AppListCard {
            AppNavRow(
                title = "Gesture settings",
                subtitle = "Change what tap, double tap and hold do",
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
