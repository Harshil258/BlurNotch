package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PrecisePixelControl
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.platform.rememberDisplayGeometry
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun DisplaySettingsScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit,
    onCustomizeLook: () -> Unit = {},
    onAlignCamera: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }

    val display = rememberDisplayGeometry().key
    val savedVerticalOffset by remember(display) { preferences.verticalOffsetFor(display) }.collectAsState(
        initial = AuroraPreferences.DEFAULT_VERTICAL_OFFSET_DP
    )
    val savedHorizontalOffset by remember(display) { preferences.horizontalOffsetFor(display) }.collectAsState(
        initial = AuroraPreferences.DEFAULT_HORIZONTAL_OFFSET_DP
    )
    val savedIdleAutoHide by preferences.idleAutoHideEnabled.collectAsState(initial = false)
    val savedIdleTimeout by preferences.idleAutoHideTimeoutSeconds.collectAsState(initial = 10)
    val savedCutoutMode by preferences.cameraCutoutMode.collectAsState(initial = false)
    val savedCutoutSize by preferences.cutoutSizePx.collectAsState(initial = 80)
    val notchGameModeHide by preferences.notchGameModeHide.collectAsState(initial = false)

    var verticalOffset by remember(savedVerticalOffset) {
        mutableFloatStateOf(savedVerticalOffset.toFloat())
    }
    var horizontalOffset by remember(savedHorizontalOffset) {
        mutableFloatStateOf(savedHorizontalOffset.toFloat())
    }
    var selectedCutoutIndex by remember { mutableIntStateOf(1) }

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_notch_alignment),
                subtitle = stringResource(R.string.w4s_fit_the_island_around_your_camera),
                onBack = onBack
            )
        }
    ) {

        AppSectionTitle(stringResource(R.string.settings_preview))
        AppCard(padding = AppTheme.spacing.md) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(AppTheme.radius.lg))
                    .background(AppTheme.colors.background)
                    .border(
                        0.5.dp,
                        AppTheme.colors.border,
                        RoundedCornerShape(AppTheme.radius.lg)
                    )
            ) {
                // Simulated camera punch hole
                Box(
                    modifier = Modifier
                        .align(
                            when (selectedCutoutIndex) {
                                0 -> Alignment.TopStart
                                2 -> Alignment.TopEnd
                                else -> Alignment.TopCenter
                            }
                        )
                        .offset(
                            x = if (selectedCutoutIndex == 1) 0.dp else 22.dp * (if (selectedCutoutIndex == 0) 1 else -1),
                            y = 14.dp
                        )
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(AppTheme.colors.textPrimary.copy(alpha = 0.25f))
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(
                            x = horizontalOffset.dp,
                            y = verticalOffset.dp
                        )
                ) {
                    UserIslandStyle {
                        BlurNotchPill(
                            state = IslandDemoState.Minimal,
                            cameraCutoutMode = savedCutoutMode,
                            cutoutSizePx = savedCutoutSize
                        )
                    }
                }
            }

        }
        AppFootnote(stringResource(R.string.w4s_adjust_the_controls_until_the_island))

        AppSectionSpacer()

        AppListCard(modifier = Modifier.appReveal(1)) {
            AppNavRow(
                title = stringResource(R.string.w4s_customize_look),
                subtitle = stringResource(R.string.w4s_width_shape_colour_and_motion_in),
                glyph = PillGlyph.Palette,
                accent = AppTheme.colors.accent,
                onClick = onCustomizeLook
            )
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.style_section_presets))
        Column(
            modifier = Modifier.appReveal(1),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    AppButton(
                        text = stringResource(R.string.w4s_center),
                        glyph = PillGlyph.Notch,
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedCutoutIndex = 1
                            verticalOffset = 12f
                            horizontalOffset = 0f
                            scope.launch {
                                preferences.setVerticalOffset(12, display)
                                preferences.setHorizontalOffset(0, display)
                            }
                        }
                    )
                    AppButton(
                        text = stringResource(R.string.w4s_left),
                        glyph = PillGlyph.ChevronLeft,
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedCutoutIndex = 0
                            verticalOffset = 12f
                            horizontalOffset = -80f
                            scope.launch {
                                preferences.setVerticalOffset(12, display)
                                preferences.setHorizontalOffset(-80, display)
                            }
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    AppButton(
                        text = stringResource(R.string.w4s_monobrow),
                        glyph = PillGlyph.Notch,
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedCutoutIndex = 1
                            verticalOffset = 0f
                            horizontalOffset = 0f
                            scope.launch {
                                preferences.setVerticalOffset(0, display)
                                preferences.setHorizontalOffset(0, display)
                            }
                        }
                    )
                    AppButton(
                        text = stringResource(R.string.notif_style_compact),
                        glyph = PillGlyph.Controls,
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedCutoutIndex = 1
                            verticalOffset = 10f
                            horizontalOffset = 0f
                            scope.launch {
                                preferences.setVerticalOffset(10, display)
                                preferences.setHorizontalOffset(0, display)
                            }
                        }
                    )
                }
        }
        AppFootnote(stringResource(R.string.w4s_one_tap_setups_for_common_camera))

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_camera_position))
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppSegmented(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                options = listOf(stringResource(R.string.w4s_left), stringResource(R.string.w4s_centre), stringResource(R.string.w4s_right_2)),
                selectedIndex = selectedCutoutIndex,
                onOptionSelected = { selectedCutoutIndex = it }
            )
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_position))
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppNavRow(
                title = stringResource(R.string.w4s_align_with_camera),
                subtitle = stringResource(R.string.w4s_see_the_camera_through_the_island),
                glyph = PillGlyph.Camera,
                accent = AppTheme.colors.accent,
                onClick = onAlignCamera
            )
            AppRowDivider()
            PrecisePixelControl(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                title = stringResource(R.string.w4s_distance_from_top),
                value = verticalOffset.roundToInt(),
                range = -20..80,
                unit = "dp",
                onChange = { value ->
                    verticalOffset = value.toFloat()
                    scope.launch { preferences.setVerticalOffset(value, display) }
                }
            )

            AppRowDivider()
            PrecisePixelControl(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                title = stringResource(R.string.w4s_horizontal_offset),
                value = horizontalOffset.roundToInt(),
                range = -200..200,
                unit = "dp",
                onChange = { value ->
                    horizontalOffset = value.toFloat()
                    scope.launch { preferences.setHorizontalOffset(value, display) }
                }
            )
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_behavior))
        AppListCard(modifier = Modifier.appReveal(5)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_auto_hide_when_idle),
                subtitle = stringResource(R.string.w4s_hide_when_nothing_is_playing_or),
                glyph = PillGlyph.Moon,
                checked = savedIdleAutoHide,
                onCheckedChange = { checked ->
                    scope.launch { preferences.setIdleAutoHideEnabled(checked) }
                }
            )

            if (savedIdleAutoHide) {
                AppRowDivider()
                Column(modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)) {
                    AppSlider(
                        title = stringResource(R.string.w4s_auto_hide_delay),
                        value = savedIdleTimeout.toFloat(),
                        valueRange = 5f..30f,
                        valueFormatter = { "${it.roundToInt()}s" },
                        onValueChange = { value ->
                            scope.launch { preferences.setIdleAutoHideTimeoutSeconds(value.roundToInt()) }
                        }
                    )
                }
            }

            AppRowDivider()

            AppToggleRow(
                title = stringResource(R.string.w4s_camera_cutout_mode),
                subtitle = stringResource(R.string.w4s_shrink_to_a_dot_over_the),
                glyph = PillGlyph.Camera,
                checked = savedCutoutMode,
                onCheckedChange = { checked ->
                    scope.launch { preferences.setCameraCutoutMode(checked) }
                }
            )

            if (savedCutoutMode) {
                AppRowDivider()
                Column(modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)) {
                    PrecisePixelControl(
                        title = stringResource(R.string.w4s_cutout_dot_size),
                        value = savedCutoutSize,
                        range = 40..140,
                        unit = "px",
                        onChange = { value ->
                            scope.launch { preferences.setCutoutSizePx(value) }
                        }
                    )
                }
            }
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_fullscreen))
        AppListCard(modifier = Modifier.appReveal(8)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_hide_in_fullscreen),
                subtitle = stringResource(R.string.w4s_hide_during_fullscreen_video_and_games),
                glyph = PillGlyph.Play,
                checked = notchGameModeHide,
                onCheckedChange = { scope.launch { preferences.setNotchGameModeHide(it) } }
            )
        }

        AppSectionSpacer()

        AppButton(
            text = stringResource(R.string.w4s_reset_to_defaults),
            glyph = PillGlyph.Reset,
            style = AppButtonStyle.Secondary,
            onClick = {
                verticalOffset = AuroraPreferences.DEFAULT_VERTICAL_OFFSET_DP.toFloat()
                horizontalOffset = AuroraPreferences.DEFAULT_HORIZONTAL_OFFSET_DP.toFloat()
                selectedCutoutIndex = 1
                scope.launch {
                    preferences.resetNotchDisplayToDefaults()
                }
            }
        )
        AppFootnote(stringResource(R.string.w4s_all_alignment_controls_are_free))
        QuietBannerPlacement(
            placement = AdPlacements.DISPLAY_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )
    }
}
