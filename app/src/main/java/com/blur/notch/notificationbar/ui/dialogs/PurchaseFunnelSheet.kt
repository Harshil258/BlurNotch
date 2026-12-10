package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.premium.PurchaseFunnel
import com.blur.notch.notificationbar.data.premium.PurchaseFunnelId
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppHeroArt
import com.blur.notch.notificationbar.ui.kit.AppHeroText
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppSubscriptionDisclosures
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme

@Composable
fun PurchaseFunnelSheet(
    funnel: PurchaseFunnel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val billingGateway = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val billingStatus by billingGateway.status.collectAsState()
    var revealed by remember(funnel.id) { mutableStateOf(!funnel.requiresReveal) }
    val justRevealed = funnel.requiresReveal && revealed

    HideIslandWhileVisible()
    LaunchedEffect(Unit) { billingGateway.trackPaywallViewed(funnel.id.name) }

    AppSheet(
        onDismiss = onDismiss,
        title = funnel.title,
        actions = {
            AppDialogActions(
                primary = if (revealed) "Continue in Google Play" else "Reveal offer",
                onPrimary = { if (revealed) billingGateway.startPurchase(funnel.planId) else revealed = true },
                primaryStyle = AppButtonStyle.Pro,
                primaryGlyph = if (revealed) PillGlyph.Crown else PillGlyph.Sparkles,
                secondary = "Restore purchases",
                onSecondary = { billingGateway.restorePurchases() },
                tertiary = "Not now",
                onTertiary = onDismiss
            )
            billingStatus?.let { status ->
                Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                AppText(status, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().appReveal(0),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppHeroArt(
                art = if (justRevealed) R.drawable.art_hero_pro_gem else R.drawable.art_hero_gift,
                celebrating = justRevealed
            )
            AppHeroText(
                pill = if (funnel.id == PurchaseFunnelId.Welcome) "WELCOME GIFT" else "LIFETIME PLAN",
                title = "Pro, yours for life",
                subtitle = funnel.message
            )
        }
        AppSubscriptionDisclosures(modifier = Modifier.appReveal(1))
    }
}
