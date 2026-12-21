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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.island.system.IdleWidgetKind
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.dialogs.ResetConfirmationDialog
import com.blur.notch.notificationbar.ui.kit.AppButton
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

    var showResetDialog by remember { mutableStateOf(false) }
    val sliderPadding = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Other notch settings",
                subtitle = "Auto-hide, idle widgets and fullscreen",
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle("Preview")
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = "Idle island",
            targetHeight = 116.dp
        ) {
            UserIslandStyle { BlurNotchPill(state = IslandDemoState.Idle) }
        }

        AppSectionSpacer()

        AppSectionTitle("Activity layout")
        AppListCard {
            AppToggleRow(
                title = "Icon-only timer",
                subtitle = "Show the timer icon while controls are closed",
                glyph = PillGlyph.Timer,
                checked = iconOnlyActivities,
                onCheckedChange = { scope.launch { preferences.setIconOnlyActivities(it) } }
            )
        }

        AppSectionSpacer()

        AppSectionTitle("Idle auto-hide")
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppToggleRow(
                title = "Auto-hide when idle",
                subtitle = "Shrink to a small circle after inactivity",
                glyph = PillGlyph.Timer,
                checked = idleAutoHideEnabled,
                onCheckedChange = { scope.launch { preferences.setIdleAutoHideEnabled(it) } }
            )

            if (idleAutoHideEnabled) {
                AppRowDivider()
                AppSlider(
                    modifier = sliderPadding,
                    title = "Auto-hide timing",
                    value = idleAutoHideTimeoutSeconds.toFloat(),
                    valueRange = 3f..30f,
                    valueFormatter = { "${it.roundToInt()}s" },
                    onValueChange = { scope.launch { preferences.setIdleAutoHideTimeoutSeconds(it.roundToInt()) } }
                )
            }
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.settings_close_after_section))
        AppListCard(modifier = Modifier.appReveal(3)) {
            Column(modifier = sliderPadding, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                AppSlider(
                    title = stringResource(R.string.settings_close_after),
                    value = closeAfterSeconds.toFloat(),
                    valueRange = AuroraPreferences.CLOSE_AFTER_RANGE.first.toFloat()..AuroraPreferences.CLOSE_AFTER_RANGE.last.toFloat(),
                    valueFormatter = { context.getString(R.string.settings_close_after_value, it.roundToInt()) },
                    onValueChange = { scope.launch { preferences.setCloseAfterSeconds(it.roundToInt()) } }
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    CLOSE_AFTER_PRESETS.forEach { seconds ->
                        AppChip(
                            label = stringResource(R.string.settings_close_after_value, seconds),
                            selected = closeAfterSeconds == seconds,
                            onClick = { scope.launch { preferences.setCloseAfterSeconds(seconds) } }
                        )
                    }
                }
            }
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

        AppSectionTitle("Visibility and interaction")
        AppListCard(modifier = Modifier.appReveal(5)) {
            AppToggleRow(
                title = "Hide in games and fullscreen",
                subtitle = "Prevent accidental touches during gaming and video playback",
                glyph = PillGlyph.Play,
                checked = notchGameModeHide,
                onCheckedChange = { scope.launch { preferences.setNotchGameModeHide(it) } }
            )
        }

        AppSectionSpacer()

        AppButton(
            text = "Reset other settings to defaults",
            glyph = PillGlyph.Reset,
            onClick = { showResetDialog = true }
        )
        AppFootnote("Restores idle auto-hide, close timing, idle widgets and fullscreen hiding to factory configuration.")
        QuietBannerPlacement(
            placement = AdPlacements.OTHER_NOTCH_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )

        if (showResetDialog) {
            ResetConfirmationDialog(
                title = "Reset other settings?",
                message = "Idle auto-hide, close timing, idle widgets and fullscreen hiding go back to their defaults.",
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
