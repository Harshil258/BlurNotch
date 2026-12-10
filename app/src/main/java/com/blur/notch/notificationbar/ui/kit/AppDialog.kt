package com.blur.notch.notificationbar.ui.kit

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.localization.appString
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Window dim behind every dialog and sheet (D-91); the only scrim, so it also covers the system bars.
private const val ScrimAlpha = 0.45f

/**
 * Centred alert: optional tinted icon (or [hero]), title, body, then [content], [actions] and [footer].
 * No close X unless [showClose]: Back and a scrim tap already cancel (D-91).
 */
@Composable
fun AppDialog(
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    glyph: PillGlyph? = null,
    accent: Color? = null,
    dismissOnOutsideTap: Boolean = true,
    showClose: Boolean = false,
    glow: Color? = null,
    hero: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val motion = rememberDialogMotion(onDismiss, AppMotion.DurationFast)
    Dialog(
        onDismissRequest = { if (dismissOnOutsideTap) motion.dismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnOutsideTap,
            dismissOnClickOutside = dismissOnOutsideTap
        )
    ) {
        DialogWindowEffects()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .tapToDismiss(dismissOnOutsideTap, motion::dismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(AppTheme.spacing.xxl),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = modifier
                    .widthIn(max = AppTheme.size.dialogMaxWidth)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = motion.progress
                        alpha = p
                        scaleX = 0.96f + 0.04f * p
                        scaleY = 0.96f + 0.04f * p
                    }
                    .dialogSurface(RoundedCornerShape(AppTheme.radius.dialog))
                    .then(if (glow != null) Modifier.topGlow(glow) else Modifier)
                    .consumeTaps()
                    .semantics { paneTitle = title }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(AppTheme.spacing.xxl)
                ) {
                    if (hero != null) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, content = hero)
                    } else {
                        AlertHeader(title, subtitle, glyph, accent, reserveClose = showClose)
                    }
                    if (content != null) {
                        Spacer(Modifier.height(AppTheme.spacing.xl))
                        content()
                    }
                    if (actions != null) {
                        Spacer(Modifier.height(AppTheme.spacing.xxl))
                        actions()
                    }
                    if (footer != null) footer()
                }
                if (showClose) {
                    DialogCloseButton(
                        onClick = motion::dismiss,
                        modifier = Modifier.align(Alignment.TopEnd).padding(AppTheme.spacing.sm)
                    )
                }
            }
        }
    }
}

/**
 * Bottom sheet for longer content. [actions] stay pinned above the navigation bar while [content]
 * scrolls under them. Close X only when the sheet has no explicit cancel ([showClose]).
 */
@Composable
fun AppSheet(
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    glyph: PillGlyph? = null,
    accent: Color? = null,
    showClose: Boolean = false,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val motion = rememberDialogMotion(onDismiss, AppMotion.DurationMedium)
    Dialog(
        onDismissRequest = motion::dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        DialogWindowEffects()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .tapToDismiss(true, motion::dismiss)
                .statusBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val scroll = rememberScrollState()
            Column(
                modifier = modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .graphicsLayer { translationY = (1f - motion.progress) * size.height }
                    .dialogSurface(RoundedCornerShape(topStart = AppTheme.radius.dialog, topEnd = AppTheme.radius.dialog))
                    .consumeTaps()
                    .semantics { paneTitle = title }
            ) {
                SheetHeader(title, subtitle, glyph, accent, onClose = if (showClose) motion::dismiss else null)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(scroll)
                        .padding(horizontal = AppTheme.spacing.xxl)
                        .padding(top = AppTheme.spacing.xl, bottom = if (actions == null) AppTheme.spacing.xxl else AppTheme.spacing.lg)
                        .then(if (actions == null) Modifier.navigationBarsPadding() else Modifier),
                    content = content
                )
                if (actions != null) {
                    if (scroll.canScrollForward) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(AppTheme.stroke.hairline)
                                .background(AppTheme.colors.border)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = AppTheme.spacing.xxl, end = AppTheme.spacing.xxl, top = AppTheme.spacing.lg, bottom = AppTheme.spacing.xxl),
                        content = actions
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertHeader(title: String, subtitle: String?, glyph: PillGlyph?, accent: Color?, reserveClose: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (reserveClose) AppTheme.spacing.xl else 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val icon = glyph?.takeIf { it != PillGlyph.Close }
        if (icon != null) {
            TintedGlyph(icon, accent ?: AppTheme.colors.accent, AppTheme.size.dialogIcon)
            Spacer(Modifier.height(AppTheme.spacing.lg))
        }
        AppText(
            text = title,
            style = AppTheme.typography.h2,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
        if (subtitle != null) {
            Spacer(Modifier.height(AppTheme.spacing.sm))
            AppText(
                text = subtitle,
                style = AppTheme.typography.body,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SheetHeader(title: String, subtitle: String?, glyph: PillGlyph?, accent: Color?, onClose: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(top = AppTheme.spacing.lg)) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 32.dp, height = 4.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.textTertiary)
        )
        Spacer(Modifier.height(AppTheme.spacing.lg))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = AppTheme.spacing.xxl, end = if (onClose != null) AppTheme.spacing.sm else AppTheme.spacing.xxl),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val icon = glyph?.takeIf { it != PillGlyph.Close }
            if (icon != null) {
                TintedGlyph(icon, accent ?: AppTheme.colors.accent, AppTheme.size.touchTarget - AppTheme.spacing.xs)
                Spacer(Modifier.width(AppTheme.spacing.md))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
                AppText(
                    text = title,
                    style = AppTheme.typography.h2,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (subtitle != null) {
                    AppText(text = subtitle, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                }
            }
            if (onClose != null) {
                Spacer(Modifier.width(AppTheme.spacing.xs))
                DialogCloseButton(onClick = onClose)
            }
        }
    }
}

// Meaningful glyph in a soft tinted circle; never a neutral placeholder tile.
@Composable
private fun TintedGlyph(glyph: PillGlyph, tint: Color, size: Dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        PillIcon(glyph = glyph, tint = tint, size = size * 0.5f)
    }
}

@Composable
private fun DialogCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .size(AppTheme.size.touchTarget)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Close" },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(AppTheme.size.dialogClose)
                .clip(CircleShape)
                .background(AppTheme.colors.textPrimary.copy(alpha = if (pressed) 0.16f else 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            PillIcon(glyph = PillGlyph.Close, tint = AppTheme.colors.textSecondary, size = AppTheme.size.iconSmall)
        }
    }
}

@Composable
private fun Modifier.dialogSurface(shape: Shape): Modifier =
    this
        .clip(shape)
        // Frosted when the window blurs what is behind it (API 31+); opaque otherwise.
        .background(
            AppTheme.colors.surfaceElevated.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.84f else 1f),
            shape
        )
        .border(AppTheme.stroke.hairline, AppTheme.colors.glassEdge, shape)

// A soft hue rising from the top edge, for celebratory or premium dialogs.
private fun Modifier.topGlow(color: Color): Modifier = drawBehind {
    drawRect(
        Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.32f), color.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(size.width / 2f, 0f),
            radius = size.width * 0.85f
        )
    )
}

@Composable
private fun Modifier.tapToDismiss(enabled: Boolean, onTap: () -> Unit): Modifier {
    if (!enabled) return this
    val latest by rememberUpdatedState(onTap)
    return pointerInput(Unit) { detectTapGestures { latest() } }
}

// Swallows taps on the card's empty area so they never reach the scrim.
private fun Modifier.consumeTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }

// One scrim (window dim) for every dialog and sheet, plus native window blur on API 31+.
@Composable
private fun DialogWindowEffects() {
    val view = LocalView.current
    val radiusPx = with(LocalDensity.current) { AppTheme.size.glassBlur.roundToPx() }
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(ScrimAlpha)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = radiusPx }
        }
    }
}

private class DialogMotion(private val progressState: () -> Float, private val onDismissRequest: () -> Unit) {
    val progress: Float get() = progressState()
    fun dismiss() = onDismissRequest()
}

// Enter on first frame; close/back/outside play the exit before the caller removes the dialog.
@Composable
private fun rememberDialogMotion(onDismiss: () -> Unit, enterMillis: Int): DialogMotion {
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var shown by remember { mutableStateOf(reduced) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (shown) tween(enterMillis, easing = AppMotion.EaseOutExpo)
        else tween(AppMotion.DurationFast, easing = AppMotion.EaseInOut),
        label = "dialog_motion"
    )
    return DialogMotion(progressState = { progress }) {
        if (reduced) {
            onDismiss()
        } else if (!closing) {
            closing = true
            shown = false
            scope.launch {
                delay(AppMotion.DurationFast.toLong())
                onDismiss()
            }
        }
    }
}

/**
 * Dialog and sheet actions (D-91). Two short actions sit side by side, equal width: secondary left,
 * primary right. If either label needs more than one line, or a [tertiary] exists, they stack with
 * the primary on top; [tertiary] is a text action below.
 */
@Composable
fun AppDialogActions(
    primary: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryStyle: AppButtonStyle = AppButtonStyle.Primary,
    secondary: String? = null,
    onSecondary: (() -> Unit)? = null,
    secondaryStyle: AppButtonStyle = AppButtonStyle.Secondary,
    primaryGlyph: PillGlyph? = null,
    primaryEnabled: Boolean = true,
    primaryLoading: Boolean = false,
    secondaryEnabled: Boolean = true,
    tertiary: String? = null,
    onTertiary: (() -> Unit)? = null
) {
    val second = if (secondary != null && onSecondary != null) secondary to onSecondary else null
    val third = if (tertiary != null && onTertiary != null) tertiary to onTertiary else null
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = AppTheme.spacing.md
        val half = (maxWidth - gap) / 2
        val primaryFits = rememberFitsOneLine(primary, primaryStyle == AppButtonStyle.Pro, half)
        val secondFits = second?.let { rememberFitsOneLine(it.first, secondaryStyle == AppButtonStyle.Pro, half) } ?: false
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            if (second != null && third == null && primaryFits && secondFits) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    AppButton(
                        text = second.first,
                        onClick = second.second,
                        modifier = Modifier.weight(1f),
                        style = secondaryStyle,
                        enabled = secondaryEnabled,
                        size = AppButtonSize.Dialog
                    )
                    AppButton(
                        text = primary,
                        onClick = onPrimary,
                        modifier = Modifier.weight(1f),
                        style = primaryStyle,
                        enabled = primaryEnabled,
                        loading = primaryLoading,
                        size = AppButtonSize.Dialog
                    )
                }
            } else {
                AppButton(
                    text = primary,
                    onClick = onPrimary,
                    style = primaryStyle,
                    glyph = primaryGlyph,
                    enabled = primaryEnabled,
                    loading = primaryLoading,
                    size = AppButtonSize.Dialog
                )
                if (second != null) {
                    AppButton(
                        text = second.first,
                        onClick = second.second,
                        style = secondaryStyle,
                        enabled = secondaryEnabled,
                        size = AppButtonSize.Dialog
                    )
                }
            }
            if (third != null) {
                AppTextButton(
                    text = third.first,
                    onClick = third.second,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun rememberFitsOneLine(label: String, leadingGlyph: Boolean, width: Dp): Boolean {
    val measurer = rememberTextMeasurer()
    val text = appString(label)
    val style = AppTheme.typography.button
    val density = LocalDensity.current
    val chrome = appButtonContentPadding(AppButtonSize.Dialog) * 2 +
        if (leadingGlyph) AppTheme.size.iconSmall + AppTheme.spacing.sm else 0.dp
    return remember(text, style, width, density, chrome) {
        val textWidth = with(density) { measurer.measure(text, style, softWrap = false, maxLines = 1).size.width.toDp() }
        textWidth + chrome <= width
    }
}
