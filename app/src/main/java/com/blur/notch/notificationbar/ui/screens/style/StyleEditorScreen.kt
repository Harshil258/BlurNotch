package com.blur.notch.notificationbar.ui.screens.style

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.analytics.StyleAnalytics
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.style.ApplyResult
import com.blur.notch.notificationbar.data.style.IslandBorder
import com.blur.notch.notificationbar.data.style.IslandFill
import com.blur.notch.notificationbar.data.style.IslandMaterial
import com.blur.notch.notificationbar.data.style.IslandTextWeight
import com.blur.notch.notificationbar.data.style.IslandFont
import com.blur.notch.notificationbar.data.style.IslandStyle
import com.blur.notch.notificationbar.data.style.IslandStyleRepository
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.data.style.MotionPreset
import com.blur.notch.notificationbar.data.style.ResolvedIslandStyle
import com.blur.notch.notificationbar.data.style.SaveResult
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.data.style.TrialResult
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.IslandColorPicker
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.dialogs.ContextualPaywallSheet
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.IslandColors
import com.blur.notch.notificationbar.ui.theme.Tone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
private data class EditorDraft(
    val global: IslandStyle = IslandStyle(),
    val overrides: Map<StyleFamily, IslandStyle> = emptyMap(),
) {
    fun layer(family: StyleFamily?): IslandStyle = if (family == null) global else overrides[family] ?: IslandStyle()

    fun merged(family: StyleFamily?): IslandStyle = if (family == null) global else global.merge(overrides[family])

    fun edit(family: StyleFamily?, transform: (IslandStyle) -> IslandStyle): EditorDraft {
        if (family == null) return copy(global = transform(global))
        val next = transform(layer(family))
        return copy(overrides = if (next.isEmpty) overrides - family else overrides + (family to next))
    }
}

private val draftJson = Json { ignoreUnknownKeys = true }

private val DraftSaver = Saver<EditorDraft?, String>(
    save = { draft -> draft?.let { draftJson.encodeToString(EditorDraft.serializer(), it) } },
    restore = { runCatching { draftJson.decodeFromString(EditorDraft.serializer(), it) }.getOrNull() },
)

private data class PaywallRequest(val feature: Feature?, val trigger: String, val canTry: Boolean)

private enum class EditorTab(val label: Int) { Appearance(R.string.style_tab_appearance), Layout(R.string.style_tab_layout), Motion(R.string.style_tab_motion), Behaviour(R.string.style_tab_behaviour) }

private const val REPLAY_HOLD_MS = 1_200L

@Composable
fun StyleEditorScreen(
    family: StyleFamily?,
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit,
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    val repository = remember { IslandStyleRepository.getInstance(context) }
    val entitlements = remember { Entitlements.getInstance(context) }
    val isPro by entitlements.isProActive.collectAsState()
    val canUse: (Feature) -> Boolean = remember(isPro) { { entitlements.canUse(it) } }
    val reducedMotion = LocalReducedMotion.current

    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf<EditorDraft?>(null) }
    var baseline by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf<EditorDraft?>(null) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var demoIndex by rememberSaveable { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var replaying by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }
    var paywall by remember { mutableStateOf<PaywallRequest?>(null) }
    var opened by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!opened) {
            opened = true
            StyleAnalytics.editorOpened(context, family)
        }
        if (draft == null) {
            val doc = repository.document.first()
            EditorDraft(doc.global, doc.overrides).also {
                baseline = it
                draft = it
            }
        }
    }

    val current = draft ?: EditorDraft()
    val dirty = draft != null && draft != baseline
    val sheet = remember(current) { IslandStyleSheet.resolve(current.global, current.overrides) }
    val demos = remember(family) {
        family?.demos ?: StyleFamily.entries.map { f -> f.demos.first().copy(label = f.labelRes) }
    }
    val demo = demos[demoIndex.coerceIn(0, demos.lastIndex)]
    val previewState = if (expanded && demo.canExpand) demo.expanded else demo.compact

    fun update(transform: (IslandStyle) -> IslandStyle) {
        draft = (draft ?: EditorDraft()).edit(family, transform)
    }

    fun commit(field: String, bucket: String) {
        StyleAnalytics.fieldCommitted(context, family, field, bucket)
    }

    fun replay() {
        if (replaying || !demo.canExpand) return
        replaying = true
        scope.launch {
            expanded = !expanded
            delay(REPLAY_HOLD_MS)
            expanded = !expanded
            replaying = false
        }
    }

    fun requestBack() {
        if (dirty) showDiscard = true else onBack()
    }

    fun applyDraft() {
        val target = draft ?: return
        scope.launch {
            when (val result = repository.apply(target.global, target.overrides)) {
                is ApplyResult.Locked -> paywall = PaywallRequest(result.features.minByOrNull { it.ordinal }, "editor_apply", true)
                ApplyResult.Applied -> {
                    baseline = target
                    com.blur.notch.notificationbar.data.premium.recordTaskCompleted(context)
                    context.styleToast(res.getString(R.string.style_toast_applied))
                }
            }
        }
    }

    fun resetDraft() {
        draft = if (family == null) current.copy(global = IslandStyle()) else current.copy(overrides = current.overrides - family)
        commit("reset", if (family == null) "global" else "family")
        context.styleToast(if (family == null) res.getString(R.string.style_toast_reset_global) else res.getString(R.string.style_toast_reset_family))
    }

    BackHandler(enabled = dirty && !com.blur.notch.notificationbar.ui.navigation.LocalIsKeptWarmBehindChild.current) { showDiscard = true }

    val title = family?.label ?: stringResource(R.string.style_global_title)
    val lockedFamily = family != null && !family.isFree && !canUse(Feature.STYLE_PER_FAMILY)

    AppScreen(
        scrollable = false,
        topBar = {
            AppTopBar(
                title = title,
                subtitle = if (family == null) stringResource(R.string.style_global_subtitle) else stringResource(R.string.style_family_subtitle),
                onBack = ::requestBack,
            )
        },
        bottomAction = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppTextButton(text = stringResource(R.string.style_reset), onClick = ::resetDraft, enabled = draft != null, color = AppTheme.colors.textSecondary)
                AppTextButton(text = stringResource(R.string.style_save_as_preset), onClick = { showSave = true }, enabled = draft != null)
                Spacer(Modifier.weight(1f))
                AppButton(
                    text = if (dirty) stringResource(R.string.style_apply) else stringResource(R.string.style_applied),
                    onClick = ::applyDraft,
                    enabled = draft != null && dirty,
                    fillMaxWidth = false,
                    glyph = PillGlyph.Check,
                )
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Short windows (landscape, folded) scroll everything; tall ones keep the preview pinned.
            val sticky = maxHeight >= 560.dp
            val controls: @Composable ColumnScope.() -> Unit = {
                if (draft != null) {
                    if (lockedFamily && family != null) LockedFamilyNote(family)
                    when (EditorTab.entries[tab]) {
                        EditorTab.Appearance -> AppearanceTab(family, current, canUse, ::update, ::commit)
                        EditorTab.Layout -> LayoutTab(family, current, ::update, ::commit)
                        EditorTab.Motion -> MotionTab(family, current, canUse, ::update, ::commit, ::replay)
                        EditorTab.Behaviour -> BehaviourTab(family, current, canUse, ::update, ::commit)
                    }
                    Spacer(Modifier.height(AppTheme.spacing.xxl))
                }
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .then(if (sticky) Modifier else Modifier.verticalScroll(rememberScrollState()))
            ) {
                PreviewPanel(
                    demos = demos,
                    demoIndex = demoIndex,
                    onDemo = { demoIndex = it },
                    expanded = expanded,
                    canExpand = demo.canExpand,
                    onExpanded = { expanded = it },
                    onReplay = ::replay,
                    replayEnabled = demo.canExpand && !replaying,
                    sheet = sheet,
                    state = previewState,
                    reducedMotion = reducedMotion,
                )
                Spacer(Modifier.height(AppTheme.spacing.md))
                AppSegmented(
                    options = EditorTab.entries.map { stringResource(it.label) },
                    selectedIndex = tab,
                    onOptionSelected = { tab = it },
                )
                Spacer(Modifier.height(AppTheme.spacing.sm))
                if (sticky) {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        content = controls,
                    )
                } else {
                    this.controls()
                }
            }
        }
    }

    if (showDiscard) DiscardChangesDialog(onDismiss = { showDiscard = false }, onDiscard = onBack)

    if (showSave) {
        PresetNameDialog(
            onDismiss = { showSave = false },
            onSave = { name ->
                val target = draft ?: return@PresetNameDialog
                scope.launch {
                    when (val result = repository.savePreset(name, target.global, target.overrides)) {
                        is SaveResult.Saved -> {
                            com.blur.notch.notificationbar.data.premium.recordTaskCompleted(context)
                            context.styleToast(res.getString(R.string.style_toast_saved_to_presets, result.preset.name))
                        }
                        is SaveResult.LimitReached -> paywall = PaywallRequest(Feature.USER_PRESETS_UNLIMITED, "preset_limit", false)
                    }
                }
            },
        )
    }

    paywall?.let { request ->
        ContextualPaywallSheet(
            trigger = request.trigger,
            feature = request.feature,
            previewSheet = sheet,
            previewState = previewState,
            onTry = if (!request.canTry) null else {
                {
                    val target = draft
                    if (target != null) scope.launch {
                        when (repository.startTrial(target.global, target.overrides, null, request.feature)) {
                            is TrialResult.Started -> context.styleToast(res.getString(R.string.style_toast_trying))
                            TrialResult.LimitReached -> context.styleToast(res.getString(R.string.style_toast_trial_limit))
                        }
                    }
                }
            },
            onUnlockPro = onNavigateToPremium,
            onDismiss = { paywall = null },
        )
    }
}

@Composable
private fun PreviewPanel(
    demos: List<StyleDemo>,
    demoIndex: Int,
    onDemo: (Int) -> Unit,
    expanded: Boolean,
    canExpand: Boolean,
    onExpanded: (Boolean) -> Unit,
    onReplay: () -> Unit,
    replayEnabled: Boolean,
    sheet: IslandStyleSheet,
    state: com.blur.notch.notificationbar.ui.components.IslandDemoState,
    reducedMotion: Boolean,
) {
    AppStage(
        targetHeight = AppTheme.size.hero,
        caption = if (reducedMotion) stringResource(R.string.style_preview_reduced) else stringResource(R.string.style_preview_live),
    ) {
        StyleIslandPreview(
            state = state,
            sheet = sheet,
            description = stringResource(R.string.style_preview_desc, stringResource(demos[demoIndex.coerceIn(0, demos.lastIndex)].label)),
            onExpandedChange = { if (canExpand) onExpanded(it) },
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.sm))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
    ) {
        Box(Modifier.weight(1f)) {
            if (canExpand) {
                AppSegmented(
                    options = listOf(stringResource(R.string.style_compact), stringResource(R.string.style_expanded)),
                    selectedIndex = if (expanded) 1 else 0,
                    onOptionSelected = { onExpanded(it == 1) },
                )
            }
        }
        if (canExpand) {
            AppIconButton(
                glyph = PillGlyph.Rotate,
                onClick = { if (replayEnabled) onReplay() },
                contentDescription = stringResource(R.string.style_replay_desc),
            )
        }
    }
    if (demos.size > 1) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
        ) {
            demos.forEachIndexed { index, item ->
                StyleChip(label = stringResource(item.label), selected = index == demoIndex, onClick = { onDemo(index) })
            }
        }
    }
}

@Composable
private fun LockedFamilyNote(family: StyleFamily) {
    AppCard(modifier = Modifier.padding(vertical = AppTheme.spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            ProBadge()
            AppText(
                text = stringResource(R.string.style_family_locked, family.label),
                style = AppTheme.typography.body,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.textPrimary,
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.xs))
        AppText(
            text = stringResource(R.string.style_family_locked_note),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun sourceOf(isNull: Boolean, family: StyleFamily?) =
    FieldSource(
        inherited = isNull,
        overridden = !isNull,
        inheritedLabel = stringResource(if (family == null) R.string.w4h_source_default else R.string.w4h_source_inherited),
    )

/** Slider value label from a unit format resource (e.g. "%1$.1f dp"); [value] maps the raw float to the format arg. */
@Composable
private fun unitFormat(@androidx.annotation.StringRes id: Int, value: (Float) -> Any = { it }): (Float) -> String {
    val res = LocalResources.current
    return { res.getString(id, value(it)) }
}

@Composable
private fun percentFormat(): (Float) -> String = unitFormat(R.string.w4h_unit_percent) { (it * 100).roundToInt() }

@Composable
private fun SectionLabel(text: String) {
    AppText(
        text = text,
        style = AppTheme.typography.caption,
        fontWeight = FontWeight.Medium,
        color = AppTheme.colors.textSecondary,
        modifier = Modifier.padding(top = AppTheme.spacing.lg, bottom = AppTheme.spacing.xs),
    )
}

@Composable
private fun StyleColorField(
    title: String,
    argb: Int,
    source: FieldSource,
    onSave: (Int) -> Unit,
    onReset: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IslandColorPicker(title = title, argb = argb, onSave = onSave, modifier = Modifier.weight(1f))
        if (source.inherited) {
            AppStatusPill(
                text = source.inheritedLabel,
                tone = Tone.Neutral,
                showDot = false,
                modifier = Modifier.padding(start = AppTheme.spacing.sm),
            )
        }
        if (source.overridden) {
            AppIconButton(
                glyph = PillGlyph.Reset,
                onClick = onReset,
                contentDescription = stringResource(R.string.style_reset_field, title),
                iconSize = AppTheme.size.iconSmall,
                filled = false,
            )
        }
    }
}

private fun IslandFill?.isDarkened(): Boolean = when (this) {
    is IslandFill.Solid -> IslandStyle.readableFill(argb) != argb
    is IslandFill.Gradient -> argbs.any { IslandStyle.readableFill(it) != it }
    null -> false
}

@Composable
private fun AppearanceTab(
    family: StyleFamily?,
    draft: EditorDraft,
    canUse: (Feature) -> Boolean,
    update: ((IslandStyle) -> IslandStyle) -> Unit,
    commit: (String, String) -> Unit,
) {
    val layer = draft.layer(family)
    val merged = IslandStyle.Defaults.merge(draft.merged(family))
    val effective = ResolvedIslandStyle.of(draft.merged(family))
    val fill = effective.fill
    val rawFill = draft.merged(family).fill
    val gradientLocked = !canUse(Feature.STYLE_GRADIENT)

    SectionLabel(stringResource(R.string.style_section_fill))
    StyleChoiceField(
        title = stringResource(R.string.style_field_fill_type),
        options = listOf(ChoiceOption(false, stringResource(R.string.style_fill_solid)), ChoiceOption(true, stringResource(R.string.style_fill_gradient), pro = gradientLocked)),
        selected = fill is IslandFill.Gradient,
        source = sourceOf(layer.fill == null, family),
        onSelect = { gradient ->
            update { s ->
                s.copy(
                    fill = when {
                        gradient && fill is IslandFill.Solid ->
                            IslandFill.Gradient(listOf(fill.argb, IslandColors.Indigo.toArgb()), angle = 135f)
                        !gradient && fill is IslandFill.Gradient -> IslandFill.Solid(fill.argbs.first())
                        else -> fill
                    }
                )
            }
            commit("fill_type", if (gradient) "gradient" else "solid")
        },
        onReset = { update { it.copy(fill = null) } },
    )
    when (fill) {
        is IslandFill.Solid -> StyleColorField(
            title = stringResource(R.string.style_field_island_colour),
            argb = fill.argb,
            source = sourceOf(layer.fill == null, family),
            onSave = {
                update { s -> s.copy(fill = IslandFill.Solid(it)) }
                commit("fill_color", "custom")
            },
            onReset = { update { it.copy(fill = null) } },
        )
        is IslandFill.Gradient -> {
            fill.argbs.forEachIndexed { index, argb ->
                IslandColorPicker(
                    title = stringResource(R.string.style_colour_n, index + 1),
                    argb = argb,
                    onSave = { picked ->
                        update { s -> s.copy(fill = fill.copy(argbs = fill.argbs.toMutableList().also { it[index] = picked })) }
                        commit("gradient_color", "custom")
                    },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                if (fill.argbs.size < 3) {
                    AppTextButton(text = stringResource(R.string.style_add_colour), onClick = {
                        update { s -> s.copy(fill = fill.copy(argbs = fill.argbs + IslandColors.Pink.toArgb())) }
                        commit("gradient_stops", "3")
                    })
                }
                if (fill.argbs.size > 2) {
                    AppTextButton(text = stringResource(R.string.style_remove_colour), onClick = {
                        update { s -> s.copy(fill = fill.copy(argbs = fill.argbs.dropLast(1))) }
                        commit("gradient_stops", "2")
                    })
                }
            }
            StyleSliderField(
                title = stringResource(R.string.style_field_angle),
                value = fill.angle,
                range = 0f..360f,
                source = sourceOf(layer.fill == null, family),
                onChange = { angle -> update { s -> s.copy(fill = fill.copy(angle = angle)) } },
                onCommit = { commit("gradient_angle", bucketOf(it, 0f..360f)) },
                onReset = { update { it.copy(fill = null) } },
                format = unitFormat(R.string.w4h_unit_degrees) { it.roundToInt() },
                pro = gradientLocked,
            )
        }
    }

    if (rawFill.isDarkened()) {
        AppText(
            text = stringResource(R.string.style_darkened),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary,
            modifier = Modifier.padding(top = AppTheme.spacing.xs),
        )
    }

    SectionLabel(stringResource(R.string.style_section_material))
    StyleChoiceField(
        title = stringResource(R.string.style_field_surface),
        options = IslandMaterial.entries.map { m -> ChoiceOption(m, m.label, pro = featureFor(m)?.let { !canUse(it) } == true) },
        selected = effective.material,
        source = sourceOf(layer.material == null, family),
        onSelect = { m ->
            update { it.copy(material = m) }
            commit("material", m.name.lowercase())
        },
        onReset = { update { it.copy(material = null) } },
    )
    StyleSliderField(
        title = stringResource(R.string.style_field_opacity),
        value = effective.opacity,
        range = 0.8f..1f,
        source = sourceOf(layer.opacity == null, family),
        onChange = { v -> update { it.copy(opacity = v) } },
        onCommit = { commit("opacity", bucketOf(it, 0.8f..1f)) },
        onReset = { update { it.copy(opacity = null) } },
        format = percentFormat(),
    )

    SectionLabel(stringResource(R.string.style_section_border))
    val baseBorder: IslandBorder = merged.border ?: IslandBorder(argb = IslandStyle.BLACK)
    val borderOn = merged.borderEnabled == true
    StyleToggleField(
        title = stringResource(R.string.style_field_show_border),
        checked = borderOn,
        source = sourceOf(layer.borderEnabled == null, family),
        onCheckedChange = { on ->
            update { it.copy(borderEnabled = on) }
            commit("border", if (on) "on" else "off")
        },
        onReset = { update { it.copy(borderEnabled = null) } },
    )
    if (borderOn) {
        val borderSource = sourceOf(layer.border == null, family)
        val resetBorder = { update { it.copy(border = null) } }
        StyleColorField(
            title = stringResource(R.string.style_field_border_colour),
            argb = baseBorder.argb,
            source = borderSource,
            onSave = { picked ->
                update { s -> s.copy(border = (s.border ?: baseBorder).copy(argb = picked)) }
                commit("border_color", "custom")
            },
            onReset = resetBorder,
        )
        StyleSliderField(
            title = stringResource(R.string.style_field_border_width),
            value = baseBorder.widthDp,
            range = 0.5f..3f,
            source = borderSource,
            onChange = { v -> update { s -> s.copy(border = (s.border ?: baseBorder).copy(widthDp = v)) } },
            onCommit = { commit("border_width", bucketOf(it, 0.5f..3f)) },
            onReset = resetBorder,
            format = unitFormat(R.string.w4h_unit_dp),
        )
        StyleToggleField(
            title = stringResource(R.string.style_field_glow),
            subtitle = stringResource(R.string.style_field_glow_sub),
            checked = baseBorder.animated,
            source = borderSource,
            pro = !canUse(Feature.STYLE_GLOW_BORDER),
            onCheckedChange = { on ->
                update { s -> s.copy(border = (s.border ?: baseBorder).copy(animated = on)) }
                commit("border_glow", if (on) "on" else "off")
            },
            onReset = resetBorder,
        )
        if (baseBorder.animated) {
            StyleSliderField(
                title = stringResource(R.string.style_field_glow_speed),
                value = baseBorder.speed,
                range = 0.5f..2f,
                source = borderSource,
                onChange = { v -> update { s -> s.copy(border = (s.border ?: baseBorder).copy(speed = v)) } },
                onCommit = { commit("border_speed", bucketOf(it, 0.5f..2f)) },
                onReset = resetBorder,
                format = unitFormat(R.string.w4h_unit_times),
                pro = !canUse(Feature.STYLE_GLOW_BORDER),
            )
        }
    }

    SectionLabel(stringResource(R.string.style_section_accent))
    StyleColorField(
        title = stringResource(R.string.style_field_accent_colour),
        argb = effective.accentArgb ?: IslandColors.Blue.toArgb(),
        source = sourceOf(layer.accentArgb == null, family),
        onSave = {
            update { s -> s.copy(accentArgb = it) }
            commit("accent", "custom")
        },
        onReset = { update { it.copy(accentArgb = null) } },
    )
    if (effective.accentArgb == null) {
        AppText(
            text = stringResource(R.string.style_no_accent),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textTertiary,
        )
    }
}

@Composable
private fun LayoutTab(
    family: StyleFamily?,
    draft: EditorDraft,
    update: ((IslandStyle) -> IslandStyle) -> Unit,
    commit: (String, String) -> Unit,
) {
    val layer = draft.layer(family)
    val effective = ResolvedIslandStyle.of(draft.merged(family))
    SectionLabel(stringResource(R.string.style_section_size))
    StyleSliderField(
        title = stringResource(R.string.style_field_width),
        value = effective.widthScale,
        range = 0.8f..1.2f,
        source = sourceOf(layer.widthScale == null, family),
        onChange = { v -> update { it.copy(widthScale = v) } },
        onCommit = { commit("width", bucketOf(it, 0.8f..1.2f)) },
        onReset = { update { it.copy(widthScale = null) } },
        format = percentFormat(),
    )
    StyleSliderField(
        title = stringResource(R.string.style_field_pill_height),
        value = effective.pillHeightScale,
        range = 0.9f..1.15f,
        source = sourceOf(layer.pillHeightScale == null, family),
        onChange = { v -> update { it.copy(pillHeightScale = v) } },
        onCommit = { commit("pill_height", bucketOf(it, 0.9f..1.15f)) },
        onReset = { update { it.copy(pillHeightScale = null) } },
        format = percentFormat(),
    )
    SectionLabel(stringResource(R.string.style_section_shape))
    StyleSliderField(
        title = stringResource(R.string.style_field_corner),
        value = effective.cornerScale,
        range = 0.6f..1f,
        source = sourceOf(layer.cornerScale == null, family),
        onChange = { v -> update { it.copy(cornerScale = v) } },
        onCommit = { commit("corner", bucketOf(it, 0.6f..1f)) },
        onReset = { update { it.copy(cornerScale = null) } },
        format = percentFormat(),
    )
    StyleToggleField(
        title = stringResource(R.string.style_field_flat_top),
        subtitle = stringResource(R.string.style_field_flat_top_sub),
        checked = effective.flatTop,
        source = sourceOf(layer.flatTop == null, family),
        onCheckedChange = { on ->
            update { it.copy(flatTop = on) }
            commit("flat_top", if (on) "on" else "off")
        },
        onReset = { update { it.copy(flatTop = null) } },
    )
}

@Composable
private fun MotionTab(
    family: StyleFamily?,
    draft: EditorDraft,
    canUse: (Feature) -> Boolean,
    update: ((IslandStyle) -> IslandStyle) -> Unit,
    commit: (String, String) -> Unit,
    replay: () -> Unit,
) {
    val layer = draft.layer(family)
    val effective = ResolvedIslandStyle.of(draft.merged(family))
    SectionLabel(stringResource(R.string.style_section_feel))
    FieldHeader(
        title = stringResource(R.string.style_field_motion_style),
        source = sourceOf(layer.motion == null, family),
        onReset = { update { it.copy(motion = null) } },
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
        MotionPreset.entries.forEach { preset ->
            MotionCard(
                preset = preset,
                selected = effective.motion == preset,
                pro = featureFor(preset)?.let { !canUse(it) } == true,
                onClick = {
                    update { it.copy(motion = preset) }
                    commit("motion", preset.name.lowercase())
                    replay()
                },
            )
        }
    }
    Spacer(Modifier.height(AppTheme.spacing.sm))
    StyleSliderField(
        title = stringResource(R.string.style_field_speed),
        value = effective.motionSpeed,
        range = 0.8f..1.2f,
        source = sourceOf(layer.motionSpeed == null, family),
        onChange = { v -> update { it.copy(motionSpeed = v) } },
        onCommit = {
            commit("motion_speed", bucketOf(it, 0.8f..1.2f))
            replay()
        },
        onReset = { update { it.copy(motionSpeed = null) } },
        format = percentFormat(),
    )
    AppText(
        text = stringResource(R.string.style_motion_note),
        style = AppTheme.typography.caption,
        color = AppTheme.colors.textTertiary,
    )
}

@Composable
private fun MotionCard(preset: MotionPreset, selected: Boolean, pro: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(AppTheme.radius.md)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.size.rowMin)
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.surfaceVariant)
            .then(if (selected) Modifier.border(AppTheme.stroke.focus, colors.accent, shape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                AppText(
                    text = preset.label,
                    style = AppTheme.typography.body,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) colors.accent else colors.textPrimary,
                )
                if (pro) ProBadge()
            }
            AppText(text = preset.blurb, style = AppTheme.typography.caption, color = colors.textSecondary)
        }
        if (selected) {
            Spacer(Modifier.width(AppTheme.spacing.sm))
            PillIcon(glyph = PillGlyph.Check, tint = colors.accent, size = AppTheme.size.icon)
        }
    }
}

@Composable
private fun BehaviourTab(
    family: StyleFamily?,
    draft: EditorDraft,
    canUse: (Feature) -> Boolean,
    update: ((IslandStyle) -> IslandStyle) -> Unit,
    commit: (String, String) -> Unit,
) {
    val layer = draft.layer(family)
    val effective = ResolvedIslandStyle.of(draft.merged(family))
    if (family == null || family == StyleFamily.NOTIFICATIONS) {
        SectionLabel(stringResource(R.string.style_section_previews))
        StyleSliderField(
            title = stringResource(R.string.style_field_preview_duration),
            value = effective.previewMillis / 1_000f,
            range = 2f..8f,
            source = sourceOf(layer.previewMillis == null, family),
            onChange = { v -> update { it.copy(previewMillis = (v * 1_000).roundToInt()) } },
            onCommit = { commit("preview_duration", bucketOf(it, 2f..8f)) },
            onReset = { update { it.copy(previewMillis = null) } },
            format = unitFormat(R.string.w4h_unit_seconds),
        )
    }
    if (family == StyleFamily.SYSTEM) {
        // P1-11: untouched = each alert's calibrated time (about 2 s), shown as that.
        val untouched = effective.previewMillis == ResolvedIslandStyle.Default.previewMillis
        SectionLabel(stringResource(R.string.style_section_alerts))
        StyleSliderField(
            title = stringResource(R.string.style_field_stays_for),
            value = if (untouched) com.blur.notch.notificationbar.data.style.AlertStaysFor.DEFAULT_ALERT_MS / 1_000f else effective.previewMillis / 1_000f,
            range = 2f..8f,
            source = sourceOf(layer.previewMillis == null, family),
            onChange = { v -> update { it.copy(previewMillis = (v * 1_000).roundToInt()) } },
            onCommit = { commit("alert_stays_for", bucketOf(it, 2f..8f)) },
            onReset = { update { it.copy(previewMillis = null) } },
            format = unitFormat(R.string.w4h_unit_seconds),
        )
    }
    SectionLabel(stringResource(R.string.style_section_feedback))
    StyleToggleField(
        title = stringResource(R.string.style_field_haptic),
        subtitle = stringResource(R.string.style_field_haptic_sub),
        checked = effective.haptic,
        source = sourceOf(layer.haptic == null, family),
        onCheckedChange = { on ->
            update { it.copy(haptic = on) }
            commit("haptic", if (on) "on" else "off")
        },
        onReset = { update { it.copy(haptic = null) } },
    )
    SectionLabel(stringResource(R.string.style_section_text))
    StyleSliderField(
        title = stringResource(R.string.style_field_text_size),
        value = effective.textScale,
        range = 0.9f..1.15f,
        source = sourceOf(layer.textScale == null, family),
        onChange = { v -> update { it.copy(textScale = v) } },
        onCommit = { commit("text_size", bucketOf(it, 0.9f..1.15f)) },
        onReset = { update { it.copy(textScale = null) } },
        format = percentFormat(),
    )
    StyleChoiceField(
        title = stringResource(R.string.style_field_weight),
        options = IslandTextWeight.entries.map { w ->
            ChoiceOption(w, w.label, pro = w != IslandTextWeight.MEDIUM && !canUse(Feature.STYLE_TEXT_WEIGHT))
        },
        selected = effective.textWeight,
        source = sourceOf(layer.textWeight == null, family),
        onSelect = { w ->
            update { it.copy(textWeight = w) }
            commit("text_weight", w.name.lowercase())
        },
        onReset = { update { it.copy(textWeight = null) } },
    )
    StyleChoiceField(
        title = stringResource(R.string.style_field_typeface),
        options = IslandFont.entries.map { f ->
            ChoiceOption(f, f.label, pro = f != IslandFont.INTER && !canUse(Feature.STYLE_FONT))
        },
        selected = effective.font,
        source = sourceOf(layer.font == null, family),
        onSelect = { f ->
            update { it.copy(font = f) }
            commit("font", f.name.lowercase())
        },
        onReset = { update { it.copy(font = null) } },
    )
}
