package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.analytics.StyleAnalytics
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.FeatureTrials
import com.blur.notch.notificationbar.data.premium.FeatureTryEndedPolicy
import com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.premium.TrialNotice
import com.blur.notch.notificationbar.data.premium.TrialNoticePolicy
import com.blur.notch.notificationbar.data.premium.TrialSnapshot
import com.blur.notch.notificationbar.data.premium.UpsellCard
import com.blur.notch.notificationbar.data.premium.UpsellPolicy
import com.blur.notch.notificationbar.data.premium.UpsellStore
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonSize
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import com.blur.notch.notificationbar.ui.dialogs.ProPaywallSheet
import com.blur.notch.notificationbar.ui.screens.style.headline
import com.blur.notch.notificationbar.ui.theme.AppTheme
import java.text.DateFormat
import java.util.Date

/** W2-Home: what Home's single sales slot shows on this visit. */
enum class HomeSalesSurface { TRIAL, UPSELL, AD }

/** W2-Home: at most one sales surface per visit, trial/expiry > upsell card > ad. */
object HomeSalesPolicy {
    fun pick(trialDue: Boolean, upsellDue: Boolean): HomeSalesSurface = when {
        trialDue -> HomeSalesSurface.TRIAL
        upsellDue -> HomeSalesSurface.UPSELL
        else -> HomeSalesSurface.AD // the ad slot itself still checks Pro/consent/Remote Config
    }
}

/**
 * Home's calm monetisation slot (D-103/D-104, W2-Home): exactly one of trial notice, upsell card or the
 * native ad, never modal except the one-time trial-expiry sheet, which also takes the session's single interruption.
 */
@Composable
fun HomeMonetization(
    islandReady: Boolean,
    onNavigateToPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val manager = remember { EntitlementManager.getInstance(context) }
    val entitlement by manager.entitlement.collectAsState()
    val trial by manager.trialManager.trialSnapshotFlow.collectAsState(initial = TrialSnapshot())
    val config by AppReleaseRuntimeConfig.updates.collectAsState(initial = AppReleaseRuntimeConfig.current())
    val billing = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val plans by billing.plans.collectAsState()
    val store = remember { UpsellStore(context) }
    var revision by remember { mutableIntStateOf(0) }
    var introPaywallToken by remember { mutableStateOf<String?>(null) }
    // Unresolved entitlement: show nothing rather than flash an ad or card at a Pro user.
    if (!entitlement.isResolved) return
    val premium = config.premiumEnabled

    val now = System.currentTimeMillis()
    val notice = remember(entitlement, trial, revision) {
        TrialNoticePolicy.notice(
            isPaid = entitlement.isAdFreePaidUser,
            trialExpiresAt = trial.expiresAtMillis,
            nowMillis = now,
            welcomeSeen = store.trialWelcomeSeen,
            endingDismissed = store.trialEndingDismissed,
            expirySheetSeen = store.trialExpirySeen,
        )
    }
    val yearly = plans.firstOrNull { it.id == "yearly" }
    val trials by FeatureTrials.active.collectAsState()
    val tryEnded = remember(entitlement, trials, revision) {
        FeatureTryEndedPolicy.due(trials, FeatureTrials.acknowledgedEnds(), entitlement.isActive, now)
            ?.let { id -> Feature.entries.firstOrNull { it.id == id } }
    }
    val card = remember(entitlement, notice, yearly, revision, tryEnded) {
        if (notice != TrialNotice.NONE || tryEnded != null) null
        else UpsellPolicy.nextCard(
            isProActive = entitlement.isActive,
            nowMillis = now,
            installAgeDays = if (trial.startTimeMillis > 0) ((now - trial.startTimeMillis) / 86_400_000L).toInt() else 0,
            lastShownAt = store.lastCardAt,
            shownCount = store.cardCount,
            cooldownHours = config.upsellCooldownHours,
            tasksTotal = store.tasksTotal,
            tasksAtLastCard = store.tasksAtLastCard,
            hasIntroOffer = yearly?.introOfferToken != null,
            introShown = store.introShown,
        )
    }
    val date = { millis: Long -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis)) }
    val surface = HomeSalesPolicy.pick(
        trialDue = premium && (tryEnded != null || notice == TrialNotice.ENDING_SOON || notice == TrialNotice.EXPIRED ||
            (notice == TrialNotice.WELCOME && islandReady)),
        upsellDue = premium && (card == UpsellCard.POST_DELIGHT || (card == UpsellCard.INTRO_OFFER && yearly?.introPrice != null)),
    )

    if (surface == HomeSalesSurface.AD) {
        // D-101: Home's one ad, Medium, with its Remove-ads link.
        QuietNativePlacement(
            placement = AdPlacements.PLAYGROUND_NATIVE,
            size = NativeAdSize.Medium,
            modifier = modifier,
            footer = {
                AppTextButton(
                    text = stringResource(R.string.remove_ads_link),
                    onClick = onNavigateToPremium,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        )
    } else if (surface == HomeSalesSurface.TRIAL) {
        when (notice) {
            TrialNotice.WELCOME -> if (islandReady) {
                LaunchedEffect(Unit) { StyleAnalytics.trialCardView(context, "welcome") }
                NoticeCard(
                    title = stringResource(R.string.trial_welcome_title, trial.durationDays),
                    body = stringResource(R.string.trial_welcome_body, date(trial.expiresAtMillis)),
                    primary = stringResource(R.string.trial_welcome_ok),
                    onPrimary = { store.markTrialWelcomeSeen(); revision += 1 },
                    secondary = null,
                    onSecondary = null,
                    modifier = modifier,
                )
            }
            TrialNotice.ENDING_SOON -> {
                LaunchedEffect(Unit) { StyleAnalytics.trialCardView(context, "ending") }
                NoticeCard(
                    title = stringResource(R.string.trial_ending_title),
                    body = stringResource(R.string.trial_ending_body, date(trial.expiresAtMillis)),
                    primary = stringResource(R.string.trial_keep_pro),
                    onPrimary = onNavigateToPremium,
                    secondary = stringResource(R.string.upsell_not_now),
                    onSecondary = { store.markTrialEndingDismissed(); revision += 1 },
                    modifier = modifier,
                )
            }
            TrialNotice.EXPIRED -> {
                var claimed by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (FullscreenAdCoordinator.canInterrupt()) {
                        FullscreenAdCoordinator.markInterrupted()
                        claimed = true
                        StyleAnalytics.trialCardView(context, "expired")
                    }
                }
                if (claimed) {
                    val close: () -> Unit = { store.markTrialExpirySeen(); revision += 1 }
                    TrialExpirySheet(
                        used = store.usedProFeatures().mapNotNull { id -> Feature.entries.firstOrNull { it.id == id } },
                        onSeePlans = { close(); onNavigateToPremium() },
                        onContinueFree = close,
                    )
                }
            }
            TrialNotice.NONE -> if (tryEnded != null) {
                var claimed by remember(tryEnded) { mutableStateOf(false) }
                LaunchedEffect(tryEnded) {
                    if (FullscreenAdCoordinator.canInterrupt()) {
                        FullscreenAdCoordinator.markInterrupted()
                        claimed = true
                        StyleAnalytics.upsellCard(context, "try_ended_${tryEnded.id}", "shown")
                    }
                }
                if (claimed) {
                    val close: () -> Unit = { FeatureTrials.acknowledgeEnd(tryEnded.id); revision += 1 }
                    TryEndedSheet(
                        feature = tryEnded,
                        onKeep = {
                            StyleAnalytics.upsellCard(context, "try_ended_${tryEnded.id}", "tapped")
                            close(); onNavigateToPremium()
                        },
                        onContinueFree = close,
                    )
                }
            }
        }
    } else {
        when (card) {
            UpsellCard.INTRO_OFFER -> if (yearly?.introPrice != null) {
                LaunchedEffect(Unit) { store.markCardShown(card); StyleAnalytics.upsellCard(context, "intro_offer", "shown") }
                NoticeCard(
                    title = stringResource(R.string.upsell_intro_title, yearly.introPrice),
                    body = stringResource(R.string.upsell_intro_body, yearly.price),
                    primary = stringResource(R.string.upsell_see_plans),
                    onPrimary = {
                        StyleAnalytics.upsellCard(context, "intro_offer", "tapped")
                        introPaywallToken = yearly.introOfferToken // full paywall disclosure before any purchase
                    },
                    secondary = stringResource(R.string.upsell_not_now),
                    onSecondary = { StyleAnalytics.upsellCard(context, "intro_offer", "dismissed"); revision += 1 },
                    modifier = modifier,
                )
            }
            UpsellCard.POST_DELIGHT -> {
                LaunchedEffect(Unit) { store.markCardShown(card); StyleAnalytics.upsellCard(context, "post_delight", "shown") }
                NoticeCard(
                    title = stringResource(R.string.upsell_delight_title),
                    body = stringResource(R.string.upsell_delight_body),
                    primary = stringResource(R.string.upsell_see_plans),
                    onPrimary = { StyleAnalytics.upsellCard(context, "post_delight", "tapped"); onNavigateToPremium() },
                    secondary = stringResource(R.string.upsell_not_now),
                    onSecondary = { StyleAnalytics.upsellCard(context, "post_delight", "dismissed"); revision += 1 },
                    modifier = modifier,
                )
            }
            null -> Unit
        }
    }
    introPaywallToken?.let { token ->
        ProPaywallSheet(
            onDismiss = { introPaywallToken = null },
            onSelectPlan = { planId ->
                billing.startPurchase(planId, token.takeIf { planId == "yearly" })
                introPaywallToken = null
            },
            introOffer = true
        )
    }
}

@Composable
private fun NoticeCard(
    title: String,
    body: String,
    primary: String,
    onPrimary: () -> Unit,
    secondary: String?,
    onSecondary: (() -> Unit)?,
    modifier: Modifier,
) {
    AppCard(modifier = modifier, padding = AppTheme.spacing.lg) {
        AppText(title, style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
        Spacer(Modifier.height(AppTheme.spacing.xs))
        AppText(body, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        Spacer(Modifier.height(AppTheme.spacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            if (secondary != null && onSecondary != null) {
                AppButton(secondary, onSecondary, style = AppButtonStyle.Secondary, fillMaxWidth = false, size = AppButtonSize.Medium)
            }
            AppButton(primary, onPrimary, style = AppButtonStyle.Primary, fillMaxWidth = false, size = AppButtonSize.Medium)
        }
    }
}

/** D-103: once, on the first open after the reverse trial ends. The free path is as visible as Pro. */
@Composable
private fun TrialExpirySheet(used: List<Feature>, onSeePlans: () -> Unit, onContinueFree: () -> Unit) {
    AppSheet(
        onDismiss = onContinueFree,
        title = stringResource(R.string.trial_expired_title),
        subtitle = stringResource(if (used.isEmpty()) R.string.trial_expired_generic else R.string.trial_expired_body),
        glyph = PillGlyph.Crown,
        accent = AppTheme.colors.pro,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.trial_keep_pro),
                onPrimary = onSeePlans,
                primaryStyle = AppButtonStyle.Pro,
                secondary = stringResource(R.string.trial_continue_free),
                onSecondary = onContinueFree,
            )
        },
    ) {
        if (used.isNotEmpty()) AppCheckList(items = used.map { it.headline().removeSuffix(" are Pro").removeSuffix(" is Pro") })
    }
}

/** D-130: the 24 h try of one feature just ended: offer that feature, with the free path as visible as Pro. */
@Composable
private fun TryEndedSheet(feature: Feature, onKeep: () -> Unit, onContinueFree: () -> Unit) {
    AppSheet(
        onDismiss = onContinueFree,
        title = stringResource(R.string.try_ended_title),
        subtitle = stringResource(R.string.try_ended_body, feature.shortName()),
        glyph = PillGlyph.Crown,
        accent = AppTheme.colors.pro,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.try_ended_keep),
                onPrimary = onKeep,
                primaryStyle = AppButtonStyle.Pro,
                secondary = stringResource(R.string.trial_continue_free),
                onSecondary = onContinueFree,
            )
        },
    ) {
        AppCheckList(items = listOf(feature.shortName()))
    }
}

private fun Feature.shortName(): String = headline().removeSuffix(" are Pro").removeSuffix(" is Pro")
