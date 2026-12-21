package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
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
    val benefits = remember { ProBenefits.map { it.title } }

    HideIslandWhileVisible()

    AppSheet(
        onDismiss = onDismiss,
        title = "Unlock Pro",
        glyph = PillGlyph.Crown,
        accent = AppTheme.colors.pro,
        actions = {
            AppDialogActions(
                primary = if (canPurchase) PaywallPlans.ctaLabel(selectedPlan, pricing[selectedPlan.id]) else "Retry prices",
                onPrimary = { if (canPurchase) onSelectPlan(selectedPlan.id) else billingGateway.refreshPrices() },
                primaryStyle = AppButtonStyle.Pro,
                primaryEnabled = selectedPlan != null,
                secondary = "Restore purchases",
                onSecondary = { billingGateway.restorePurchases() },
                tertiary = "Maybe later",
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
