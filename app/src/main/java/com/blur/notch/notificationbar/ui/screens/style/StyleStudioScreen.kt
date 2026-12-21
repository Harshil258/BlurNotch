package com.blur.notch.notificationbar.ui.screens.style

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.analytics.StyleAnalytics
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.StyleGate
import com.blur.notch.notificationbar.data.style.ApplyResult
import com.blur.notch.notificationbar.data.style.BuiltInPreset
import com.blur.notch.notificationbar.data.style.IslandStyleRepository
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.data.style.SaveResult
import com.blur.notch.notificationbar.data.style.StyleDocument
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.data.style.StylePreset
import com.blur.notch.notificationbar.data.style.StyleTrial
import com.blur.notch.notificationbar.data.style.TrialResult
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.dialogs.ContextualPaywallSheet
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonSize
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.Tone
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CYCLE_MS = 2_500L
private const val SHARE_METHOD = "share_text"

private data class StudioPaywall(
    val feature: Feature?,
    val trigger: String,
    val sheet: IslandStyleSheet?,
    val onTry: (() -> Unit)?,
)

@Composable
fun StyleStudioScreen(
    onBack: () -> Unit,
    onOpenEditor: (StyleFamily?) -> Unit,
    onNavigateToPremium: () -> Unit,
    source: String = "features",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { IslandStyleRepository.getInstance(context) }
    val entitlements = remember { Entitlements.getInstance(context) }
    val isPro by entitlements.isProActive.collectAsState()
    val document by repository.document.collectAsState(initial = null)
    val effectiveSheet by repository.effectiveSheet.collectAsState(initial = IslandStyleSheet.Default)
    val trial by repository.trial.collectAsState(initial = null)
    val builtIns = remember { repository.builtInPresets() }
    val reducedMotion = LocalReducedMotion.current
    val perFamilyAllowed = remember(isPro) { entitlements.canUse(Feature.STYLE_PER_FAMILY) }
    val proPresetsAllowed = remember(isPro) { entitlements.canUse(Feature.PRESET_PRO) }

    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!opened) {
            opened = true
            StyleAnalytics.studioOpened(context, source)
        }
    }

    var paywall by remember { mutableStateOf<StudioPaywall?>(null) }
    var showSave by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StylePreset?>(null) }

    fun startTrial(preset: StylePreset, feature: Feature) {
        scope.launch {
            when (repository.startTrial(preset.global, preset.overrides, preset.id.takeIf { it.startsWith("bi_") }, feature)) {
                is TrialResult.Started -> context.styleToast("Trying ${preset.name} on your island for 60 seconds")
                TrialResult.LimitReached -> context.styleToast("You've used today's tries. Come back tomorrow or unlock Pro.")
            }
        }
    }

    fun gate(preset: StylePreset, feature: Feature?, trigger: String) {
        val locked = feature ?: Feature.PRESET_PRO
        paywall = StudioPaywall(
            feature = feature,
            trigger = trigger,
            sheet = IslandStyleSheet.resolve(preset.global, preset.overrides),
            onTry = { startTrial(preset, locked) },
        )
    }

    fun applyBuiltIn(item: BuiltInPreset) {
        if (item.pro && !proPresetsAllowed) {
            gate(item.preset, Feature.PRESET_PRO, "preset_gallery")
            return
        }
        scope.launch {
            when (val result = repository.applyPreset(item.preset.id)) {
                is ApplyResult.Locked -> gate(item.preset, result.features.minByOrNull { it.ordinal }, "preset_gallery")
                ApplyResult.Applied -> context.styleToast("${item.preset.name} applied")
            }
        }
    }

    fun applyUser(preset: StylePreset) {
        scope.launch {
            when (val result = repository.applyPreset(preset.id)) {
                is ApplyResult.Locked -> gate(preset, result.features.minByOrNull { it.ordinal }, "user_preset")
                ApplyResult.Applied -> {
                    com.blur.notch.notificationbar.data.premium.recordTaskCompleted(context)
                    context.styleToast("${preset.name} applied")
                }
            }
        }
    }

    fun applyImported(preset: StylePreset) {
        scope.launch {
            when (val result = repository.apply(preset.global, preset.overrides)) {
                is ApplyResult.Locked -> gate(preset, result.features.minByOrNull { it.ordinal }, "import")
                ApplyResult.Applied -> {
                    com.blur.notch.notificationbar.data.premium.recordTaskCompleted(context)
                    context.styleToast("${preset.name} applied")
                }
            }
        }
    }

    fun save(name: String, preset: StylePreset?) {
        val doc = document ?: return
        scope.launch {
            val result = repository.savePreset(name, preset?.global ?: doc.global, preset?.overrides ?: doc.overrides)
            when (result) {
                is SaveResult.Saved -> {
                    com.blur.notch.notificationbar.data.premium.recordTaskCompleted(context)
                    context.styleToast("Saved \"${result.preset.name}\"")
                }
                is SaveResult.LimitReached -> paywall = StudioPaywall(Feature.USER_PRESETS_UNLIMITED, "preset_limit", null, null)
            }
        }
    }

    AppScreen(
        topBar = { AppTopBar(title = "Island Style Studio", subtitle = "Make the island yours", onBack = onBack) },
    ) {
        trial?.let { active ->
            TrialBanner(
                trial = active,
                onKeep = {
                    paywall = StudioPaywall(null, "trial_keep", active.document.sheet(), null)
                },
                onStop = { scope.launch { repository.endTrial("cancelled") } },
                modifier = Modifier.appReveal(0),
            )
            Spacer(Modifier.height(AppTheme.spacing.lg))
        }

        CyclingStage(sheet = effectiveSheet, reducedMotion = reducedMotion, modifier = Modifier.appReveal(0))

        AppSectionSpacer()
        AppSectionTitle("Presets")
        PresetGallery(
            presets = builtIns,
            activeId = document?.activePresetId,
            proUnlocked = proPresetsAllowed,
            onSelect = ::applyBuiltIn,
            modifier = Modifier.appReveal(1),
        )

        AppSectionSpacer()
        MyPresetsSection(
            document = document,
            isPro = isPro,
            onSave = { showSave = true },
            onApply = ::applyUser,
            onShare = { context.shareStylePreset(it, SHARE_METHOD) },
            onDelete = { deleting = it },
            modifier = Modifier.appReveal(2),
        )

        AppSectionSpacer()
        AppSectionTitle("Customize")
        CustomizeList(
            document = document,
            perFamilyAllowed = perFamilyAllowed,
            onOpenEditor = onOpenEditor,
            modifier = Modifier.appReveal(3),
        )
        AppFootnote("Families without their own style follow the global style.")

        AppSectionSpacer()
        AppSectionTitle("Share")
        AppListCard(modifier = Modifier.appReveal(4)) {
            AppNavRow(
                title = "Import a style",
                subtitle = "Paste a style someone shared with you",
                glyph = PillGlyph.Link,
                onClick = { showImport = true },
            )
            AppRowDivider()
            AppNavRow(
                title = "Share current style",
                subtitle = "Send your look as text",
                glyph = PillGlyph.Shortcut,
                onClick = {
                    val doc = document ?: return@AppNavRow
                    context.shareStylePreset(StylePreset(id = "shared", name = "My island", global = doc.global, overrides = doc.overrides), SHARE_METHOD)
                },
            )
        }
    }

    if (showSave) PresetNameDialog(onDismiss = { showSave = false }, onSave = { save(it, null) })

    if (showImport) {
        ImportStyleDialog(
            onDismiss = { showImport = false },
            onApply = ::applyImported,
            onSave = { save(it.name, it) },
        )
    }

    deleting?.let { preset ->
        DeletePresetDialog(
            name = preset.name,
            onDismiss = { deleting = null },
            onConfirm = { scope.launch { repository.deletePreset(preset.id) } },
        )
    }

    paywall?.let { request ->
        ContextualPaywallSheet(
            trigger = request.trigger,
            feature = request.feature,
            previewSheet = request.sheet,
            previewState = null,
            onTry = request.onTry,
            onUnlockPro = onNavigateToPremium,
            onDismiss = { paywall = null },
        )
    }
}

@Composable
private fun TrialBanner(trial: StyleTrial, onKeep: () -> Unit, onStop: () -> Unit, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(trial.expiresAtWallMillis) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= trial.expiresAtWallMillis) break
            delay(1_000L - now % 1_000L)
        }
    }
    val secondsLeft = ((trial.expiresAtWallMillis - now + 999) / 1_000).coerceAtLeast(0)
    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
            AppGlyphBadge(glyph = PillGlyph.Timer, tone = Tone.Pro)
            Column(Modifier.weight(1f)) {
                AppText(
                    text = "Trying a Pro look",
                    style = AppTheme.typography.body,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.textPrimary,
                )
                AppText(
                    text = "Your own style returns in 0:${secondsLeft.toString().padStart(2, '0')}",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.semantics { contentDescription = "Your own style returns in $secondsLeft seconds" },
                )
            }
        }
        Spacer(Modifier.height(AppTheme.spacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = "Keep it",
                onClick = onKeep,
                style = AppButtonStyle.Pro,
                fillMaxWidth = false,
                size = AppButtonSize.Medium,
                modifier = Modifier.weight(1f),
            )
            AppButton(
                text = "Stop",
                onClick = onStop,
                style = AppButtonStyle.Secondary,
                fillMaxWidth = false,
                size = AppButtonSize.Medium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CyclingStage(sheet: IslandStyleSheet, reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val families = StyleFamily.entries
    var index by rememberSaveable { mutableIntStateOf(StyleFamily.MUSIC.ordinal) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        while (true) {
            delay(CYCLE_MS)
            index = (index + 1) % families.size
        }
    }
    val family = families[index % families.size]
    AppStage(
        modifier = modifier,
        caption = "${family.label} · your current style" + if (reducedMotion) " · tap to see the next" else "",
        targetHeight = AppTheme.size.hero,
    ) {
        // A fresh pill per family: the stage never shows one family's caption over another's half-morphed shell.
        androidx.compose.animation.Crossfade(targetState = family, label = "studio_stage") { shown ->
            StyleIslandPreview(
                state = shown.demos.first().compact,
                sheet = sheet,
                description = "${shown.label} island in your current style",
                onTap = { index = (index + 1) % families.size },
            )
        }
    }
}

@Composable
private fun PresetGallery(
    presets: List<BuiltInPreset>,
    activeId: String?,
    proUnlocked: Boolean,
    onSelect: (BuiltInPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = AppTheme.spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md),
    ) {
        items(presets, key = { it.preset.id }) { item ->
            PresetCard(
                item = item,
                active = item.preset.id == activeId,
                locked = item.pro && !proUnlocked,
                onClick = { onSelect(item) },
            )
        }
    }
}

@Composable
private fun PresetCard(item: BuiltInPreset, active: Boolean, locked: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(AppTheme.radius.card)
    val sheet = remember(item.preset.id) { IslandStyleSheet.resolve(item.preset.global, item.preset.overrides) }
    val label = buildString {
        append(item.preset.name)
        if (item.pro) append(", Pro preset")
        if (active) append(", active")
        if (locked) append(", locked, tap to preview")
    }
    Column(
        modifier = Modifier
            .width(PRESET_CARD_WIDTH)
            .clip(shape)
            .background(colors.surface)
            .border(if (active) AppTheme.stroke.focus else AppTheme.stroke.hairline, if (active) colors.accent else colors.border, shape)
            .clickable(role = Role.Button, onClickLabel = if (locked) "Preview" else "Apply", onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .padding(AppTheme.spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PRESET_STAGE_HEIGHT)
                .clip(RoundedCornerShape(AppTheme.radius.md))
                .background(colors.stageBottom),
            contentAlignment = Alignment.Center,
        ) {
            FitInside(padding = AppTheme.spacing.sm, modifier = Modifier.fillMaxSize()) {
                StyleIslandPreview(state = IslandDemoState.MusicCompact, sheet = sheet)
            }
        }
        Spacer(Modifier.height(AppTheme.spacing.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = item.preset.name,
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            when {
                active -> PillIcon(glyph = PillGlyph.Check, tint = colors.accent, size = AppTheme.size.iconSmall)
                item.pro -> ProBadge()
            }
        }
        if (item.seasonal) {
            AppText(text = "Seasonal", style = AppTheme.typography.caption, color = colors.textTertiary)
        }
    }
}

private val PRESET_CARD_WIDTH = 148.dp
private val PRESET_STAGE_HEIGHT = 64.dp

@Composable
private fun MyPresetsSection(
    document: StyleDocument?,
    isPro: Boolean,
    onSave: () -> Unit,
    onApply: (StylePreset) -> Unit,
    onShare: (StylePreset) -> Unit,
    onDelete: (StylePreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = document?.userPresets.orEmpty()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AppSectionTitle("My presets", modifier = Modifier.weight(1f))
        AppTextButton(text = "Save current", onClick = onSave, enabled = document != null)
    }
    AppListCard(modifier = modifier) {
        if (presets.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppTheme.size.rowMin)
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppGlyphBadge(glyph = PillGlyph.Palette, tone = Tone.Accent)
                Spacer(Modifier.width(AppTheme.spacing.md))
                AppText(
                    text = "No saved presets yet. Save your current look to switch back to it anytime.",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                )
            }
        } else {
            presets.forEachIndexed { index, preset ->
                UserPresetRow(
                    preset = preset,
                    active = preset.id == document?.activePresetId,
                    onApply = { onApply(preset) },
                    onShare = { onShare(preset) },
                    onDelete = { onDelete(preset) },
                )
                if (index < presets.lastIndex) AppRowDivider()
            }
        }
    }
    if (!isPro) {
        AppFootnote("${presets.size.coerceAtMost(StyleGate.FREE_USER_PRESETS)} of ${StyleGate.FREE_USER_PRESETS} free presets saved. Pro keeps up to ${StyleGate.PRO_USER_PRESETS}.")
    }
}

@Composable
private fun UserPresetRow(preset: StylePreset, active: Boolean, onApply: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) {
    val resolved = remember(preset) { IslandStyleSheet.resolve(preset.global, preset.overrides)[StyleFamily.IDLE] }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.size.rowMin)
            .clickable(role = Role.Button, onClickLabel = "Apply", onClick = onApply)
            .padding(start = AppTheme.layout.cardPadding, end = AppTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StyleSwatch(resolved)
        Spacer(Modifier.width(AppTheme.spacing.md))
        Column(Modifier.weight(1f)) {
            AppText(
                text = preset.name,
                style = AppTheme.typography.body,
                color = AppTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (active) AppText(text = "Active", style = AppTheme.typography.caption, color = AppTheme.colors.accent)
        }
        AppIconButton(glyph = PillGlyph.Shortcut, onClick = onShare, contentDescription = "Share ${preset.name}", filled = false)
        AppIconButton(
            glyph = PillGlyph.Trash,
            onClick = onDelete,
            contentDescription = "Delete ${preset.name}",
            tint = AppTheme.colors.error,
            filled = false,
        )
    }
}

@Composable
private fun CustomizeList(
    document: StyleDocument?,
    perFamilyAllowed: Boolean,
    onOpenEditor: (StyleFamily?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = remember(document) { document?.sheet() ?: IslandStyleSheet.Default }
    AppListCard(modifier = modifier) {
        FamilyRow(
            title = "Global style",
            subtitle = "The base look for every island",
            glyph = PillGlyph.Palette,
            swatch = { StyleSwatch(sheet[StyleFamily.IDLE]) },
            locked = false,
            onClick = { onOpenEditor(null) },
        )
        StyleFamily.entries.forEach { family ->
            AppRowDivider()
            val custom = document?.overrides?.get(family)?.isEmpty == false
            FamilyRow(
                title = family.label,
                subtitle = if (custom) "Custom" else "Inherits global",
                glyph = family.glyph,
                swatch = { StyleSwatch(sheet[family]) },
                locked = !family.isFree && !perFamilyAllowed,
                onClick = { onOpenEditor(family) },
            )
        }
    }
}

@Composable
private fun FamilyRow(
    title: String,
    subtitle: String,
    glyph: PillGlyph,
    swatch: @Composable () -> Unit,
    locked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.size.rowMin)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title, $subtitle" + if (locked) ", Pro" else ""
            }
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppGlyphBadge(glyph = glyph)
        Spacer(Modifier.width(AppTheme.spacing.md))
        Column(Modifier.weight(1f)) {
            AppText(text = title, style = AppTheme.typography.body, color = AppTheme.colors.textPrimary)
            AppText(text = subtitle, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
        if (locked) {
            AppStatusPill(text = "PRO", tone = Tone.Pro, showDot = false, modifier = Modifier.padding(end = AppTheme.spacing.sm))
        }
        swatch()
        Spacer(Modifier.width(AppTheme.spacing.sm))
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        PillIcon(
            glyph = PillGlyph.ChevronRight,
            tint = AppTheme.colors.textTertiary,
            size = AppTheme.size.chevron,
            modifier = Modifier.graphicsLayer { scaleX = if (rtl) -1f else 1f },
        )
    }
}
