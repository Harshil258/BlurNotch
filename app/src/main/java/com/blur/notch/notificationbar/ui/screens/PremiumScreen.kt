package com.blur.notch.notificationbar.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.produceState
import com.blur.notch.notificationbar.ui.kit.PillFontStatusBar
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.premium.AdAccessPolicy
import java.time.LocalDate
import com.blur.notch.notificationbar.data.premium.AdConsentPolicy
import com.blur.notch.notificationbar.data.premium.AdFormat
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.AdRuntime
import com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.EntitlementSource
import com.blur.notch.notificationbar.data.premium.FormattedPlanDetails
import com.blur.notch.notificationbar.data.premium.MobileAdsRewardedInterstitialGateway
import com.blur.notch.notificationbar.data.premium.PaywallPlans
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.data.premium.PaywallPricing
import com.blur.notch.notificationbar.data.premium.PlanPricing
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.premium.PremiumAccessResult
import com.blur.notch.notificationbar.data.premium.UpsellStore
import com.blur.notch.notificationbar.data.premium.RewardedAdConfiguration
import com.blur.notch.notificationbar.data.premium.RewardedInterstitialConfiguration
import com.blur.notch.notificationbar.data.premium.RewardedPassPolicy
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.dialogs.AdRewardDialog
import com.blur.notch.notificationbar.ui.dialogs.ExitOfferDialog
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.appGlass
import com.blur.notch.notificationbar.ui.kit.appGlassSource
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.border
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppFreeVsProComparisonCard
import com.blur.notch.notificationbar.ui.kit.AppPlanSelectorRow
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSubscriptionDisclosures
import com.blur.notch.notificationbar.ui.kit.ProBenefits
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.navigation.LocalIsKeptWarmBehindChild
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.DarkColorTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private val TouchTarget = 48.dp
private val TopBarHeight = 56.dp

private val HeroStates = listOf(
    IslandDemoState.MusicExpanded to "Music",
    IslandDemoState.CallExpanded to "Incoming call",
    IslandDemoState.ChargingExpanded to "Charging",
    IslandDemoState.TimerExpanded to "Timer",
    IslandDemoState.NotificationExpanded to "Notification"
)


@Composable
fun PremiumScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val billingGateway = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val isDebugBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val releaseProvider = remember(isDebugBuild) { AppReleaseRuntimeConfig.provider(context, isDebugBuild) }
    val releaseConfig by releaseProvider.config.collectAsState()
    val consentGateway = remember(isDebugBuild) {
        AppAdConsentRuntime.gateway(
            context = context,
            debugGeography = if (isDebugBuild) {
                com.google.android.ump.ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA
            } else null
        )
    }
    val consentSnapshot by consentGateway.state.collectAsState()
    val canRequestAds = AdConsentPolicy.canRequestAds(consentSnapshot)
    val rewardedConfiguration = remember(releaseConfig, canRequestAds) {
        RewardedAdConfiguration.fromReleaseConfig(releaseConfig, canRequestAds)
    }

    val entitlementManager = remember { EntitlementManager.getInstance(context) }
    val entitlement by entitlementManager.entitlement.collectAsState()
    val isPaidPro = entitlement.isActive && entitlement.source in setOf(
        EntitlementSource.WEEKLY,
        EntitlementSource.MONTHLY,
        EntitlementSource.YEARLY,
        EntitlementSource.LIFETIME
    )
    val billingStatus by billingGateway.status.collectAsState(initial = null)
    val livePlans by billingGateway.plans.collectAsState()
    val reduceMotion = LocalReducedMotion.current

    val visiblePlans = remember(livePlans, releaseConfig) { PaywallPlans.visible(livePlans, releaseConfig) }
    val pricing = remember(visiblePlans) { visiblePlans.associate { it.id to PaywallPricing.of(it) } }
    val unavailablePlans by billingGateway.unavailablePlans.collectAsState()
    val billingReady = pricing.values.any { it != null }
    val primaryPlans = visiblePlans.filter { it.id in PaywallPlans.primaryIds }
    val morePlans = visiblePlans.filterNot { it.id in PaywallPlans.primaryIds }

    var selectedPlanId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var showRewardDialog by remember { mutableStateOf(false) }
    var showExitOfferDialog by remember { mutableStateOf(false) }
    var showLifetimeNotice by remember { mutableStateOf(false) }
    var showMorePlans by remember { mutableStateOf(false) }
    var showCompare by remember { mutableStateOf(false) }
    var celebrate by remember { mutableStateOf(false) }
    var purchaseStarted by remember { mutableStateOf(false) }
    val selectedPlan = visiblePlans.firstOrNull { it.id == selectedPlanId } ?: PaywallPlans.defaultSelection(visiblePlans, releaseConfig.paywallDefaultPlan)
    val selectedPricing = selectedPlan?.let { pricing[it.id] }

    val upsellStore = remember { UpsellStore(context) }
    // The exit offer shows at most once per 7 days (D-104).
    var exitOfferDue by remember { mutableStateOf(upsellStore.exitOfferDue()) }

    fun handleBack() {
        if (!isPaidPro && exitOfferDue && !showExitOfferDialog) {
            exitOfferDue = false
            upsellStore.markExitOfferShown()
            showExitOfferDialog = true
        } else {
            onBack()
        }
    }

    fun restore() {
        billingGateway.clearStatus()
        message = when (val result = billingGateway.restorePurchases()) {
            is PremiumAccessResult.Unavailable -> result.message
            is PremiumAccessResult.Started -> result.message
        }
    }

    val keptWarm = LocalIsKeptWarmBehindChild.current
    // Only claims back when the exit offer would show, so a paid user gets the predictive back gesture.
    BackHandler(enabled = !keptWarm && !isPaidPro && exitOfferDue && !showExitOfferDialog && !celebrate) { handleBack() }

    com.blur.notch.notificationbar.ui.dialogs.HideIslandWhileVisible()
    LaunchedEffect(releaseConfig.adsEnabled) {
        if (releaseConfig.adsEnabled) activity?.let(consentGateway::request)
    }
    LaunchedEffect(releaseConfig.weeklyPlanId, releaseConfig.monthlyPlanId, releaseConfig.yearlyPlanId, releaseConfig.lifetimePlanId) {
        billingGateway.refreshPrices()
    }
    LaunchedEffect(Unit) { billingGateway.trackPaywallViewed("premium_screen") }
    LaunchedEffect(selectedPlan?.id) { selectedPlan?.let(billingGateway::trackPlanSelected) }
    LaunchedEffect(isPaidPro) {
        // Only a purchase started here celebrates; a late entitlement load must not.
        if (isPaidPro && purchaseStarted) celebrate = true
        purchaseStarted = false
    }

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val heroHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.38f).coerceIn(240.dp, 380.dp)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val collapseAtPx = with(density) { (heroHeight - statusTop - TopBarHeight).toPx() }
    val heroCollapsed by remember(collapseAtPx) { derivedStateOf { scrollState.value > collapseAtPx } }

    val window = activity?.window
    val view = LocalView.current
    if (window != null && !keptWarm) {
        val darkIcons = heroCollapsed && !AppTheme.isDark
        DisposableEffect(window) {
            val controller = WindowCompat.getInsetsController(window, view)
            val previous = controller.isAppearanceLightStatusBars
            onDispose { controller.isAppearanceLightStatusBars = previous }
        }
        LaunchedEffect(darkIcons) {
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
        }
    }

    Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) {
        val purchaseHaze = dev.chrisbanes.haze.rememberHazeState()
        var purchaseBarHeight by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .appGlassSource(purchaseHaze)
                    .verticalScroll(scrollState)
                    .padding(bottom = with(androidx.compose.ui.platform.LocalDensity.current) { purchaseBarHeight.toDp() })
            ) {
                PaywallHero(height = heroHeight, contentTop = statusTop + TopBarHeight, reduceMotion = reduceMotion)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = AppTheme.layout.screenGutter),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
                ) {
                    Spacer(Modifier.height(AppTheme.spacing.xs))
                    Headline(
                        isPaidPro = isPaidPro,
                        chip = when {
                            isPaidPro -> null
                            entitlement.isTrial && entitlement.remainingDays > 0 ->
                                "Trial · ${daysLabel(entitlement.remainingDays)} left"
                            entitlement.isRewarded && entitlement.remainingDays > 0 ->
                                "Free pass · ${daysLabel(entitlement.remainingDays)} left"
                            else -> null
                        }
                    )
                    BenefitList()
                    SocialProofRow(releaseConfig)
                    TrustSection(releaseConfig)

                    if (isPaidPro) {
                        if (!billingReady && billingStatus != null && entitlement.source != EntitlementSource.LIFETIME) {
                            OfflineGraceNote(days = entitlement.remainingDays)
                        }
                        AppButton(
                            text = "Manage in Google Play",
                            glyph = PillGlyph.Settings,
                            style = AppButtonStyle.Secondary,
                            onClick = { billingGateway.openManageSubscription(context) }
                        )
                        val lifetimePlan = visiblePlans.firstOrNull { it.id == PaywallPlans.LIFETIME }
                        if (lifetimePlan != null && PaywallPlans.lifetimeUpgradeOffered(entitlement.source, pricing[lifetimePlan.id] != null)) {
                            AppButton(
                                text = stringResource(R.string.lifetime_switch_cta, lifetimePlan.price),
                                glyph = PillGlyph.Crown,
                                style = AppButtonStyle.Plain,
                                onClick = { showLifetimeNotice = true }
                            )
                        }
                        (billingStatus ?: message)?.let {
                            AppText(it, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                            AppSectionTitle("Choose your plan")
                            primaryPlans.forEach { plan ->
                                PlanCard(
                                    plan = plan,
                                    pricing = pricing,
                                    selected = selectedPlan?.id == plan.id,
                                    onClick = { selectedPlanId = plan.id }
                                )
                            }
                            if (morePlans.isNotEmpty()) {
                                AnimatedVisibility(
                                    visible = showMorePlans || morePlans.any { it.id == selectedPlan?.id },
                                    enter = expandVertically(spring(dampingRatio = 0.9f, stiffness = 380f)) + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                                        morePlans.forEach { plan ->
                                            PlanCard(
                                                plan = plan,
                                                pricing = pricing,
                                                selected = selectedPlan?.id == plan.id,
                                                onClick = { selectedPlanId = plan.id }
                                            )
                                        }
                                    }
                                }
                                ExpandToggle(
                                    label = if (showMorePlans) "Fewer plans" else "More plans",
                                    expanded = showMorePlans,
                                    onClick = {
                                        showMorePlans = !showMorePlans
                                        if (!showMorePlans && morePlans.any { it.id == selectedPlanId }) selectedPlanId = null
                                    },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                            val missing = visiblePlans.filter { it.id in unavailablePlans && pricing[it.id] == null }
                            if (missing.isNotEmpty()) {
                                BillingNotice(
                                    status = "Google Play did not return prices for " + missing.joinToString { it.title } + ".",
                                    onRetry = billingGateway::refreshPrices
                                )
                            } else if (!billingReady) {
                                BillingNotice(status = null, onRetry = billingGateway::refreshPrices)
                            }
                        }
                    }

                    Column {
                        ExpandToggle(
                            label = "Compare Free vs Pro",
                            expanded = showCompare,
                            onClick = { showCompare = !showCompare },
                            modifier = Modifier.fillMaxWidth()
                        )
                        AnimatedVisibility(
                            visible = showCompare,
                            enter = expandVertically(spring(dampingRatio = 0.9f, stiffness = 380f)) + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            AppFreeVsProComparisonCard()
                        }
                    }

                    if (!isPaidPro) TrustRow()
                    AppSubscriptionDisclosures()
                    Spacer(Modifier.height(AppTheme.spacing.lg))
                }
            }

            if (!isPaidPro) {
                PurchaseBar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { purchaseBarHeight = it.height },
                    hazeState = purchaseHaze,
                    disclosure = disclosureFor(selectedPlan, selectedPricing),
                    ctaLabel = if (selectedPlan == null || selectedPricing == null) "Try again"
                        else PaywallPlans.ctaLabel(selectedPlan, selectedPricing),
                    status = (if (billingReady) billingStatus else null) ?: message,
                    onCta = {
                        val plan = selectedPlan
                        if (plan == null || selectedPricing == null) {
                            billingGateway.refreshPrices()
                        } else {
                            billingGateway.clearStatus()
                            message = when (val result = billingGateway.startPurchase(plan.id)) {
                                is PremiumAccessResult.Unavailable -> result.message
                                is PremiumAccessResult.Started -> {
                                    purchaseStarted = true
                                    result.message
                                }
                            }
                        }
                    },
                    extra = {
                        RewardedLink(
                            releaseConfig = releaseConfig,
                            canRequestAds = canRequestAds,
                            rewardedEnabled = rewardedConfiguration.enabled,
                            passHours = rewardedConfiguration.passHours,
                            onOpenRewarded = { showRewardDialog = true },
                            onMessage = { message = it }
                        )
                        LegalLinks(releaseConfig)
                    }
                )
            }
        }

        TopBar(
            collapsed = heroCollapsed,
            onClose = ::handleBack,
            onRestore = ::restore,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (celebrate) {
            PurchaseCelebration(
                planName = entitlement.planDisplayName,
                reduceMotion = reduceMotion,
                onDone = {
                    celebrate = false
                    onBack()
                }
            )
        }
    }

    if (showLifetimeNotice) {
        AppDialog(
            onDismiss = { showLifetimeNotice = false },
            title = stringResource(R.string.lifetime_switch_title),
            subtitle = stringResource(R.string.lifetime_switch_body, entitlement.planDisplayName),
            glyph = PillGlyph.Crown,
            accent = AppTheme.colors.pro,
            actions = {
                AppDialogActions(
                    primary = stringResource(R.string.lifetime_switch_buy),
                    onPrimary = {
                        showLifetimeNotice = false
                        billingGateway.clearStatus()
                        message = when (val result = billingGateway.startPurchase(PaywallPlans.LIFETIME)) {
                            is PremiumAccessResult.Unavailable -> result.message
                            is PremiumAccessResult.Started -> result.message
                        }
                    },
                    secondary = stringResource(R.string.lifetime_switch_keep),
                    onSecondary = { showLifetimeNotice = false }
                )
            }
        )
    }

    if (showExitOfferDialog) {
        ExitOfferDialog(
            passHours = rewardedConfiguration.passHours.takeIf { rewardedConfiguration.enabled },
            yearlySavePercent = PaywallPlans.yearlySavePercent(pricing),
            onDismiss = {
                showExitOfferDialog = false
                onBack()
            },
            onWatchAdFreePass = {
                showExitOfferDialog = false
                showRewardDialog = true
            },
            onSeePlans = { showExitOfferDialog = false }
        )
    }

    if (showRewardDialog) {
        AdRewardDialog(
            onDismiss = { showRewardDialog = false },
            onNavigateToPremium = { showRewardDialog = false }
        )
    }
}

private fun daysLabel(days: Int) = "$days day${if (days == 1) "" else "s"}"

private fun disclosureFor(plan: FormattedPlanDetails?, pricing: PlanPricing?): String =
    PaywallPricing.disclosure(plan?.price.orEmpty(), pricing.takeIf { plan != null }, System.currentTimeMillis())

@Composable
private fun TopBar(collapsed: Boolean, onClose: () -> Unit, onRestore: () -> Unit, modifier: Modifier = Modifier) {
    val barAlpha by animateFloatAsState(if (collapsed) 1f else 0f, tween(AppMotion.DurationMedium), label = "bar_alpha")
    val contentColor by animateColorAsState(
        if (collapsed) AppTheme.colors.textPrimary else AppTheme.colors.onAccent,
        tween(AppMotion.DurationMedium),
        label = "bar_content"
    )
    val barColor = AppTheme.colors.background
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawRect(barColor.copy(alpha = barAlpha)) }
            .statusBarsPadding()
            .height(TopBarHeight)
            .padding(horizontal = AppTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(TouchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClose)
                .semantics { contentDescription = "Close" },
            contentAlignment = Alignment.Center
        ) {
            PillIcon(glyph = PillGlyph.Close, tint = contentColor, size = 20.dp)
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .heightIn(min = TouchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRestore)
                .padding(horizontal = AppTheme.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            AppText("Restore", style = AppTheme.typography.button, color = contentColor)
        }
    }
}

@Composable
private fun PaywallHero(height: Dp, contentTop: Dp, reduceMotion: Boolean) {
    var index by remember { mutableIntStateOf(0) }
    if (!reduceMotion) {
        LaunchedEffect(index) {
            delay(2500)
            index = (index + 1) % HeroStates.size
        }
    }
    val drift: State<Float> = if (reduceMotion) {
        remember { mutableFloatStateOf(0.5f) }
    } else {
        rememberInfiniteTransition(label = "aurora").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
            label = "aurora_drift"
        )
    }
    // The hero is a dark stage in both themes: soft graphite light with a gold glow.
    val cyan = DarkColorTokens.pro
    val violet = DarkColorTokens.textSecondary
    val blue = DarkColorTokens.textSecondary
    val obsidian = DarkColorTokens.background
    val context = LocalContext.current
    val track = remember { previewMusicTrack(context) }
    val light = AppTheme.colors.onAccent
    val heroCorner = AppTheme.radius.xl + AppTheme.radius.md

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(bottomStart = heroCorner, bottomEnd = heroCorner))
            .background(Brush.verticalGradient(listOf(DarkColorTokens.stageTop, DarkColorTokens.stageBottom)))
            .drawBehind {
                val t = drift.value
                fun glow(color: Color, alpha: Float, cx: Float, cy: Float, r: Float) {
                    val center = Offset(size.width * cx, size.height * cy)
                    val radius = size.width * r
                    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center, radius), radius, center)
                }
                glow(violet, 0.45f, 0.15f + 0.3f * t, 0.35f, 0.7f)
                glow(cyan, 0.28f, 0.9f - 0.35f * t, 0.75f, 0.6f)
                glow(blue, 0.25f, 0.5f, 0.15f + 0.2f * t, 0.5f)
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "Island preview: ${HeroStates[index].second}"
            }
    ) {
        PhoneMock(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = contentTop + AppTheme.spacing.xs)
                .fillMaxWidth(0.68f),
            visibleHeight = height - contentTop - AppTheme.spacing.xs,
            wallpaperGlow = drift.value,
            violet = violet,
            cyan = cyan,
            blue = blue,
            obsidian = obsidian
        ) {
            // The pill applies its modifier to an inner row, so centering needs this wrapper.
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = PhoneIslandTop),
                contentAlignment = Alignment.TopCenter
            ) {
                BlurNotchPill(
                    state = HeroStates[index].first,
                    musicTrack = track,
                    musicIsPlaying = true,
                    onTap = { index = (index + 1) % HeroStates.size },
                    mainContentDescription = "Island preview"
                )
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = AppTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
        ) {
            HeroStates.indices.forEach { i ->
                val width by animateDpAsState(if (i == index) 18.dp else 6.dp, tween(AppMotion.DurationMedium), label = "hero_dot")
                Box(
                    Modifier
                        .size(width = width, height = 6.dp)
                        .clip(CircleShape)
                        .background(light.copy(alpha = if (i == index) 0.9f else 0.35f))
                )
            }
        }
    }
}

// Real-phone geometry (393 x 852 pt canvas): island 11 pt below the top edge, screen corner 55 pt.
private val PhoneIslandTop = 11.dp
private const val PhoneAspect = 852f / 393f
private const val ScreenCornerRatio = 55f / 393f
private const val FrameRatio = 0.016f
private const val BezelRatio = 0.03f

/**
 * A titanium phone whose screen is laid out at the device's real width and scaled down as one piece,
 * so the island, status bar and clock keep their true proportions. Fades out toward the hero edge.
 */
@Composable
private fun PhoneMock(
    modifier: Modifier,
    visibleHeight: Dp,
    wallpaperGlow: Float,
    violet: Color,
    cyan: Color,
    blue: Color,
    obsidian: Color,
    island: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val virtualWidth = LocalConfiguration.current.screenWidthDp.dp
    val virtualHeight = virtualWidth * PhoneAspect
    val titanium = listOf(Color(0xFF5B5F68), Color(0xFFC9CDD4), Color(0xFF6E727B), Color(0xFF2A2D33))
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .wrapContentHeight(Alignment.Top, unbounded = true)
            .aspectRatio(1f / PhoneAspect)
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val end = visibleHeight.toPx()
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Black, Color.Transparent),
                        startY = end - 90.dp.toPx(),
                        endY = end
                    ),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                )
            }
    ) {
        val w = maxWidth
        val frame = w * FrameRatio
        val bezel = w * BezelRatio
        val outerCorner = w * ScreenCornerRatio + frame + bezel
        val screenCorner = w * ScreenCornerRatio
        val scale = (w - (frame + bezel) * 2) / virtualWidth
        // Side buttons sit just outside the frame.
        Box(Modifier.fillMaxSize().drawBehind {
            val btn = Brush.horizontalGradient(titanium)
            val bw = frame.toPx() * 1.6f
            fun side(x: Float, top: Float, len: Float) = drawRoundRect(
                btn,
                topLeft = Offset(x, size.height * top),
                size = androidx.compose.ui.geometry.Size(bw, size.height * len),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw)
            )
            side(-bw * 0.7f, 0.14f, 0.045f)
            side(-bw * 0.7f, 0.22f, 0.08f)
            side(-bw * 0.7f, 0.32f, 0.08f)
            side(size.width - bw * 0.3f, 0.25f, 0.12f)
        })
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(outerCorner))
                .background(Brush.linearGradient(titanium))
                .padding(frame)
                .clip(RoundedCornerShape(outerCorner - frame))
                .background(Color.Black)
                .padding(bezel)
                .clip(RoundedCornerShape(screenCorner))
        ) {
            Box(
                Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(
                        androidx.compose.ui.unit.Constraints.fixed(virtualWidth.roundToPx(), virtualHeight.roundToPx())
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.placeWithLayer(0, 0) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                        }
                    }
                }
            ) {
                LockScreen(wallpaperGlow, violet, cyan, blue, obsidian)
                island()
            }
            // Glass sheen across the display.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        0f to Color.White.copy(alpha = 0.10f),
                        0.35f to Color.Transparent,
                        1f to Color.Transparent
                    )
                )
            )
        }
    }
}

@Composable
private fun LockScreen(glow: Float, violet: Color, cyan: Color, blue: Color, obsidian: Color) {
    Box(
        Modifier
            .fillMaxSize()
            .background(obsidian)
            .drawBehind {
                fun blob(color: Color, alpha: Float, cx: Float, cy: Float, r: Float) {
                    val center = Offset(size.width * cx, size.height * cy)
                    val radius = size.width * r
                    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center, radius), radius, center)
                }
                blob(violet, 0.85f, 0.2f + 0.15f * glow, 0.42f, 0.95f)
                blob(blue, 0.7f, 0.85f - 0.1f * glow, 0.62f, 0.9f)
                blob(cyan, 0.45f, 0.55f, 0.95f - 0.08f * glow, 0.8f)
            }
    ) {
        val context = LocalContext.current
        val now by produceState(System.currentTimeMillis()) {
            while (true) {
                value = System.currentTimeMillis()
                delay(60_000L - value % 60_000L)
            }
        }
        val is24h = android.text.format.DateFormat.is24HourFormat(context)
        val time = remember(now, is24h) {
            java.text.SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", java.util.Locale.getDefault()).format(java.util.Date(now))
        }
        val date = remember(now) {
            java.text.SimpleDateFormat("EEEE d MMMM", java.util.Locale.getDefault()).format(java.util.Date(now))
        }
        PillFontStatusBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp, end = 30.dp, top = 17.dp),
            isDarkBackground = true,
            time = time
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 172.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppText(
                text = date,
                style = AppTheme.typography.islandSubtitle.copy(fontSize = 20.sp),
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.85f)
            )
            AppText(
                text = time,
                style = AppTheme.typography.islandTitle.copy(fontSize = 104.sp, lineHeight = 108.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun Headline(isPaidPro: Boolean, chip: String?) {
    Column(
        modifier = Modifier.fillMaxWidth().appReveal(0, slideDp = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
    ) {
        AppText(
            text = if (isPaidPro) "You're Pro" else "Make your notch come alive",
            style = AppTheme.typography.h1,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )
        AppText(
            text = if (isPaidPro) "Pro is unlocked. Thanks for supporting the app." else "Style every island your way with Style Studio.",
            style = AppTheme.typography.body,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
        chip?.let {
            Spacer(Modifier.height(AppTheme.spacing.xs))
            AppText(
                text = it,
                style = AppTheme.typography.caption,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AppTheme.colors.accent.copy(alpha = 0.12f))
                    .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.xs)
            )
        }
    }
}

@Composable
private fun BenefitList() {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
        ProBenefits.forEachIndexed { i, benefit ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .appReveal(i + 1, slideDp = 8.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
            ) {
                AppGlyphBadge(glyph = benefit.glyph, tint = AppTheme.colors.accent, size = 40.dp)
                Column(Modifier.weight(1f)) {
                    AppText(benefit.title, style = AppTheme.typography.body, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
                    AppText(benefit.body, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun TrustSection(config: ReleaseRuntimeConfig) {
    if (!config.trustSectionVisible) return
    val stats = listOf(
        config.trustStat1Value to config.trustStat1Label,
        config.trustStat2Value to config.trustStat2Label,
        config.trustStat3Value to config.trustStat3Label
    ).filter { it.first.isNotBlank() }
    if (stats.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        if (config.trustSectionTitle.isNotBlank()) {
            AppText(config.trustSectionTitle, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
        Row(Modifier.fillMaxWidth()) {
            stats.forEach { (value, label) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AppText(value, style = AppTheme.typography.h3, fontWeight = FontWeight.Bold, color = AppTheme.colors.textPrimary)
                    AppText(label, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun SocialProofRow(config: ReleaseRuntimeConfig) {
    val rating = config.paywallRating.toFloatOrNull()?.takeIf { it in 0f..5f }
    val counts = listOfNotNull(
        config.paywallReviewCount.takeIf { it.isNotBlank() }?.let { "$it reviews" },
        config.paywallUserCount.takeIf { it.isNotBlank() }?.let { "$it users" }
    ).joinToString(" · ")
    if (rating == null && counts.isEmpty()) return
    val gold = AppTheme.colors.pro
    val summary = listOfNotNull(rating?.let { "Rated ${config.paywallRating} out of 5" }, counts.ifEmpty { null }).joinToString(". ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = summary },
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Laurel(gold, mirrored = false)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (rating != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
                    AppText(config.paywallRating, style = AppTheme.typography.h3, fontWeight = FontWeight.Bold, color = AppTheme.colors.textPrimary)
                    Spacer(Modifier.width(AppTheme.spacing.xxs))
                    repeat(5) { i ->
                        PillIcon(
                            glyph = PillGlyph.Star,
                            tint = if (i < rating.roundToInt()) gold else AppTheme.colors.textTertiary.copy(alpha = 0.4f),
                            size = 14.dp
                        )
                    }
                }
            }
            if (counts.isNotEmpty()) AppText(counts, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
        Laurel(gold, mirrored = true)
    }
}

@Composable
private fun Laurel(color: Color, mirrored: Boolean) {
    Canvas(
        Modifier
            .size(width = 22.dp, height = 46.dp)
            .graphicsLayer { scaleX = if (mirrored) -1f else 1f }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 1.05f
        val cy = h / 2f
        val rx = w * 0.75f
        val ry = h * 0.48f
        drawArc(
            color = color,
            startAngle = 115f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2, ry * 2),
            style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
        )
        for (i in 0 until 5) {
            val deg = 128f + i * 25f
            val rad = deg * PI.toFloat() / 180f
            val x = cx + rx * cos(rad)
            val y = cy + ry * sin(rad)
            rotate(deg - 135f, Offset(x, y)) {
                drawOval(color, topLeft = Offset(x - w * 0.42f, y - h * 0.05f), size = Size(w * 0.42f, h * 0.1f))
            }
        }
    }
}

@Composable
private fun PlanCard(
    plan: FormattedPlanDetails,
    pricing: Map<String, PlanPricing?>,
    selected: Boolean,
    onClick: () -> Unit
) {
    val own = pricing[plan.id]
    val trial = own?.let { PaywallPricing.trialLabel(it.trialPeriod) }
    // D-103: the billed total leads; the per-month equivalent is secondary (P2).
    val perMonth = own?.let(PaywallPricing::perMonthLabel)
    AppPlanSelectorRow(
        plan = plan,
        isSelected = selected,
        onClick = onClick,
        priceText = if (own != null) plan.price else "—",
        priceCaption = perMonth,
        detail = when {
            own == null -> plan.note
            trial != null -> "Free for $trial, then ${PaywallPricing.billedLabel(plan.price, own).lowercase()}"
            else -> PaywallPricing.billedLabel(plan.price, own)
        },
        badge = PaywallPlans.badge(plan.id, pricing),
        enabled = own != null
    )
}

@Composable
private fun ExpandToggle(label: String, expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(if (expanded) 270f else 90f, tween(AppMotion.DurationMedium), label = "chevron")
    Row(
        modifier = modifier
            .heightIn(min = TouchTarget)
            .clip(RoundedCornerShape(AppTheme.radius.md))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs, Alignment.CenterHorizontally)
    ) {
        AppText(label, style = AppTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.accent)
        PillIcon(
            glyph = PillGlyph.ChevronRight,
            tint = AppTheme.colors.accent,
            size = 14.dp,
            modifier = Modifier.graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
private fun BillingNotice(status: String?, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.radius.lg))
            .background(AppTheme.colors.warning.copy(alpha = 0.10f))
            .padding(start = AppTheme.spacing.md, top = AppTheme.spacing.sm, bottom = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        PillIcon(glyph = PillGlyph.Info, tint = AppTheme.colors.warning, size = 18.dp)
        Column(Modifier.weight(1f)) {
            AppText(
                text = if (status != null) "Some prices are unavailable" else "Connecting to Google Play…",
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.textPrimary
            )
            AppText(
                text = status ?: "Prices appear as soon as Google Play responds.",
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary
            )
        }
        Box(
            modifier = Modifier
                .heightIn(min = TouchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRetry)
                .padding(horizontal = AppTheme.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            AppText("Retry", style = AppTheme.typography.button, color = AppTheme.colors.accent)
        }
    }
}

@Composable
private fun OfflineGraceNote(days: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.radius.lg))
            .background(AppTheme.colors.warning.copy(alpha = 0.10f))
            .padding(AppTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        PillIcon(glyph = PillGlyph.Info, tint = AppTheme.colors.warning, size = 18.dp)
        AppText(
            text = "Offline · Pro stays active for ${daysLabel(days)}. Reconnect to Google Play to keep it.",
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TrustRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PillIcon(glyph = PillGlyph.Lock, tint = AppTheme.colors.textSecondary, size = 14.dp)
        AppText(
            "Secure checkout with Google Play · Cancel anytime",
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PurchaseBar(
    modifier: Modifier,
    hazeState: dev.chrisbanes.haze.HazeState,
    disclosure: String,
    ctaLabel: String,
    status: String?,
    onCta: () -> Unit,
    extra: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(topStart = AppTheme.radius.xl, topEnd = AppTheme.radius.xl)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .appGlass(shape, hazeState)
            .border(AppTheme.stroke.hairline, AppTheme.colors.glassEdge, shape)
            .navigationBarsPadding()
            .padding(start = AppTheme.layout.screenGutter, end = AppTheme.layout.screenGutter, top = AppTheme.spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        status?.let {
            AppText(it, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary, textAlign = TextAlign.Center)
        }
        AppText(disclosure, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary, textAlign = TextAlign.Center)
        AppButton(style = com.blur.notch.notificationbar.ui.kit.AppButtonStyle.Pro, text = ctaLabel, onClick = onCta, modifier = Modifier.widthIn(max = 600.dp))
        extra()
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit, color: Color = AppTheme.colors.accent) {
    Box(
        modifier = Modifier
            .heightIn(min = TouchTarget)
            .clip(RoundedCornerShape(AppTheme.radius.sm))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        AppText(text, style = AppTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun RewardedLink(
    releaseConfig: ReleaseRuntimeConfig,
    canRequestAds: Boolean,
    rewardedEnabled: Boolean,
    passHours: Int,
    onOpenRewarded: () -> Unit,
    onMessage: (String) -> Unit
) {
    if (rewardedEnabled) {
        TextLink("Watch an ad for ${RewardedPassPolicy.durationLabel(passHours)} of Pro", onOpenRewarded)
        return
    }
    val context = LocalContext.current
    val activity = context as? Activity
    val bonusAccess by AdRuntime.access.collectAsState()
    val bonusConfiguration = remember(releaseConfig, canRequestAds) {
        RewardedInterstitialConfiguration.fromReleaseConfig(releaseConfig, canRequestAds)
    }
    val bonusGateway = remember(bonusConfiguration) { MobileAdsRewardedInterstitialGateway(context, bonusConfiguration) }
    DisposableEffect(bonusGateway) { onDispose { bonusGateway.close() } }
    var showBonusIntro by remember { mutableStateOf(false) }
    if (!bonusConfiguration.enabled || !AdAccessPolicy.allows(AdFormat.REWARDED_INTERSTITIAL, bonusAccess)) return
    TextLink("Watch an ad for 1 free day", { showBonusIntro = true })
    if (showBonusIntro) {
        LaunchedEffect(Unit) {
            AdAnalytics.rewardOfferViewed(AdFormat.REWARDED_INTERSTITIAL, AdPlacements.REWARDED_INTERSTITIAL_BONUS)
        }
        AppDialog(
            onDismiss = { showBonusIntro = false },
            title = "One extra Pro day",
            subtitle = "Watch one short ad to add a day of Pro. Closing it early doesn't add the day.",
            glyph = PillGlyph.Play,
            accent = AppTheme.colors.pro,
            actions = {
                AppDialogActions(
                    primary = "Watch ad",
                    onPrimary = {
                        showBonusIntro = false
                        val host = activity ?: return@AppDialogActions
                        bonusGateway.show(host, onReward = { onMessage("One extra Pro day added.") }, onFinished = {})
                    },
                    secondary = "Not now",
                    onSecondary = { showBonusIntro = false }
                )
            }
        )
    }
}

@Composable
internal fun LegalLinks(config: ReleaseRuntimeConfig) {
    if (config.termsUrl.isBlank() && config.privacyUrl.isBlank()) {
        Spacer(Modifier.height(AppTheme.spacing.sm))
        return
    }
    val context = LocalContext.current
    fun open(url: String) {
        com.blur.notch.notificationbar.ui.platform.openExternalUrl(context, url)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (config.termsUrl.isNotBlank()) TextLink("Terms", { open(config.termsUrl) }, AppTheme.colors.textTertiary)
        if (config.termsUrl.isNotBlank() && config.privacyUrl.isNotBlank()) {
            AppText("·", style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary)
        }
        if (config.privacyUrl.isNotBlank()) TextLink("Privacy", { open(config.privacyUrl) }, AppTheme.colors.textTertiary)
    }
}

@Composable
private fun PurchaseCelebration(planName: String, reduceMotion: Boolean, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 300f)) }
    val shape = RoundedCornerShape(AppTheme.radius.xl + AppTheme.radius.sm)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = AppTheme.layout.screenGutter)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val v = appear.value
                    scaleX = 0.9f + 0.1f * v
                    scaleY = 0.9f + 0.1f * v
                    alpha = v.coerceIn(0f, 1f)
                }
                .shadow(AppTheme.elevation.dialog, shape)
                .clip(shape)
                .background(AppTheme.colors.surfaceElevated)
                .padding(AppTheme.spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.pro.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Crown, tint = AppTheme.colors.pro, size = 30.dp)
            }
            AppText("You're Pro", style = AppTheme.typography.h1, fontWeight = FontWeight.Bold, color = AppTheme.colors.textPrimary, textAlign = TextAlign.Center)
            AppText(
                "$planName is active. Style Studio, Pro presets and bigger Quick Controls are yours.",
                style = AppTheme.typography.body,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )
            AppButton(style = com.blur.notch.notificationbar.ui.kit.AppButtonStyle.Pro, text = "Start customizing", onClick = onDone, glyph = null)
        }
        if (!reduceMotion) ConfettiBurst(Modifier.matchParentSize())
    }
}

private class ConfettiPiece(val angle: Float, val speed: Float, val spin: Float, val colorIndex: Int, val widthDp: Float, val heightDp: Float)

@Composable
private fun ConfettiBurst(modifier: Modifier) {
    val palette = listOf(
        AppTheme.colors.accent,
        AppTheme.colors.accent,
        AppTheme.colors.accent,
        AppTheme.colors.pro,
        AppTheme.colors.success
    )
    val pieces = remember {
        val random = Random(7)
        List(90) {
            ConfettiPiece(
                angle = (-PI / 2 + (random.nextFloat() - 0.5f) * PI * 1.5).toFloat(),
                speed = 0.45f + random.nextFloat() * 0.75f,
                spin = random.nextFloat() * 2f - 1f,
                colorIndex = random.nextInt(5),
                widthDp = 5f + random.nextFloat() * 5f,
                heightDp = 8f + random.nextFloat() * 6f
            )
        }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2400, easing = LinearEasing)) }
    Canvas(modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val origin = Offset(size.width / 2f, size.height * 0.4f)
        val reach = size.minDimension * 0.8f
        pieces.forEach { p ->
            val x = origin.x + cos(p.angle) * p.speed * reach * t
            val y = origin.y + sin(p.angle) * p.speed * reach * t + size.height * 0.8f * t * t
            val w = p.widthDp.dp.toPx()
            val h = p.heightDp.dp.toPx()
            rotate(p.spin * 720f * t, Offset(x, y)) {
                drawRect(palette[p.colorIndex].copy(alpha = 1f - t), Offset(x - w / 2f, y - h / 2f), Size(w, h))
            }
        }
    }
}
