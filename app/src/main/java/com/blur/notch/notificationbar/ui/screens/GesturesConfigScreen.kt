package com.blur.notch.notificationbar.ui.screens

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
import kotlinx.coroutines.launch

private val AVAILABLE_GESTURE_ACTIONS = listOf(
    "EXPAND_COLLAPSE" to "Expand / Collapse",
    "QUICK_CONTROLS" to "Quick Controls",
    "LOCK_SCREEN" to "Lock Screen",
    "TAKE_SCREENSHOT" to "Screenshot",
    "NOTIFICATIONS" to "Notification Shade",
    "QUICK_SETTINGS" to "Quick Settings",
    "BACK" to "Back",
    "RECENTS" to "App Switcher",
    "VOLUME_HUD" to "Volume HUD",
    "FLASHLIGHT" to "Torch Toggle",
    "CAMERA" to "Open Camera",
    "PREV_NOTIFICATION" to "Previous Notification",
    "NEXT_NOTIFICATION" to "Next Notification"
)

private val NOT_FOR_IDLE = setOf("EXPAND_COLLAPSE", "PREV_NOTIFICATION", "NEXT_NOTIFICATION")

private fun isIdleGesture(target: String) = target == "SINGLE_TAP" || target == "LONG_PRESS"

private fun actionLabel(actionKey: String): String =
    AVAILABLE_GESTURE_ACTIONS.firstOrNull { it.first == actionKey }?.second ?: "None"

@Composable
fun GesturesConfigScreen(
    onBack: () -> Unit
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

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Gestures",
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(text = "Tap a notification to")
        AppListCard {
            AppSegmented(
                modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                options = listOf("Open app", "Expand"),
                selectedIndex = if (tapAction == IslandInteractionPolicy.TAP_EXPAND) 1 else 0,
                onOptionSelected = { index ->
                    scope.launch {
                        preferences.setIslandTapAction(
                            if (index == 1) IslandInteractionPolicy.TAP_EXPAND else IslandInteractionPolicy.TAP_OPEN_APP
                        )
                    }
                }
            )
        }

        AppSectionSpacer()
        AppSectionTitle(text = "Actions")
        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))

        AppListCard {
            GESTURE_ROWS.forEachIndexed { index, row ->
                if (index > 0) AppRowDivider()
                AppNavRow(
                    title = row.title,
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
            val choices = if (isIdleGesture(currentTarget)) {
                AVAILABLE_GESTURE_ACTIONS.filter { it.first !in NOT_FOR_IDLE }
            } else {
                AVAILABLE_GESTURE_ACTIONS
            }
            AppSheet(
                onDismiss = { editingGesture = null },
                title = GESTURE_ROWS.first { it.key == currentTarget }.title,
                showClose = true
            ) {
                choices.forEachIndexed { index, (actionKey, label) ->
                    val isSelected = currentAction == actionKey
                    if (index > 0) AppRowDivider()
                    AppNavRow(
                        title = label,
                        glyph = if (isSelected) PillGlyph.Check else null,
                        accent = if (isSelected) colors.accent else colors.textTertiary,
                        onClick = {
                            scope.launch {
                                when (currentTarget) {
                                    "SINGLE_TAP" -> preferences.setGestureSingleTapAction(actionKey)
                                    "LONG_PRESS" -> preferences.setGestureLongPressAction(actionKey)
                                    "SWIPE_LEFT" -> preferences.setGestureSwipeLeftAction(actionKey)
                                    "SWIPE_RIGHT" -> preferences.setGestureSwipeRightAction(actionKey)
                                }
                                editingGesture = null
                            }
                        }
                    )
                }
            }
        }

        AppSectionSpacer()
        AppSectionTitle(text = "Touch")
        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))

        AppListCard {
            AppToggleRow(
                title = "Split long press",
                subtitle = "Left half opens controls, right half sets volume",
                checked = partitioningEnabled,
                onCheckedChange = { scope.launch { preferences.setGesturePartitioningEnabled(it) } },
                glyph = PillGlyph.Controls
            )
            AppRowDivider()
            AppToggleRow(
                title = "Haptics",
                subtitle = "Light vibration on taps and gestures",
                checked = hapticEnabled,
                onCheckedChange = { scope.launch { preferences.setGestureHapticEnabled(it) } },
                glyph = PillGlyph.Waveform
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppFootnote(
            text = "Tap opens what the island shows. Long press or swipe down expands it; swipe up collapses it. With Expand picked, tap and long press swap. " +
                "With two or more live activities, swiping left or right switches between them; swiping past the last hides them until something new happens.",
            modifier = Modifier.padding(horizontal = AppTheme.spacing.sm)
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.xxxl))
    }
}

private class GestureRow(val key: String, val title: String, val glyph: PillGlyph)

private val GESTURE_ROWS = listOf(
    GestureRow("SINGLE_TAP", "Tap when idle", PillGlyph.Shortcut),
    GestureRow("LONG_PRESS", "Long press when idle", PillGlyph.Controls),
    GestureRow("SWIPE_LEFT", "Swipe left (no live activity)", PillGlyph.ChevronLeft),
    GestureRow("SWIPE_RIGHT", "Swipe right (no live activity)", PillGlyph.ChevronRight)
)
