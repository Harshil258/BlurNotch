package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.data.premium.PaywallPlans
import com.blur.notch.notificationbar.data.premium.PaywallPricing
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppPlanSelectorRow
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppSubscriptionDisclosures
import com.blur.notch.notificationbar.ui.kit.AuroraProHeroCard
import com.blur.notch.notificationbar.ui.kit.ProBenefits
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme

@Composable
fun ProPaywallSheet(
    onDismiss: () -> Unit,
    onSelectPlan: (String) -> Unit,
    // D-104 intro offer: preselect Yearly and disclose intro → renewal terms; caller buys with the intro token.
    introOffer: Boolean = false
) {
    val context = LocalContext.current
    val billingGateway = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val isDebugBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val releaseProvider = remember(isDebugBuild) { AppReleaseRuntimeConfig.provider(context, isDebugBuild) }
    val releaseConfig by releaseProvider.config.collectAsState()
    val livePlans by billingGateway.plans.collectAsState()
    val billingStatus by billingGateway.status.collectAsState()
    val plans = remember(livePlans, releaseConfig) { PaywallPlans.visible(livePlans, releaseConfig) }
    val pricing = remember(plans) { plans.associate { it.id to PaywallPricing.of(it) } }
    var selectedPlanId by remember { mutableStateOf(if (introOffer) "yearly" else null) }
    val selectedPlan = plans.firstOrNull { it.id == selectedPlanId } ?: PaywallPlans.defaultSelection(plans, releaseConfig.paywallDefaultPlan)
    val canPurchase = selectedPlan != null && pricing[selectedPlan.id] != null
    LaunchedEffect(releaseConfig.weeklyPlanId, releaseConfig.monthlyPlanId, releaseConfig.yearlyPlanId, releaseConfig.lifetimePlanId) {
        billingGateway.refreshPrices()
    }
    val benefits = ProBenefits.map { androidx.compose.ui.res.stringResource(it.title) }

    HideIslandWhileVisible()

    AppSheet(
        onDismiss = onDismiss,
        title = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.w4m_ctxpay_unlock_pro),
        glyph = PillGlyph.Crown,
        accent = AppTheme.colors.pro,
        actions = {
            AppDialogActions(
                primary = if (canPurchase) PaywallPlans.ctaLabel(selectedPlan, pricing[selectedPlan.id]) else androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.w4m_premium_retry_prices),
                onPrimary = { if (canPurchase) onSelectPlan(selectedPlan.id) else billingGateway.refreshPrices() },
                primaryStyle = AppButtonStyle.Pro,
                // M-19: no purchase until Play has returned a real price for the selected plan.
                primaryEnabled = selectedPlan != null && pricing[selectedPlan.id] != null,
                secondary = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.membership_restore),
                onSecondary = { billingGateway.restorePurchases() },
                tertiary = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.w4m_exitoffer_maybe_later),
                onTertiary = onDismiss
            )
            billingStatus?.let { status ->
                Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                AppText(status, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
            }
        }
    ) {
        AuroraProHeroCard(
            isProActive = false,
            proExpiresAt = null,
            compactPreview = true,
            modifier = Modifier.appReveal(0)
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppCheckList(items = benefits, modifier = Modifier.appReveal(1))

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        Column(
            modifier = Modifier.appReveal(2),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            plans.forEach { plan ->
                // M-19: skeleton price row while Play prices load, never a "—" placeholder.
                if (pricing[plan.id] == null) {
                    PlanPriceSkeletonRow()
                    return@forEach
                }
                AppPlanSelectorRow(
                    plan = plan,
                    isSelected = selectedPlan?.id == plan.id,
                    onClick = { selectedPlanId = plan.id },
                    enabled = pricing[plan.id] != null,
                    priceText = if (pricing[plan.id] != null) plan.price else "—",
                    badge = PaywallPlans.badge(plan.id, pricing)
                )
            }
        }
        AppText(
            text = PaywallPricing.disclosure(
                selectedPlan?.price.orEmpty(),
                selectedPlan?.let { pricing[it.id] },
                System.currentTimeMillis(),
                intro = selectedPlan?.takeIf { introOffer && it.id == "yearly" }?.introPhase
            ),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary,
            modifier = Modifier.appReveal(3).padding(top = AppTheme.spacing.sm)
        )
        AppSubscriptionDisclosures(modifier = Modifier.appReveal(3))
        com.blur.notch.notificationbar.ui.screens.LegalLinks(releaseConfig)
    }
}

/** M-19: placeholder plan row (radio + name + price bars) shown until the plan's Play price arrives. */
@Composable
private fun PlanPriceSkeletonRow() {
    val reduceMotion = LocalReducedMotion.current
    val pulse = if (reduceMotion) 0.6f else {
        val transition = rememberInfiniteTransition(label = "price_skeleton")
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "price_skeleton_alpha"
        ).value
    }
    val loading = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.m142_price_loading)
    val shape = RoundedCornerShape(AppTheme.radius.card)
    val bar = AppTheme.colors.surfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(AppTheme.colors.surface)
            .border(AppTheme.stroke.hairline, AppTheme.colors.border, shape)
            .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.md)
            .semantics { contentDescription = loading },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        Box(Modifier.width(20.dp).height(20.dp).alpha(pulse).clip(RoundedCornerShape(AppTheme.radius.sm)).background(bar))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
            Box(Modifier.width(96.dp).height(14.dp).alpha(pulse).clip(RoundedCornerShape(AppTheme.radius.xs)).background(bar))
            Box(Modifier.width(140.dp).height(10.dp).alpha(pulse).clip(RoundedCornerShape(AppTheme.radius.xs)).background(bar))
        }
        Box(Modifier.width(64.dp).height(16.dp).alpha(pulse).clip(RoundedCornerShape(AppTheme.radius.xs)).background(bar))
    }
}
