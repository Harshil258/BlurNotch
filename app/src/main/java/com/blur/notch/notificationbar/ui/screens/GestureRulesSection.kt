package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.GestureActionCatalog
import com.blur.notch.notificationbar.data.model.GestureRule
import com.blur.notch.notificationbar.data.model.GestureRuleEngine
import com.blur.notch.notificationbar.data.model.RuleCondition
import com.blur.notch.notificationbar.data.model.RuleConditionKind
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.launch

// Toggle conditions the editor offers; TIME_BETWEEN has its own row with start / end pickers below them.
private val EDITABLE_CONDITIONS = listOf(
    RuleConditionKind.MUSIC_PLAYING to R.string.rule_cond_music,
    RuleConditionKind.CHARGING to R.string.rule_cond_charging,
    RuleConditionKind.LOCKED to R.string.rule_cond_locked,
    RuleConditionKind.HEADPHONES to R.string.rule_cond_headphones,
    RuleConditionKind.DND to R.string.rule_cond_dnd,
    RuleConditionKind.LANDSCAPE to R.string.rule_cond_landscape,
)

@Composable
private fun conditionLabel(c: RuleCondition): String {
    val base = EDITABLE_CONDITIONS.firstOrNull { it.first == c.kind }?.second?.let { stringResource(it) }
        ?: stringResource(R.string.rule_cond_window, GestureRuleEngine.windowText(c.fromMinute, c.toMinute))
    return if (c.negate) stringResource(R.string.rule_cond_not, base) else base
}

/**
 * D-138 / D-139 rules editor: list + "New rule" (when ALL picked conditions hold, a gesture runs another action).
 * Empty state = one example + one primary button. First rule free; adding a second needs Pro (extra rules stay
 * saved but paused without Pro). Each picked condition can be negated; on/off per rule; time window = start/end
 * pickers (wraps past midnight). ponytail: no weekday filter, the engine has none; add both together if asked.
 */
@Composable
internal fun GestureRulesSection(onNavigateToPremium: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    val entitlements = remember { Entitlements.getInstance(context) }
    val rules by preferences.gestureRules.collectAsState(initial = emptyList())
    val pro by remember { entitlements.canUseFlow(Feature.GESTURE_RULES) }
        .collectAsState(initial = entitlements.canUse(Feature.GESTURE_RULES))

    // editingIndex: null = closed, -1 = new rule.
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var draft by remember { mutableStateOf(GestureRule("SWIPE_LEFT", emptyList(), "")) }
    var pickingAction by remember { mutableStateOf(false) }
    var pickingApp by remember { mutableStateOf(false) }
    var showLock by remember { mutableStateOf(false) }

    fun save(next: List<GestureRule>) = scope.launch { preferences.setGestureRules(next) }
    val startNew = {
        if (GestureRuleEngine.canAdd(rules.size, pro)) {
            draft = GestureRule("SWIPE_LEFT", listOf(RuleCondition(RuleConditionKind.MUSIC_PLAYING)), GestureActionCatalog.NEXT_TRACK)
            editingIndex = -1
        } else {
            showLock = true
        }
    }

    AppSectionSpacer()
    AppSectionTitle(text = stringResource(R.string.rules_title))
    Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
    if (rules.isEmpty()) {
        AppCard {
            AppText(text = stringResource(R.string.rules_empty_title), style = AppTheme.typography.body)
            Spacer(Modifier.height(AppTheme.spacing.xs))
            AppText(
                text = stringResource(R.string.rules_empty_example),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary
            )
            Spacer(Modifier.height(AppTheme.spacing.md))
            AppButton(text = stringResource(R.string.rules_new), onClick = startNew, glyph = PillGlyph.Sparkles)
        }
    } else {
        AppListCard {
            rules.forEachIndexed { index, rule ->
                if (index > 0) AppRowDivider()
                val paused = !pro && index >= GestureRuleEngine.FREE_RULES
                AppNavRow(
                    title = stringResource(
                        R.string.rules_row_title,
                        GESTURE_ROWS.firstOrNull { it.key == rule.gesture }?.let { stringResource(it.title) } ?: rule.gesture,
                        actionLabel(rule.action)
                    ),
                    subtitle = if (paused) stringResource(R.string.rules_paused_pro)
                        else if (!rule.enabled) stringResource(R.string.rules_off)
                        else stringResource(R.string.rules_row_if, rule.conditions.map { conditionLabel(it) }.joinToString(", ")),
                    glyph = GESTURE_ROWS.firstOrNull { it.key == rule.gesture }?.glyph,
                    pro = paused,
                    onClick = { draft = rule; editingIndex = index }
                )
            }
            AppRowDivider()
            AppNavRow(title = stringResource(R.string.rules_new), glyph = PillGlyph.Sparkles, pro = !GestureRuleEngine.canAdd(rules.size, pro), onClick = startNew)
        }
    }
    AppFootnoteRules()

    val index = editingIndex
    if (index != null && !pickingAction && !pickingApp) {
        AppSheet(
            onDismiss = { editingIndex = null },
            title = stringResource(if (index < 0) R.string.rules_new else R.string.rules_edit),
            showClose = true
        ) {
            AppSectionTitle(text = stringResource(R.string.rules_when))
            AppSegmented(
                options = GESTURE_ROWS.map { stringResource(gestureShortLabel(it.key)) },
                selectedIndex = GESTURE_ROWS.indexOfFirst { it.key == draft.gesture }.coerceAtLeast(0),
                onOptionSelected = { i -> draft = draft.copy(gesture = GESTURE_ROWS[i].key) },
                modifier = Modifier.padding(vertical = AppTheme.spacing.sm)
            )
            AppSectionTitle(text = stringResource(R.string.rules_and_if), modifier = Modifier.padding(top = AppTheme.spacing.md))
            AppListCard {
                EDITABLE_CONDITIONS.forEachIndexed { i, (kind, label) ->
                    if (i > 0) AppRowDivider()
                    AppToggleRow(
                        title = stringResource(label),
                        checked = draft.conditions.any { it.kind == kind },
                        onCheckedChange = { on ->
                            draft = draft.copy(
                                conditions = if (on) draft.conditions + RuleCondition(kind) else draft.conditions.filterNot { it.kind == kind }
                            )
                        }
                    )
                    val picked = draft.conditions.firstOrNull { it.kind == kind }
                    if (picked != null) {
                        AppRowDivider()
                        AppToggleRow(
                            title = stringResource(R.string.rule_cond_not, stringResource(label)),
                            checked = picked.negate,
                            onCheckedChange = { neg ->
                                draft = draft.copy(conditions = draft.conditions.map { if (it.kind == kind) it.copy(negate = neg) else it })
                            }
                        )
                    }
                }
                AppRowDivider()
                val window = draft.conditions.firstOrNull { it.kind == RuleConditionKind.TIME_BETWEEN }
                AppToggleRow(
                    title = stringResource(R.string.rule_cond_time_title),
                    subtitle = window?.let { GestureRuleEngine.windowText(it.fromMinute, it.toMinute) },
                    checked = window != null,
                    onCheckedChange = { on ->
                        draft = draft.copy(
                            conditions = if (on) draft.conditions + GestureRuleEngine.DEFAULT_WINDOW
                            else draft.conditions.filterNot { it.kind == RuleConditionKind.TIME_BETWEEN }
                        )
                    }
                )
                if (window != null) {
                    fun updateWindow(change: (RuleCondition) -> RuleCondition) {
                        draft = draft.copy(conditions = draft.conditions.map { if (it.kind == RuleConditionKind.TIME_BETWEEN) change(it) else it })
                    }
                    AppRowDivider()
                    AppNavRow(
                        title = stringResource(R.string.rule_time_from),
                        value = GestureRuleEngine.clock(window.fromMinute),
                        glyph = PillGlyph.Moon,
                        onClick = { pickTime(context, window.fromMinute) { m -> updateWindow { it.copy(fromMinute = m) } } }
                    )
                    AppRowDivider()
                    AppNavRow(
                        title = stringResource(R.string.rule_time_to),
                        value = GestureRuleEngine.clock(window.toMinute),
                        glyph = PillGlyph.Timer,
                        onClick = { pickTime(context, window.toMinute) { m -> updateWindow { it.copy(toMinute = m) } } }
                    )
                    AppRowDivider()
                    AppToggleRow(
                        title = stringResource(R.string.rule_cond_not, stringResource(R.string.rule_cond_time_title)),
                        checked = window.negate,
                        onCheckedChange = { neg -> updateWindow { it.copy(negate = neg) } }
                    )
                }
            }
            // Plain-language read-back of the whole rule: "When Swipe left · if Music playing, Between 22:00–07:00 → Next track".
            AppText(
                text = stringResource(
                    R.string.rules_summary,
                    stringResource(gestureShortLabel(draft.gesture)),
                    draft.conditions.map { conditionLabel(it) }.joinToString(", ").ifEmpty { "\u2014" },
                    if (draft.action.isEmpty()) "\u2026" else actionLabel(draft.action)
                ),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                modifier = Modifier.padding(top = AppTheme.spacing.sm, start = AppTheme.spacing.sm, end = AppTheme.spacing.sm)
            )
            AppSectionTitle(text = stringResource(R.string.rules_then), modifier = Modifier.padding(top = AppTheme.spacing.md))
            AppListCard {
                AppNavRow(
                    title = if (draft.action.isEmpty()) stringResource(R.string.rules_pick_action) else actionLabel(draft.action),
                    glyph = PillGlyph.Shortcut,
                    onClick = { pickingAction = true }
                )
            }
            Spacer(Modifier.height(AppTheme.spacing.md))
            AppListCard {
                AppToggleRow(
                    title = stringResource(R.string.rules_enabled),
                    checked = draft.enabled,
                    onCheckedChange = { draft = draft.copy(enabled = it) }
                )
            }
            Spacer(Modifier.height(AppTheme.spacing.lg))
            AppButton(
                text = stringResource(R.string.rules_save),
                enabled = draft.action.isNotEmpty() && draft.conditions.isNotEmpty(),
                onClick = {
                    save(if (index < 0) rules + draft else rules.mapIndexed { i, r -> if (i == index) draft else r })
                    editingIndex = null
                }
            )
            if (index >= 0) {
                Spacer(Modifier.height(AppTheme.spacing.sm))
                AppButton(
                    text = stringResource(R.string.rules_delete),
                    style = AppButtonStyle.DestructiveTonal,
                    onClick = {
                        save(rules.filterIndexed { i, _ -> i != index })
                        editingIndex = null
                    }
                )
            }
        }
    }

    if (pickingAction) {
        GestureActionPickerSheet(
            title = stringResource(R.string.rules_then),
            idle = draft.gesture == "SINGLE_TAP" || draft.gesture == "LONG_PRESS",
            currentAction = draft.action.ifEmpty { null },
            onDismiss = { pickingAction = false },
            onPick = { key -> draft = draft.copy(action = key) },
            onPickApp = { pickingApp = true }
        )
    }
    if (pickingApp) {
        AppPickerSheet(
            onDismiss = { pickingApp = false },
            onPick = { pkg ->
                draft = draft.copy(action = GestureActionCatalog.openApp(pkg))
                pickingApp = false
            }
        )
    }
    if (showLock) {
        LockedFeaturePaywall(
            feature = Feature.GESTURE_RULES,
            surface = "gesture_rules",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}

@Composable
private fun AppFootnoteRules() =
    com.blur.notch.notificationbar.ui.kit.AppFootnote(
        text = stringResource(R.string.rules_footnote),
        modifier = Modifier.padding(horizontal = AppTheme.spacing.sm, vertical = AppTheme.spacing.xs)
    )

private fun gestureShortLabel(key: String): Int = when (key) {
    "SINGLE_TAP" -> R.string.rules_gesture_tap
    "LONG_PRESS" -> R.string.rules_gesture_hold
    "SWIPE_LEFT" -> R.string.rules_gesture_left
    else -> R.string.rules_gesture_right
}

/** Platform time picker (follows the phone's 12/24 h setting); returns minutes after midnight. */
private fun pickTime(context: android.content.Context, minute: Int, onPicked: (Int) -> Unit) {
    android.app.TimePickerDialog(
        context,
        { _, h, m -> onPicked(h * 60 + m) },
        minute / 60, minute % 60,
        android.text.format.DateFormat.is24HourFormat(context)
    ).show()
}
