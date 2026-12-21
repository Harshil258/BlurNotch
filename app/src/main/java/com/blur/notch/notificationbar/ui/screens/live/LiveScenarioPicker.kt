package com.blur.notch.notificationbar.ui.screens.live

import com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator
import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.QuietNativePlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.model.ActionUtilityAction
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.ActionAppShortcut
import com.blur.notch.notificationbar.data.model.ActionCustomShortcut
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.DummyData
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.LiveCapabilityStatus
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.model.defaultActionSystemTiles
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.actionControlExpandedHeight
import com.blur.notch.notificationbar.ui.components.isCompactPresentation
import com.blur.notch.notificationbar.ui.components.usesCompanionBubble
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppChip
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppLargeTitle
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppProgressBar
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import android.content.Context
import com.blur.notch.notificationbar.ui.screens.PlaygroundStateItem
import com.blur.notch.notificationbar.ui.screens.experienceCategory
import com.blur.notch.notificationbar.ui.screens.categoryLabelRes
import androidx.compose.ui.res.stringResource

/** Scenario switcher: category + position, title, previous / next, Browse. */
@Composable
internal fun ScenarioSwitcherCard(
    category: String,
    label: String,
    position: Int,
    total: Int,
    onBrowse: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier,
        padding = AppTheme.spacing.md
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(AppTheme.radius.md))
                    .clickable(role = Role.Button, onClick = onBrowse)
                    .padding(horizontal = AppTheme.spacing.xs, vertical = 4.dp)
            ) {
                AppText(
                    text = stringResource(R.string.live_scenario_position, category.uppercase(), position, total),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                AppText(
                    text = label,
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AppIconButton(
                glyph = PillGlyph.ChevronLeft,
                contentDescription = stringResource(R.string.live_previous_scenario),
                onClick = onPrevious
            )
            AppIconButton(
                glyph = PillGlyph.ChevronRight,
                contentDescription = stringResource(R.string.live_next_scenario),
                onClick = onNext
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(AppTheme.radius.md))
                    .background(AppTheme.colors.surfaceVariant)
                    .clickable(role = Role.Button, onClick = onBrowse)
                    .padding(horizontal = AppTheme.spacing.md),
                contentAlignment = Alignment.Center
            ) {
                AppText(
                    text = stringResource(R.string.live_browse),
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.textPrimary
                )
            }
        }
    }
}

/** Shown while a demo is pinned to the real overlay. */
@Composable
internal fun PinnedSimulationBanner(onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.radius.md))
            .background(AppTheme.colors.success.copy(alpha = 0.12f))
            .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = stringResource(R.string.live_pinned_to_overlay),
            style = AppTheme.typography.caption,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.success
        )
        AppText(
            text = stringResource(R.string.live_clear),
            style = AppTheme.typography.caption,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.error,
            modifier = Modifier
                .clickable(onClick = onClear)
                .padding(horizontal = AppTheme.spacing.xs, vertical = 4.dp)
        )
    }
}

/**
 * Island-off state: demos still play on the stage, but nothing reaches the real overlay.
 * [needsPermission] picks the copy; [onTurnOn] reuses Home's enable / permission action.
 */
@Composable
internal fun IslandOffBanner(needsPermission: Boolean, onTurnOn: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier, padding = AppTheme.spacing.md) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PillIcon(glyph = PillGlyph.Shield, tint = AppTheme.colors.warning, size = 18.dp)
            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
            AppText(
                text = stringResource(R.string.live_island_off_title),
                style = AppTheme.typography.h3,
                color = AppTheme.colors.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
        AppText(
            text = stringResource(
                if (needsPermission) R.string.live_island_off_permission_body else R.string.live_island_off_body
            ),
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        AppButton(
            text = stringResource(R.string.live_island_off_turn_on),
            glyph = PillGlyph.Play,
            onClick = onTurnOn
        )
    }
}

internal const val ALL_CATEGORY = "All"

/** Searchable, category-filtered list of every scenario. Filter state is hoisted to the screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExperiencePickerSheet(
    catalog: List<PlaygroundStateItem>,
    categories: List<String>,
    selectedLabel: String,
    category: String,
    onCategoryChange: (String) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val inCategory = remember(category, catalog) {
        catalog.filter { category == ALL_CATEGORY || it.experienceCategory() == category }
    }
    val res = androidx.compose.ui.platform.LocalContext.current.resources
    val matchingSpecs = remember(inCategory, query, res) {
        val q = query.trim()
        inCategory.filter { item ->
            q.isEmpty() ||
                res.getString(item.title).contains(q, ignoreCase = true) ||
                res.getString(item.detail).contains(q, ignoreCase = true) ||
                res.getString(categoryLabelRes(item.experienceCategory())).contains(q, ignoreCase = true)
        }
    }

    AppSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.live_picker_title),
        subtitle = stringResource(R.string.live_picker_subtitle, catalog.size),
        showClose = true
    ) {
        AppSearchField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.live_picker_search)
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
        ) {
            categories.forEach { chip ->
                AppChip(
                    label = if (chip == ALL_CATEGORY) stringResource(R.string.live_picker_all) else stringResource(categoryLabelRes(chip)),
                    selected = category == chip,
                    onClick = { onCategoryChange(chip) }
                )
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        // "N of M on": how many scenarios in this filter run automatically on a real device.
        AppText(
            text = stringResource(R.string.live_picker_auto_count, autoLiveCount(inCategory), inCategory.size),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        if (matchingSpecs.isEmpty()) {
            AppText(
                text = stringResource(R.string.live_picker_empty),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                modifier = Modifier.padding(vertical = AppTheme.spacing.lg)
            )
        } else {
            AppListCard {
                matchingSpecs.forEachIndexed { idx, spec ->
                    if (idx > 0) AppRowDivider()
                    val isCurrent = spec.label == selectedLabel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(spec.label)
                            }
                            .heightIn(min = 56.dp)
                            .padding(
                                horizontal = AppTheme.layout.cardPadding,
                                vertical = AppTheme.spacing.sm
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = stringResource(spec.title),
                                style = AppTheme.typography.body,
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isCurrent) AppTheme.colors.accent else AppTheme.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            AppText(
                                text = stringResource(R.string.live_picker_row_detail, stringResource(categoryLabelRes(spec.experienceCategory())), stringResource(spec.detail)),
                                style = AppTheme.typography.caption,
                                color = AppTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isCurrent) {
                            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                            PillIcon(
                                glyph = PillGlyph.Check,
                                tint = AppTheme.colors.accent,
                                size = 16.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
