package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.island.system.IdleWidgetKind
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.dialogs.ResetConfirmationDialog
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.kit.AppChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CLOSE_AFTER_PRESETS = listOf(4, 8, 12, 20, 30)

@Composable
fun OtherNotchSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    LaunchedEffect(preferences) { preferences.ensureIdleClockAndDateOff() }

    // Other Notch Settings
    val iconOnlyActivities by preferences.iconOnlyActivities.collectAsState(initial = false)

    val idleAutoHideEnabled by preferences.idleAutoHideEnabled.collectAsState(initial = false)
    val idleAutoHideTimeoutSeconds by preferences.idleAutoHideTimeoutSeconds.collectAsState(initial = 10)
    val idleWidgets by preferences.idleWidgets.collectAsState(initial = emptySet())
    val closeAfterSeconds by preferences.closeAfterSeconds.collectAsState(initial = AuroraPreferences.DEFAULT_CLOSE_AFTER_SECONDS)
    // Calendar access is asked only when the date widget is turned on; the widget works without it.
    val calendarPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }

    val notchGameModeHide by preferences.notchGameModeHide.collectAsState(initial = false)
    val ruleCallsOnLock by preferences.ruleCallsOnLock.collectAsState(initial = true)
    val ruleHideInGames by preferences.ruleHideInGames.collectAsState(initial = true)
    val ruleCallsInGames by preferences.ruleCallsInGames.collectAsState(initial = true)
    val ruleCameraAside by preferences.ruleCameraAside.collectAsState(initial = true)
    val ruleKeepLandscape by preferences.ruleKeepLandscape.collectAsState(initial = false)

    var showResetDialog by remember { mutableStateOf(false) }
    val sliderPadding = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_other_notch_settings),
                subtitle = stringResource(R.string.w4s_auto_hide_idle_widgets_and_fullscreen),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(stringResource(R.string.settings_preview))
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = stringResource(R.string.w4s_idle_island),
            targetHeight = 116.dp
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = IslandDemoState.IdleWidget,
                    idleWidget = com.blur.notch.notificationbar.ui.island.system.IdleWidgetInfo(
                        com.blur.notch.notificationbar.ui.island.system.IdleWidgetKind.CLOCK, "9:41"
                    )
                )
            }
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_activity_layout))
        AppListCard {
            AppToggleRow(
                title = stringResource(R.string.w4s_icon_only_timer),
                subtitle = stringResource(R.string.w4s_show_the_timer_icon_while_controls),
                glyph = PillGlyph.Timer,
                checked = iconOnlyActivities,
                onCheckedChange = { scope.launch { preferences.setIconOnlyActivities(it) } }
            )
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_idle_auto_hide))
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_auto_hide_when_idle),
                subtitle = stringResource(R.string.w4s_hide_when_nothing_is_playing_or),
                glyph = PillGlyph.Timer,
                checked = idleAutoHideEnabled,
                onCheckedChange = { scope.launch { preferences.setIdleAutoHideEnabled(it) } }
            )

            if (idleAutoHideEnabled) {
                AppRowDivider()
                AppSlider(
                    modifier = sliderPadding,
                    title = stringResource(R.string.w4s_auto_hide_timing),
                    value = idleAutoHideTimeoutSeconds.toFloat(),
                    valueRange = 5f..30f,
                    valueFormatter = { "${it.roundToInt()}s" },
                    onValueChange = { scope.launch { preferences.setIdleAutoHideTimeoutSeconds(it.roundToInt()) } }
                )
            }
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.settings_close_after_section))
        AppListCard(modifier = Modifier.appReveal(3)) {
            CloseTimePicker(
                title = stringResource(R.string.settings_close_after),
                seconds = closeAfterSeconds,
                presets = CLOSE_AFTER_PRESETS,
                onChange = { scope.launch { preferences.setCloseAfterSeconds(it) } }
            )
        }
        AppFootnote(stringResource(R.string.settings_close_after_footnote))

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.settings_idle_widgets))
        AppListCard(modifier = Modifier.appReveal(3)) {
            IdleWidgetKind.entries.forEachIndexed { index, kind ->
                if (index > 0) AppRowDivider()
                AppToggleRow(
                    title = stringResource(kind.title),
                    subtitle = stringResource(kind.subtitle),
                    glyph = kind.glyph,
                    checked = kind.name in idleWidgets,
                    onCheckedChange = { on ->
                        scope.launch { preferences.setIdleWidgetEnabled(kind.name, on) }
                        if (on && kind == IdleWidgetKind.DATE && context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) !=
                            android.content.pm.PackageManager.PERMISSION_GRANTED) calendarPermission.launch(android.Manifest.permission.READ_CALENDAR)
                    }
                )
            }
        }
        AppFootnote(stringResource(R.string.settings_idle_widgets_footnote))

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_visibility_and_interaction))
        AppListCard(modifier = Modifier.appReveal(5)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_hide_in_games_and_fullscreen),
                subtitle = stringResource(R.string.w4s_prevent_accidental_touches_during_gaming),
                glyph = PillGlyph.Play,
                checked = notchGameModeHide,
                onCheckedChange = { scope.launch { preferences.setNotchGameModeHide(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.rule_calls_on_lock_title),
                subtitle = stringResource(R.string.rule_calls_on_lock_subtitle),
                glyph = PillGlyph.Lock,
                checked = ruleCallsOnLock,
                onCheckedChange = { scope.launch { preferences.setRuleCallsOnLock(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.rule_hide_in_games_title),
                subtitle = stringResource(R.string.rule_hide_in_games_subtitle),
                glyph = PillGlyph.Play,
                checked = ruleHideInGames,
                onCheckedChange = { scope.launch { preferences.setRuleHideInGames(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.rule_calls_in_games_title),
                subtitle = stringResource(R.string.rule_calls_in_games_subtitle),
                glyph = PillGlyph.Phone,
                checked = ruleCallsInGames,
                onCheckedChange = { scope.launch { preferences.setRuleCallsInGames(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.rule_camera_aside_title),
                subtitle = stringResource(R.string.rule_camera_aside_subtitle),
                glyph = PillGlyph.Camera,
                checked = ruleCameraAside,
                onCheckedChange = { scope.launch { preferences.setRuleCameraAside(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.rule_keep_landscape_title),
                subtitle = stringResource(R.string.rule_keep_landscape_subtitle),
                glyph = PillGlyph.Timer,
                checked = ruleKeepLandscape,
                onCheckedChange = { scope.launch { preferences.setRuleKeepLandscape(it) } }
            )
        }

        AppSectionSpacer()

        com.blur.notch.notificationbar.ui.kit.AppTextButton(
            text = stringResource(R.string.w4s_reset_other_settings_to_defaults),
            color = AppTheme.colors.error,
            modifier = Modifier.fillMaxWidth(),
            onClick = { showResetDialog = true }
        )
        AppFootnote(stringResource(R.string.w4s_restores_idle_auto_hide_close_timing))
        QuietBannerPlacement(
            placement = AdPlacements.OTHER_NOTCH_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )

        if (showResetDialog) {
            ResetConfirmationDialog(
                title = stringResource(R.string.w4s_reset_other_settings),
                message = stringResource(R.string.w4s_idle_auto_hide_close_timing_idle),
                onDismiss = { showResetDialog = false },
                onConfirmReset = {
                    scope.launch {
                        preferences.resetOtherNotchSettingsToDefaults()
                    }
                }
            )
        }
    }
}

/** Seconds slider plus quick picks, for every "how long does it stay" setting. */
@Composable
internal fun CloseTimePicker(title: String, seconds: Int, presets: List<Int>, onChange: (Int) -> Unit) {
    val res = androidx.compose.ui.platform.LocalResources.current
    Column(
        modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        AppSlider(
            title = title,
            value = seconds.toFloat(),
            valueRange = AuroraPreferences.CLOSE_AFTER_RANGE.first.toFloat()..AuroraPreferences.CLOSE_AFTER_RANGE.last.toFloat(),
            valueFormatter = { res.getString(R.string.settings_close_after_value, it.roundToInt()) },
            onValueChange = { onChange(it.roundToInt()) }
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            presets.forEach { preset ->
                AppChip(
                    label = stringResource(R.string.settings_close_after_value, preset),
                    selected = seconds == preset,
                    onClick = { onChange(preset) }
                )
            }
        }
    }
}
