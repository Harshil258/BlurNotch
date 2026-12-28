package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.components.TapResultArt
import com.blur.notch.notificationbar.ui.kit.AppOptionCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppRowPlaceholders

import com.blur.notch.notificationbar.ui.kit.AppSearchField

import com.blur.notch.notificationbar.data.model.GestureActionCatalog

import kotlinx.coroutines.withContext

import kotlinx.coroutines.Dispatchers

import androidx.compose.runtime.LaunchedEffect

import android.content.Intent

import androidx.annotation.StringRes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.blur.notch.notificationbar.data.model.IslandInteractionPolicy
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.motion.appReveal
import kotlinx.coroutines.launch

private class GestureActionOption(val key: String, @StringRes val label: Int, @StringRes val group: Int)

// D-99: grouped catalogue; Home / Power menu / Assistant / media / Open app came from the Motu audit.
private val AVAILABLE_GESTURE_ACTIONS = listOf(
    GestureActionOption("EXPAND_COLLAPSE", R.string.gesture_action_expand, R.string.gesture_group_island),
    GestureActionOption("QUICK_CONTROLS", R.string.gesture_action_quick_controls, R.string.gesture_group_island),
    GestureActionOption("PREV_NOTIFICATION", R.string.gesture_action_prev_notification, R.string.gesture_group_island),
    GestureActionOption("NEXT_NOTIFICATION", R.string.gesture_action_next_notification, R.string.gesture_group_island),
    GestureActionOption(GestureActionCatalog.HOME, R.string.gesture_action_home, R.string.gesture_group_system),
    GestureActionOption("BACK", R.string.gesture_action_back, R.string.gesture_group_system),
    GestureActionOption("RECENTS", R.string.gesture_action_recents, R.string.gesture_group_system),
    GestureActionOption("NOTIFICATIONS", R.string.gesture_action_notifications, R.string.gesture_group_system),
    GestureActionOption("QUICK_SETTINGS", R.string.gesture_action_quick_settings, R.string.gesture_group_system),
    GestureActionOption("LOCK_SCREEN", R.string.gesture_action_lock, R.string.gesture_group_system),
    GestureActionOption("TAKE_SCREENSHOT", R.string.gesture_action_screenshot, R.string.gesture_group_system),
    GestureActionOption(GestureActionCatalog.POWER_MENU, R.string.gesture_action_power_menu, R.string.gesture_group_system),
    GestureActionOption(GestureActionCatalog.HIDE_FOR_NOW, R.string.gesture_action_hide_for_now, R.string.gesture_group_island),
    GestureActionOption(GestureActionCatalog.QUICK_TIMER, R.string.gesture_action_quick_timer, R.string.gesture_group_apps),
    GestureActionOption(GestureActionCatalog.TASKER, R.string.gesture_action_tasker, R.string.gesture_group_apps),
    GestureActionOption(GestureActionCatalog.ASSISTANT, R.string.gesture_action_assistant, R.string.gesture_group_system),
    GestureActionOption("VOLUME_HUD", R.string.gesture_action_volume, R.string.gesture_group_system),
    GestureActionOption("FLASHLIGHT", R.string.gesture_action_torch, R.string.gesture_group_system),
    GestureActionOption(GestureActionCatalog.PLAY_PAUSE, R.string.gesture_action_play_pause, R.string.gesture_group_media),
    GestureActionOption(GestureActionCatalog.NEXT_TRACK, R.string.gesture_action_next_track, R.string.gesture_group_media),
    GestureActionOption(GestureActionCatalog.PREVIOUS_TRACK, R.string.gesture_action_previous_track, R.string.gesture_group_media),
    GestureActionOption(GestureActionCatalog.MUTE, R.string.gesture_action_mute, R.string.gesture_group_media),
    GestureActionOption(GestureActionCatalog.SLEEP_TIMER, R.string.gesture_action_sleep_timer, R.string.gesture_group_media),
    GestureActionOption("CAMERA", R.string.gesture_action_camera, R.string.gesture_group_apps),
    GestureActionOption(GestureActionCatalog.OPEN_APP, R.string.gesture_action_open_app, R.string.gesture_group_apps)
)

private val NOT_FOR_IDLE = setOf("EXPAND_COLLAPSE", "PREV_NOTIFICATION", "NEXT_NOTIFICATION")

private fun isIdleGesture(target: String) = target == "SINGLE_TAP" || target == "LONG_PRESS"

@Composable
internal fun actionLabel(actionKey: String): String {
    GestureActionCatalog.openAppPackage(actionKey)?.let { pkg ->
        val context = LocalContext.current
        val name = remember(pkg) {
            runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString() }
                .getOrDefault(pkg)
        }
        return stringResource(R.string.gesture_action_open_named_app, name)
    }
    return stringResource(AVAILABLE_GESTURE_ACTIONS.firstOrNull { it.key == actionKey }?.label ?: R.string.gesture_action_none)
}

private class LaunchableApp(val label: String, val packageName: String)

@Composable
fun GesturesConfigScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    val colors = AppTheme.colors

    val singleTapAction by preferences.gestureSingleTapAction.collectAsState(initial = "EXPAND_COLLAPSE")
    val longPressAction by preferences.gestureLongPressAction.collectAsState(initial = "QUICK_CONTROLS")
    val swipeLeftAction by preferences.gestureSwipeLeftAction.collectAsState(initial = "PREV_NOTIFICATION")
    val swipeRightAction by preferences.gestureSwipeRightAction.collectAsState(initial = "NEXT_NOTIFICATION")
    val partitioningEnabled by preferences.gesturePartitioningEnabled.collectAsState(initial = false)
    val hapticEnabled by preferences.gestureHapticEnabled.collectAsState(initial = true)
    val tapAction by preferences.islandTapAction.collectAsState(initial = IslandInteractionPolicy.TAP_OPEN_APP)

    var editingGesture by remember { mutableStateOf<String?>(null) }
    var pickingAppFor by remember { mutableStateOf<String?>(null) }

    fun saveAction(target: String, actionKey: String) {
        scope.launch {
            when (target) {
                "SINGLE_TAP" -> preferences.setGestureSingleTapAction(actionKey)
                "LONG_PRESS" -> preferences.setGestureLongPressAction(actionKey)
                "SWIPE_LEFT" -> preferences.setGestureSwipeLeftAction(actionKey)
                "SWIPE_RIGHT" -> preferences.setGestureSwipeRightAction(actionKey)
            }
        }
    }

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4m_gest_title),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(text = stringResource(R.string.w4m_gest_tap_notification_to))
        AppListCard {
            TapBehaviorPicker(
                tapAction,
                Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
            ) { scope.launch { preferences.setIslandTapAction(it) } }
        }

        AppSectionSpacer()
        AppSectionTitle(text = stringResource(R.string.settings_preview))
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = stringResource(R.string.gestures_preview_caption),
            targetHeight = 116.dp
        ) {
            var open by remember { mutableStateOf(false) }
            UserIslandStyle {
                BlurNotchPill(
                    state = if (open) IslandDemoState.MusicExpanded else IslandDemoState.MusicCompact,
                    musicTrack = previewMusicTrack(androidx.compose.ui.platform.LocalContext.current),
                    onExpandedChange = { open = it }
                )
            }
        }

        AppSectionSpacer()
        AppSectionTitle(text = stringResource(R.string.w4m_gest_actions))
        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))

        AppListCard {
            GESTURE_ROWS.forEachIndexed { index, row ->
                if (index > 0) AppRowDivider()
                AppNavRow(
                    title = stringResource(row.title),
                    subtitle = actionLabel(
                        when (row.key) {
                            "SINGLE_TAP" -> IslandInteractionPolicy.idleGestureAction(singleTapAction)
                            "LONG_PRESS" -> IslandInteractionPolicy.idleGestureAction(longPressAction)
                            "SWIPE_LEFT" -> swipeLeftAction
                            else -> swipeRightAction
                        }
                    ),
                    glyph = row.glyph,
                    onClick = { editingGesture = row.key }
                )
            }
        }

        editingGesture?.let { currentTarget ->
            val currentAction = when (currentTarget) {
                "SINGLE_TAP" -> IslandInteractionPolicy.idleGestureAction(singleTapAction)
                "LONG_PRESS" -> IslandInteractionPolicy.idleGestureAction(longPressAction)
                "SWIPE_LEFT" -> swipeLeftAction
                else -> swipeRightAction
            }
            GestureActionPickerSheet(
                title = stringResource(GESTURE_ROWS.first { it.key == currentTarget }.title),
                idle = isIdleGesture(currentTarget),
                currentAction = currentAction,
                onDismiss = { editingGesture = null },
                onPick = { key -> saveAction(currentTarget, key) },
                onPickApp = { pickingAppFor = currentTarget }
            )
        }

        pickingAppFor?.let { target ->
            AppPickerSheet(
                onDismiss = { pickingAppFor = null },
                onPick = { pkg ->
                    saveAction(target, GestureActionCatalog.openApp(pkg))
                    pickingAppFor = null
                }
            )
        }

        // D-138 / D-139: rules that change what a gesture does in a situation.
        GestureRulesSection(onNavigateToPremium = onNavigateToPremium)

        AppSectionSpacer()
        AppSectionTitle(text = stringResource(R.string.w4m_gest_touch))
        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))

        AppListCard {
            AppToggleRow(
                title = stringResource(R.string.w4m_gest_split_long_press),
                subtitle = stringResource(R.string.w4m_gest_split_long_press_sub),
                checked = partitioningEnabled,
                onCheckedChange = { scope.launch { preferences.setGesturePartitioningEnabled(it) } },
                glyph = PillGlyph.Controls
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4m_gest_haptics),
                subtitle = stringResource(R.string.w4m_gest_haptics_sub),
                checked = hapticEnabled,
                onCheckedChange = { scope.launch { preferences.setGestureHapticEnabled(it) } },
                glyph = PillGlyph.Waveform
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppFootnote(
            text = stringResource(R.string.w4m_gest_footnote),
            modifier = Modifier.padding(horizontal = AppTheme.spacing.sm)
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.xxxl))
    }
}

/** One action picker for the gesture rows and the rules editor; Open app hands off to [onPickApp]. */
@Composable
internal fun GestureActionPickerSheet(
    title: String,
    idle: Boolean,
    currentAction: String?,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    onPickApp: () -> Unit
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val colors = AppTheme.colors
    val choices = if (idle) AVAILABLE_GESTURE_ACTIONS.filter { it.key !in NOT_FOR_IDLE } else AVAILABLE_GESTURE_ACTIONS
    AppSheet(onDismiss = onDismiss, title = title, showClose = true) {
        // P1-7: search by action name or group ("media", "screenshot").
        var actionQuery by remember { mutableStateOf("") }
        AppSearchField(query = actionQuery, onQueryChange = { actionQuery = it }, placeholder = stringResource(R.string.gesture_search_actions))
        val q = actionQuery.trim()
        val filtered = if (q.isEmpty()) choices else choices.filter {
            res.getString(it.label).contains(q, ignoreCase = true) || res.getString(it.group).contains(q, ignoreCase = true)
        }
        if (filtered.isEmpty()) AppFootnote(stringResource(R.string.gesture_no_actions))
        filtered.groupBy { it.group }.forEach { (group, options) ->
            AppSectionTitle(text = stringResource(group), modifier = Modifier.padding(top = AppTheme.spacing.md))
            options.forEachIndexed { index, option ->
                val isSelected = currentAction == option.key ||
                    (option.key == GestureActionCatalog.OPEN_APP && currentAction != null && GestureActionCatalog.openAppPackage(currentAction) != null)
                if (index > 0) AppRowDivider()
                AppNavRow(
                    title = if (option.key == GestureActionCatalog.OPEN_APP && isSelected && currentAction != null) actionLabel(currentAction)
                        else stringResource(option.label),
                    glyph = if (isSelected) PillGlyph.Check else null,
                    accent = if (isSelected) colors.accent else colors.textTertiary,
                    onClick = {
                        if (option.key == GestureActionCatalog.OPEN_APP) onPickApp() else onPick(option.key)
                        onDismiss()
                    }
                )
            }
        }
    }
}

internal class GestureRow(val key: String, @androidx.annotation.StringRes val title: Int, val glyph: PillGlyph)

internal val GESTURE_ROWS = listOf(
    GestureRow("SINGLE_TAP", R.string.w4m_gest_row_tap_idle, PillGlyph.Shortcut),
    GestureRow("LONG_PRESS", R.string.w4m_gest_row_long_press_idle, PillGlyph.Controls),
    GestureRow("SWIPE_LEFT", R.string.w4m_gest_row_swipe_left, PillGlyph.ChevronLeft),
    GestureRow("SWIPE_RIGHT", R.string.w4m_gest_row_swipe_right, PillGlyph.ChevronRight)
)

@Composable
internal fun AppPickerSheet(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<LaunchableApp>?>(null) }
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { LaunchableApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                .filter { it.packageName != context.packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }
    }
    AppSheet(onDismiss = onDismiss, title = stringResource(R.string.gesture_pick_app), showClose = true) {
        AppSearchField(query = query, onQueryChange = { query = it }, placeholder = stringResource(R.string.gesture_search_apps))
        Spacer(Modifier.height(AppTheme.spacing.sm))
        val loaded = apps
        val shown = loaded?.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
        when {
            shown == null -> AppRowPlaceholders()
            shown.isEmpty() -> AppFootnote(stringResource(R.string.gesture_no_apps))
            else -> shown.forEachIndexed { index, app ->
                if (index > 0) AppRowDivider()
                AppNavRow(title = app.label, onClick = { onPick(app.packageName) })
            }
        }
    }
}

/** Open app vs Expand, with what each one does; shared by Gestures and Home. */
@Composable
internal fun TapBehaviorPicker(tapAction: String, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    val expand = tapAction == IslandInteractionPolicy.TAP_EXPAND
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppOptionCard(
                title = stringResource(R.string.w4m_gest_open_app),
                selected = !expand,
                onClick = { onPick(IslandInteractionPolicy.TAP_OPEN_APP) },
                modifier = Modifier.weight(1f),
                illustration = { TapResultArt(expand = false) }
            )
            AppOptionCard(
                title = stringResource(R.string.w4m_gest_expand),
                selected = expand,
                onClick = { onPick(IslandInteractionPolicy.TAP_EXPAND) },
                modifier = Modifier.weight(1f),
                illustration = { TapResultArt(expand = true) }
            )
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        AppText(
            text = stringResource(if (expand) R.string.w4m_gest_tap_expand_hint else R.string.w4m_gest_tap_open_hint),
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary
        )
    }
}
