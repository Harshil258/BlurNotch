package com.blur.notch.notificationbar.ui.kit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.motion.pressScale
import kotlinx.coroutines.delay
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.data.premium.FormattedPlanDetails
import com.blur.notch.notificationbar.ui.components.AlbumArtThumb
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.WaveformAnimation
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.Tone

/**
 * World-class Blur notch notification bar Pro Hero with an interactive Blur notch notification bar preview.
 * Allows prospective subscribers to tap and experience Pro states (Music, Calls, Action Island).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AuroraProHeroCard(
    isProActive: Boolean,
    proExpiresAt: Long?,
    modifier: Modifier = Modifier,
    isPaidPro: Boolean = false,
    isTrial: Boolean = false,
    trialDaysRemaining: Int = 0,
    compactPreview: Boolean = false
) {
    var previewMode by remember { mutableIntStateOf(0) }
    val cardShape = RoundedCornerShape(AppTheme.radius.card)

    val statusPillText = when {
        isPaidPro -> "PRO ACTIVE"
        isTrial -> "TRIAL ACTIVE"
        isProActive -> "PASS ACTIVE"
        else -> "FULL EXPERIENCE"
    }
    val statusPillColor = when {
        isPaidPro -> AppTheme.colors.success
        isTrial -> AppTheme.colors.accent
        isProActive -> AppTheme.colors.accent
        else -> AppTheme.colors.accent
    }

    val heroTitle = when {
        isPaidPro -> "Blur notch notification bar Pro is Active"
        isTrial -> "7-Day Free Trial Active"
        isProActive -> "Blur notch notification bar Pro Pass Active"
        else -> "Unlock Blur notch notification bar Pro"
    }

    val heroSubtitle = when {
        isPaidPro -> "Your purchased plan is active. Enjoy your premium island features."
        isTrial -> if (trialDaysRemaining > 0) {
            "$trialDaysRemaining days remaining in trial · Unlock permanent access anytime."
        } else {
            "7-day trial active · Unlock permanent access anytime."
        }
        proExpiresAt != null -> "Pass active · ${remainingHours(proExpiresAt)}h remaining"
        isProActive -> "Pro styles, presets and Quick Controls unlocked."
        else -> "Your island, with more ways to make it yours."
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AppTheme.colors.surface, cardShape)
            .padding(AppTheme.layout.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        if (!compactPreview) {
            // Brand Badge and Status
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
            // Blur notch notification bar Pro Glowing Pill
            AppStatusPill(text = "PRO", tone = Tone.Pro, showDot = false)

            AppStatusPill(
                text = statusPillText,
                color = statusPillColor,
                showDot = false
            )
            }

            // Title and Value Statement
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
                AppText(
                    text = heroTitle,
                    style = AppTheme.typography.h2,
                    color = AppTheme.colors.textPrimary
                )
                AppText(
                    text = heroSubtitle,
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        // Live Interactive Blur notch notification bar Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppTheme.radius.xl))
                .background(Color(0xFF06080F))
                .border(0.5.dp, Color(0x1FFFFFFF), RoundedCornerShape(AppTheme.radius.xl))
                .padding(vertical = AppTheme.spacing.md, horizontal = AppTheme.spacing.md)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
            ) {
                // Mini system Status Bar
                PillFontStatusBar(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.xs),
                    isDarkBackground = true
                )

                // Blur notch notification bar Capsule (Interactive Demo)
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(0.5.dp, Color(0x33FFFFFF), CircleShape)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = previewMode,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "island_preview"
                    ) { mode ->
                        when (mode) {
                            0 -> { // Music Mode
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AlbumArtThumb(seed = "AuroraProTrack", size = 22.dp)
                                    Column {
                                        AppText(
                                            text = "Heat Waves",
                                            style = AppTheme.typography.caption.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        AppText(
                                            text = "Glass Animals",
                                            style = AppTheme.typography.caption.copy(fontSize = 9.5.sp),
                                            color = Color(0xAAFFFFFF),
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    WaveformAnimation(
                                        gradient = listOf(AppTheme.colors.accent, AppTheme.colors.accent),
                                        modifier = Modifier.size(width = 16.dp, height = 12.dp)
                                    )
                                }
                            }
                            1 -> { // Call Mode
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF30D158)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PillIcon(glyph = PillGlyph.Phone, tint = Color.White, size = 11.dp)
                                    }
                                    Column {
                                        AppText(
                                            text = "Sarah Jenkins",
                                            style = AppTheme.typography.caption.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        AppText(
                                            text = "02:41 · Active Call",
                                            style = AppTheme.typography.caption.copy(fontSize = 9.5.sp),
                                            color = Color(0xAAFFFFFF),
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    WaveformAnimation(
                                        gradient = listOf(Color(0xFF30D158), AppTheme.colors.accent),
                                        modifier = Modifier.size(width = 16.dp, height = 12.dp)
                                    )
                                }
                            }
                            else -> { // Action Island Mode
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PillIcon(glyph = PillGlyph.Sparkles, tint = Color.Black, size = 11.dp)
                                    }
                                    AppText(
                                        text = "Action Island Pro",
                                        style = AppTheme.typography.caption.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x28FFFFFF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            PillIcon(glyph = PillGlyph.Torch, tint = Color.White, size = 9.dp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x28FFFFFF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            PillIcon(glyph = PillGlyph.Camera, tint = Color.White, size = 9.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

            }
        }
        AppSegmented(
            options = listOf("Music", "Call", "Actions"),
            selectedIndex = previewMode,
            onOptionSelected = { previewMode = it }
        )
    }
}

data class ProBenefit(val glyph: PillGlyph, val title: String, val body: String)

// Only features that are really gated (D-88 matrix); keep in step with Entitlements and StyleGate.
val ProBenefits = listOf(
    ProBenefit(PillGlyph.Palette, "Style every island type", "Give each of the 10 island types its own look in Style Studio."),
    ProBenefit(PillGlyph.Sparkles, "Gradients, frosted glass and glow", "Gradient fills, frosted glass and animated glow borders."),
    ProBenefit(PillGlyph.Expand, "Bouncy and Liquid motion", "Two more ways for the island to open and close."),
    ProBenefit(PillGlyph.Star, "9 Pro presets and 50 saved looks", "Including seasonal presets. Free has the basic presets, Material You and ${com.blur.notch.notificationbar.data.premium.StyleGate.FREE_USER_PRESETS} saved looks."),
    ProBenefit(PillGlyph.Controls, "Bigger Quick Controls", "8 apps, 6 contacts and 4 actions, plus compact music controls."),
    ProBenefit(PillGlyph.Shield, "No ads on paid plans", "Free trials still show ads."),
)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AppPlanSelectorRow(
    plan: FormattedPlanDetails,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    priceText: String = plan.price,
    priceCaption: String? = null,
    detail: String? = plan.note,
    badge: String? = plan.badge,
    enabled: Boolean = true
) {
    val reduceMotion = LocalReducedMotion.current
    val shape = RoundedCornerShape(AppTheme.radius.card)
    val scale by animateFloatAsState(
        targetValue = if (isSelected && !reduceMotion) 1.01f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "plan_scale"
    )
    val ring by animateColorAsState(
        if (isSelected) AppTheme.colors.accent else AppTheme.colors.border,
        tween(AppMotion.DurationFast),
        label = "plan_ring"
    )
    val fill by animateColorAsState(
        if (isSelected) AppTheme.colors.accentSoft else Color.Transparent,
        tween(AppMotion.DurationMedium),
        label = "plan_fill"
    )
    val radioFill by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "plan_radio"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .clip(shape)
            .background(AppTheme.colors.surface)
            .background(fill)
            .border(if (isSelected) AppTheme.stroke.focus else AppTheme.stroke.hairline, ring, shape)
            .selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .border(1.5.dp, if (isSelected) AppTheme.colors.accent else AppTheme.colors.textTertiary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = radioFill
                        scaleY = radioFill
                        alpha = radioFill.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(AppTheme.colors.accent),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.onAccent, size = 13.dp)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
            ) {
                AppText(
                    plan.title,
                    style = AppTheme.typography.body,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.textPrimary
                )
                badge?.let {
                    AppText(
                        text = it,
                        style = AppTheme.typography.badge,
                        color = AppTheme.colors.onAccent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AppTheme.colors.accent)
                            .padding(horizontal = AppTheme.spacing.sm, vertical = AppTheme.spacing.xxs)
                    )
                }
            }
            detail?.let { AppText(it, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary) }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
            AppText(
                priceText,
                style = AppTheme.typography.h3,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.textPrimary
            )
            priceCaption?.let { AppText(it, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary) }
        }
    }
}

private data class ComparisonFeatureRow(
    val title: String,
    val freeValue: String?,
    val freeIncluded: Boolean,
    val proValue: String?,
    val proIncluded: Boolean
)

/**
 * Free vs Pro comparison matrix ensuring complete transparency before purchase.
 */
@Composable
fun AppFreeVsProComparisonCard(
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        ComparisonFeatureRow("Island on every state", null, true, null, true),
        ComparisonFeatureRow("Colour, size, corners, flat top", null, true, null, true),
        ComparisonFeatureRow("Style each island type", "Music", true, "All 10", true),
        ComparisonFeatureRow("Gradient, frosted, glow", null, false, null, true),
        ComparisonFeatureRow("Motion styles", "3", true, "5", true),
        ComparisonFeatureRow("Built-in presets", "4", true, "12", true),
        ComparisonFeatureRow("Saved looks", com.blur.notch.notificationbar.data.premium.StyleGate.FREE_USER_PRESETS.toString(), true, "50", true),
        ComparisonFeatureRow("Quick Controls apps", com.blur.notch.notificationbar.data.premium.QuickControlSlots.FREE_SLOTS.toString(), true, "8", true),
        ComparisonFeatureRow("Compact music controls", null, false, null, true),
        ComparisonFeatureRow("No ads", null, false, "Paid plans", true)
    )

    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppText(
                    text = "Feature",
                    style = AppTheme.typography.caption,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.weight(1.8f)
                )
                AppText(
                    text = "Free",
                    style = AppTheme.typography.caption,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier.weight(1.2f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PillIcon(glyph = PillGlyph.Crown, tint = AppTheme.colors.accent, size = 12.dp)
                    AppText(
                        text = "Pro",
                        style = AppTheme.typography.caption,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colors.accent
                    )
                }
            }

            AppRowDivider()

            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = row.title,
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textPrimary,
                        modifier = Modifier.weight(1.8f)
                    )
                    ComparisonStatusCell(
                        text = row.freeValue,
                        isIncluded = row.freeIncluded,
                        isPro = false,
                        modifier = Modifier.weight(1f)
                    )
                    ComparisonStatusCell(
                        text = row.proValue,
                        isIncluded = row.proIncluded,
                        isPro = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                if (index < rows.lastIndex) {
                    AppRowDivider()
                }
            }
        }
    }
}

@Composable
private fun ComparisonStatusCell(
    text: String?,
    isIncluded: Boolean,
    isPro: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        when {
            text != null -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppTheme.radius.xs))
                        .background(
                            if (isPro) AppTheme.colors.accent.copy(alpha = 0.12f)
                            else AppTheme.colors.surfaceVariant.copy(alpha = 0.6f)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    AppText(
                        text = text,
                        style = AppTheme.typography.caption,
                        fontWeight = if (isPro) FontWeight.Bold else FontWeight.Medium,
                        color = if (isPro) AppTheme.colors.accent else AppTheme.colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
            isIncluded -> {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPro) AppTheme.colors.accent.copy(alpha = 0.16f)
                            else AppTheme.colors.textSecondary.copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PillIcon(
                        glyph = PillGlyph.Check,
                        tint = if (isPro) AppTheme.colors.accent else AppTheme.colors.textSecondary,
                        size = 11.dp
                    )
                }
            }
            else -> {
                AppText(
                    text = "—",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textTertiary
                )
            }
        }
    }
}

/**
 * Standard legal footnote and disclosure for Play Billing subscriptions.
 */
@Composable
fun AppSubscriptionDisclosures(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = AppTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
    ) {
        AppText(
            text = "Subscriptions renew automatically unless canceled at least 24 hours before the end of the current billing cycle. You can manage or cancel your subscription at any time in Google Play Account Settings.",
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textTertiary
        )
        AppText(
            text = "Purchases and entitlements are securely verified by Google Play. One-time passes and subscriptions unlock Blur notch notification bar Pro immediately.",
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textTertiary
        )
    }
}

private fun remainingHours(expiresAtMillis: Long): Long =
    ((expiresAtMillis - System.currentTimeMillis()).coerceAtLeast(0L) / (60L * 60L * 1000L)).coerceAtLeast(1L)
