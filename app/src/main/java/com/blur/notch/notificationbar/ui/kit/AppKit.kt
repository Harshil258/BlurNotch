package com.blur.notch.notificationbar.ui.kit

import com.blur.notch.notificationbar.ui.motion.AppMotion
import androidx.compose.animation.animateContentSize

import com.blur.notch.notificationbar.data.analytics.TrackScreenView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import dev.chrisbanes.haze.rememberHazeState
import com.blur.notch.notificationbar.ui.theme.Tone
import com.blur.notch.notificationbar.ui.theme.toneColor
import com.blur.notch.notificationbar.ui.theme.IslandColors

// =============================================================================
// APP KIT — one single, consistent visual language for every screen.
//
// Rules enforced by this file:
//  * Every colour comes from AppTheme.colors (works in light AND dark).
//  * Every screen has the same background, gutters, insets and rhythm.
//  * Content is grouped into cards; rows inside a card share one divider style.
//  * Nothing is ever hidden behind the status bar or the navigation dock.
// =============================================================================

/** Flat page background; hierarchy comes from surfaces, not glows. */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background),
        content = content
    )
}

/**
 * The single scaffold every screen uses. Scroll content runs under a glass top bar (visible once
 * scrolled) and a glass bottom action bar; both are siblings of the blur source.
 */
@Composable
fun AppScreen(
    modifier: Modifier = Modifier,
    screenName: String? = null,
    bottomInset: Dp = 0.dp,
    horizontalGutter: Dp? = null,
    topBar: (@Composable () -> Unit)? = null,
    bottomAction: (@Composable ColumnScope.() -> Unit)? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!screenName.isNullOrBlank()) {
        TrackScreenView(screenName = screenName)
    }
    val gutter = horizontalGutter ?: AppTheme.layout.screenGutter
    val haze = rememberHazeState()
    val scrollState = rememberScrollState()
    val scrolled by remember { derivedStateOf { scrollState.value > 0 } }
    val layoutDirection = LocalLayoutDirection.current
    // P1 (1.1): a root tab's large title collapses into the glass status bar once it scrolls away.
    val titleSlot = remember { LargeTitleSlot() }
    val collapsePx = with(androidx.compose.ui.platform.LocalDensity.current) { LargeTitleCollapseOffset.toPx() }
    val collapsed by remember { derivedStateOf { scrollState.value > collapsePx } }
    val statusBarTopPx = WindowInsets.statusBars.getTop(androidx.compose.ui.platform.LocalDensity.current)
    androidx.compose.runtime.CompositionLocalProvider(LocalLargeTitleSlot provides titleSlot) {
    AppBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier.imePadding(),
            topBar = {
                if (topBar == null) {
                    // Root tabs: the status bar turns to glass once content scrolls beneath it. The collapsed
                    // title draws below it without changing the measured height, so content never jumps.
                    val showTitle = scrollable && collapsed && titleSlot.title != null
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
                                layout(placeable.width, statusBarTopPx) { placeable.place(0, 0) }
                            }
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .then(if (scrollable && scrolled) Modifier.appGlass(state = haze) else Modifier)
                        ) {
                            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                            AnimatedVisibility(
                                visible = showTitle,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(LargeTitleCollapsedHeight).semantics { heading() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppText(
                                        text = titleSlot.title.orEmpty(),
                                        style = AppTheme.typography.body,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                        color = AppTheme.colors.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (showTitle) AppGlassEdge(Modifier.align(Alignment.BottomCenter))
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .then(if (scrollable && scrolled) Modifier.appGlass(state = haze) else Modifier)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.Center)
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = gutter)
                        ) {
                            topBar()
                        }
                        if (scrollable && scrolled) AppGlassEdge(Modifier.align(Alignment.BottomCenter))
                    }
                }
            },
            bottomBar = {
                if (bottomAction != null) {
                    Box(Modifier.fillMaxWidth().appGlass(state = haze)) {
                        AppGlassEdge(Modifier.align(Alignment.TopCenter))
                        Column(
                            Modifier.align(Alignment.TopCenter)
                                .widthIn(max = 720.dp).fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                                .padding(horizontal = gutter, vertical = AppTheme.spacing.md),
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                            content = bottomAction
                        )
                    }
                }
            }
        ) { innerPadding ->
            val bottomPad = if (bottomAction != null) AppTheme.spacing.lg else bottomInset + AppTheme.spacing.lg
            if (scrollable) {
                Box(Modifier.fillMaxSize().consumeWindowInsets(innerPadding).appGlassSource(haze)) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(
                                start = innerPadding.calculateStartPadding(layoutDirection) + gutter,
                                end = innerPadding.calculateEndPadding(layoutDirection) + gutter,
                                top = innerPadding.calculateTopPadding(),
                                bottom = innerPadding.calculateBottomPadding() + bottomPad
                            ),
                        content = content
                    )
                }
            } else {
                Box(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .padding(horizontal = gutter)
                            .padding(bottom = bottomPad),
                        content = content
                    )
                }
            }
        }
    }
    }
}

private class LargeTitleSlot {
    var title by mutableStateOf<String?>(null)
}

private val LocalLargeTitleSlot = androidx.compose.runtime.staticCompositionLocalOf<LargeTitleSlot?> { null }
private val LargeTitleCollapseOffset = 72.dp
private val LargeTitleCollapsedHeight = 44.dp

/** Large title used by the four root tabs; it collapses into the status bar on scroll (P1 1.1). */
@Composable
fun AppLargeTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    LocalLargeTitleSlot.current?.let { slot -> androidx.compose.runtime.SideEffect { slot.title = title } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = AppTheme.spacing.xl, bottom = AppTheme.spacing.xl),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(text = title, style = AppTheme.typography.h1, color = AppTheme.colors.textPrimary)
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
                AppText(text = subtitle, style = AppTheme.typography.body, color = AppTheme.colors.textSecondary)
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.size(AppTheme.spacing.md))
            trailing()
        }
    }
}

/** Sub-screen top bar: back button, title, optional trailing action. */
@Composable
fun AppTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showBack: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = AppTheme.spacing.sm, bottom = AppTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            AppIconButton(glyph = PillGlyph.ChevronLeft, onClick = onBack, contentDescription = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.w4h_back))
            Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            AppText(text = title, style = AppTheme.typography.h2, color = AppTheme.colors.textPrimary, maxLines = 2)
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(text = subtitle, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary, maxLines = 2)
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.size(AppTheme.spacing.md))
            trailing()
        }
    }
}

/** Round icon button: filled tile on a 44dp target. */
@Composable
fun AppIconButton(
    glyph: PillGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color? = null,
    iconSize: Dp = 18.dp,
    filled: Boolean = true
) {
    val reducedMotion = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.9f else 1f,
        animationSpec = if (reducedMotion) androidx.compose.animation.core.snap() else AppMotion.pressSpring(),
        label = "icon_button_scale"
    )
    Box(
        modifier = modifier
            .size(AppTheme.size.touchTarget)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(CircleShape)
                .background(
                    when {
                        pressed -> AppTheme.colors.fillPressed
                        filled -> AppTheme.colors.surfaceVariant
                        else -> Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(glyph = glyph, tint = tint ?: AppTheme.colors.textPrimary, size = iconSize)
        }
    }
}

/** Small uppercase label that opens a group, aligned with row text. */
@Composable
fun AppSectionTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    AppText(
        text = text.uppercase(),
        style = AppTheme.typography.caption,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        color = AppTheme.colors.textSecondary,
        modifier = modifier.padding(start = AppTheme.layout.cardPadding, bottom = AppTheme.spacing.sm)
    )
}

/** Consistent vertical rhythm between sections. */
@Composable
fun AppSectionSpacer(modifier: Modifier = Modifier) {
    Spacer(modifier = modifier.height(AppTheme.spacing.xxl))
}

/** Card surface: tone-separated in dark, soft shadow in light. No borders, no gradients. */
@Composable
private fun Modifier.appSurface(shape: androidx.compose.ui.graphics.Shape): Modifier =
    this
        .then(
            if (AppTheme.isDark) Modifier
            else Modifier.shadow(1.dp, shape, ambientColor = AppTheme.colors.shadowStrong, spotColor = AppTheme.colors.shadowStrong)
        )
        .clip(shape)
        .background(AppTheme.colors.surface, shape)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(AppTheme.radius.card)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.98f else 1f,
        animationSpec = AppMotion.pressSpring(),
        label = "card_scale"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .appSurface(shape)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            )
            .padding(padding ?: AppTheme.layout.cardPadding),
        content = content
    )
}

/** Grouped list container; rows inside are separated by [AppRowDivider]. */
@Composable
fun AppListCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .appSurface(RoundedCornerShape(AppTheme.radius.card)),
        content = content
    )
}

/** Hairline separator inset to the row text (past the icon tile by default). */
@Composable
fun AppRowDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = Dp.Unspecified
) {
    val inset = if (insetStart == Dp.Unspecified) {
        AppTheme.layout.cardPadding + AppTheme.size.iconTile + AppTheme.spacing.md
    } else insetStart
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = inset)
            .height(AppTheme.stroke.hairline)
            .background(AppTheme.colors.border)
    )
}

@Composable
private fun rowPressedBackground(interaction: MutableInteractionSource): Color {
    val pressed by interaction.collectIsPressedAsState()
    return if (pressed) AppTheme.colors.fillPressed else Color.Transparent
}

/**
 * Navigational row: icon tile, title, optional subtitle and value, chevron.
 * [accent] is for meaning only (status, selection); leave it null for a neutral tile.
 * [pro] shows the same gold Pro pill as [AppToggleRow]'s trailingLabel.
 */
@Composable
fun AppNavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    glyph: PillGlyph? = null,
    accent: Color? = null,
    pro: Boolean = false,
    illustration: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowPressedBackground(interaction))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = AppTheme.size.rowMin)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (glyph != null) {
            AppGlyphBadge(glyph = glyph, tint = accent)
            Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        }
        // The value shares the title's line, so the description keeps the full width.
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(text = title, style = AppTheme.typography.body, color = AppTheme.colors.textPrimary, modifier = Modifier.weight(1f))
                if (pro) {
                    AppStatusPill(
                        text = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.pro_mark),
                        tone = Tone.Pro,
                        showDot = false,
                        modifier = Modifier.padding(start = AppTheme.spacing.sm)
                    )
                }
                if (value != null) {
                    AppText(
                        text = value,
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(start = AppTheme.spacing.sm)
                    )
                }
            }
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(text = subtitle, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
            }
            if (illustration != null) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                illustration()
            }
        }
        Spacer(modifier = Modifier.size(AppTheme.spacing.sm))
        val rtl = LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        AppIcon(
            glyph = PillGlyph.ChevronRight,
            tint = AppTheme.colors.textTertiary,
            size = AppTheme.size.chevron,
            modifier = Modifier.graphicsLayer { scaleX = if (rtl) -1f else 1f }
        )
    }
}

/** Row with a title, explanation and a trailing switch. */
@Composable
fun AppToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    glyph: PillGlyph? = null,
    accent: Color? = null,
    enabled: Boolean = true,
    trailingLabel: String? = null,
    onInfoClick: (() -> Unit)? = null
) {
    // R-25: the whole row is the switch; TalkBack reads the title and subtitle as its name.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.size.rowMin)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (glyph != null) {
            AppGlyphBadge(glyph = glyph, tint = accent)
            Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = AppTheme.spacing.md)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(
                    text = title,
                    style = AppTheme.typography.body,
                    color = if (enabled) AppTheme.colors.textPrimary else AppTheme.colors.textTertiary,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (trailingLabel != null) {
                    AppStatusPill(
                        text = trailingLabel,
                        tone = Tone.Pro,
                        showDot = false,
                        modifier = Modifier.padding(start = AppTheme.spacing.sm)
                    )
                }
            }
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(text = subtitle, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
            }
        }
        if (onInfoClick != null) {
            val aboutLabel = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.w4h_about_fmt, title)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(role = Role.Button, onClick = onInfoClick)
                    .semantics { contentDescription = aboutLabel },
                contentAlignment = Alignment.Center
            ) {
                AppIcon(glyph = PillGlyph.Info, tint = AppTheme.colors.textTertiary, size = AppTheme.size.iconSmall)
            }
        }
        AppSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** Read-only key/value row. */
@Composable
fun AppInfoRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.size.touchTarget)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(text = title, style = AppTheme.typography.body, color = AppTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        AppText(text = value, style = AppTheme.typography.body, color = valueColor ?: AppTheme.colors.textSecondary)
    }
}

/** Icon tile. Neutral by default; a tint means status or selection, never decoration. */
@Composable
fun AppGlyphBadge(
    glyph: PillGlyph,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = AppTheme.size.iconTile
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(AppTheme.radius.sm - 2.dp))
            .background(tint?.copy(alpha = 0.16f) ?: AppTheme.colors.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(glyph = glyph, tint = tint ?: AppTheme.colors.textPrimary, size = size * 0.6f)
    }
}

@Composable
fun AppGlyphBadge(glyph: PillGlyph, tone: Tone, modifier: Modifier = Modifier, size: Dp = AppTheme.size.iconTile) =
    AppGlyphBadge(glyph, modifier, if (tone == Tone.Neutral) null else AppTheme.colors.toneColor(tone), size)

/** Status pill: optional dot plus a short label. */
@Composable
fun AppStatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true
) {
    Row(
        modifier = modifier
            .heightIn(min = 22.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = AppTheme.spacing.sm + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs + 1.dp)
    ) {
        if (showDot) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        }
        AppText(text = text, style = AppTheme.typography.caption, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
fun AppStatusPill(text: String, tone: Tone, modifier: Modifier = Modifier, showDot: Boolean = true) =
    AppStatusPill(text, AppTheme.colors.toneColor(tone), modifier, showDot)

/** The device-style stage that frames a live island preview. */
@Composable
fun AppStage(
    modifier: Modifier = Modifier,
    caption: String? = null,
    targetHeight: Dp = 116.dp,
    minHeight: Dp? = null,
    showStatusBar: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val stageShape = RoundedCornerShape(AppTheme.radius.xl + 4.dp)
    val animatedMinHeight by animateDpAsState(
        targetValue = targetHeight.coerceAtLeast(minHeight ?: 0.dp),
        animationSpec = AppMotion.layoutSpring(),
        label = "stage_min_height"
    )
    val colors = AppTheme.colors
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = animatedMinHeight)
                .then(
                    if (AppTheme.isDark) Modifier
                    else Modifier.shadow(2.dp, stageShape, ambientColor = colors.shadowStrong, spotColor = colors.shadowStrong)
                )
                .clip(stageShape)
                .background(Brush.verticalGradient(listOf(colors.stageTop, colors.stageBottom)))
                .border(AppTheme.stroke.hairline, colors.stageStroke, stageShape)
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(listOf(colors.stageGlowA, Color.Transparent), Offset(size.width * 0.2f, 0f), size.width * 0.6f),
                        radius = size.width * 0.6f,
                        center = Offset(size.width * 0.2f, 0f)
                    )
                    drawCircle(
                        Brush.radialGradient(listOf(colors.stageGlowB, Color.Transparent), Offset(size.width * 0.9f, size.height), size.width * 0.55f),
                        radius = size.width * 0.55f,
                        center = Offset(size.width * 0.9f, size.height)
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                content()
            }
        }
        if (caption != null) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
            AppText(text = caption, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
    }
}

/**
 * Authentic vendor system Status Bar: "9:41" on the left, Signal bars + Battery on the right.
 * Omit carrier text ("5G") during active island presentation to match system 17 HIG.
 */
@Composable
fun PillFontStatusBar(
    modifier: Modifier = Modifier,
    isDarkBackground: Boolean = true,
    time: String = "9:41"
) {
    val contentColor = if (isDarkBackground) {
        Color.White.copy(alpha = 0.92f)
    } else {
        AppTheme.colors.textPrimary
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Time (9:41 in bold bold weight)
        AppText(
            text = time,
            style = AppTheme.typography.islandSubtitle.copy(fontSize = 14.sp),
            fontWeight = FontWeight.Bold,
            color = contentColor
        )

        // Right: Signal Bars + system Battery
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 4 Signal Bars
            SignalBars(
                contentColor = contentColor,
                modifier = Modifier.size(width = 17.dp, height = 11.5.dp)
            )

            // system Battery Glyph
            PillFontStatusBattery(
                contentColor = contentColor,
                modifier = Modifier.size(width = 24.dp, height = 11.5.dp)
            )
        }
    }
}

@Composable
private fun SignalBars(
    contentColor: Color = AppTheme.colors.onAccent.copy(alpha = 0.9f),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barWidth = size.width / 7f
        val gap = barWidth
        val heights = listOf(0.35f, 0.55f, 0.78f, 1.0f)
        for (i in 0..3) {
            val barHeight = size.height * heights[i]
            val x = i * (barWidth + gap)
            val y = size.height - barHeight
            drawRoundRect(
                color = contentColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}

@Composable
private fun PillFontStatusBattery(
    contentColor: Color = AppTheme.colors.onAccent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.2.dp.toPx()
        val bodyWidth = size.width - 2.5.dp.toPx()
        val bodyHeight = size.height
        val corner = 3.dp.toPx()

        // Shell
        drawRoundRect(
            color = contentColor.copy(alpha = 0.35f),
            topLeft = Offset(0f, 0f),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = stroke)
        )

        // Inner solid fill
        val innerPad = stroke + 1.2.dp.toPx()
        val innerWidth = (bodyWidth - innerPad * 2) * 0.92f
        val innerHeight = bodyHeight - innerPad * 2
        drawRoundRect(
            color = contentColor.copy(alpha = 0.95f),
            topLeft = Offset(innerPad, innerPad),
            size = Size(innerWidth, innerHeight),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )

        // Positive Terminal Nub
        val nubWidth = 1.5.dp.toPx()
        val nubHeight = bodyHeight * 0.40f
        drawRoundRect(
            color = contentColor.copy(alpha = 0.45f),
            topLeft = Offset(bodyWidth + 1.dp.toPx(), (bodyHeight - nubHeight) / 2f),
            size = Size(nubWidth, nubHeight),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}

/** Wallpaper tint used behind the island inside [AppStage]. */

/** Short explanatory paragraph shown under a card group. */
@Composable
fun AppFootnote(
    text: String,
    modifier: Modifier = Modifier
) {
    AppText(
        text = text,
        style = AppTheme.typography.caption,
        color = AppTheme.colors.textSecondary,
        modifier = modifier.padding(
            start = AppTheme.layout.cardPadding,
            end = AppTheme.layout.cardPadding,
            top = AppTheme.spacing.sm
        )
    )
}

/** Short benefit/feature list on a fill card: check mark per line. */
@Composable
fun AppCheckList(items: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.radius.md))
            .background(AppTheme.colors.surfaceVariant)
            .padding(AppTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        items.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                AppIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.accent, size = AppTheme.size.iconSmall)
                AppText(text = item, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textPrimary)
            }
        }
    }
}

/** Ordered how-to steps on a fill card: numbered disc per line. */
@Composable
fun AppStepList(items: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.radius.md))
            .background(AppTheme.colors.surfaceVariant)
            .padding(AppTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        items.forEachIndexed { index, item ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                Box(
                    modifier = Modifier
                        .size(AppTheme.size.icon + AppTheme.spacing.xs)
                        .clip(CircleShape)
                        .background(AppTheme.colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    AppText(text = "${index + 1}", style = AppTheme.typography.badge, color = AppTheme.colors.accent)
                }
                AppText(text = item, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textPrimary)
            }
        }
    }
}

/**
 * W3-OptionCard — illustrated option card: illustration slot, title, optional one-line caption.
 * Single-select ([multiSelect] = false): radio semantics, 2dp accent border when selected.
 * Multi-select: checkbox semantics, check badge in the top-end corner when selected.
 * Min 48dp touch target; TalkBack reads role + selected/checked state from selectable/toggleable.
 */
@Composable
fun AppOptionCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    multiSelect: Boolean = false,
    illustration: (@Composable () -> Unit)? = null
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(AppTheme.radius.md)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.surfaceVariant)
            .border(2.dp, if (selected && !multiSelect) colors.accent else Color.Transparent, shape)
            .then(
                if (multiSelect) Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
                else Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.md, horizontal = AppTheme.spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            illustration?.invoke()
            AppText(
                text = title,
                style = AppTheme.typography.caption,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.accent else colors.textPrimary,
                maxLines = 1
            )
            caption?.let {
                AppText(text = it, style = AppTheme.typography.caption, color = colors.textSecondary, maxLines = 1)
            }
        }
        if (multiSelect && selected) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(AppTheme.spacing.xs).size(20.dp).clip(CircleShape).background(colors.accent),
                contentAlignment = Alignment.Center
            ) { AppIcon(glyph = PillGlyph.Check, tint = colors.onAccent, size = 14.dp) }
        }
    }
}
