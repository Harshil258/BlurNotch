package com.blur.notch.notificationbar.ui.dialogs

import android.app.Activity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.blur.notch.notificationbar.data.premium.AdConsentPolicy
import com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime
import com.blur.notch.notificationbar.data.premium.AdConsentStatus
import com.blur.notch.notificationbar.data.premium.RewardedPassPolicy
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.AdFormat
import com.blur.notch.notificationbar.data.premium.AdFreePolicy
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import androidx.compose.runtime.DisposableEffect
import com.blur.notch.notificationbar.data.premium.MobileAdsRewardedPassGateway
import com.blur.notch.notificationbar.data.premium.RewardedAdConfiguration
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import com.blur.notch.notificationbar.ui.motion.AppMotion
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppHeroArt
import com.blur.notch.notificationbar.ui.kit.AppHeroText
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.ui.motion.rememberBreathing
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.Tone
import com.blur.notch.notificationbar.ui.theme.proGradient
import kotlinx.coroutines.delay

@Composable
fun AdRewardDialog(
    onDismiss: () -> Unit,
    onNavigateToPremium: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val entitlementManager = remember { EntitlementManager.getInstance(context) }
    val rewardedManager = entitlementManager.rewardedAccessManager

    val isDebugBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val releaseProvider = remember(isDebugBuild) {
        AppReleaseRuntimeConfig.provider(context, isDebugBuild)
    }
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
    val rewardedGateway = remember(rewardedConfiguration) {
        MobileAdsRewardedPassGateway(context, rewardedConfiguration)
    }
    LaunchedEffect(releaseConfig.adsEnabled) {
        if (releaseConfig.adsEnabled) activity?.let(consentGateway::request)
    }

    val snapshot by rewardedManager.rewardedSnapshotFlow.collectAsState(
        initial = com.blur.notch.notificationbar.data.premium.RewardedAccessSnapshot()
    )

    DisposableEffect(rewardedGateway) { onDispose { rewardedGateway.close() } }
    // Every opener routes through here, so paid users never see a rewarded offer (D-61).
    val entitlement by entitlementManager.entitlement.collectAsState()
    if (!AdFreePolicy.showsRewardedEntryPoints(entitlement)) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    LaunchedEffect(Unit) { AdAnalytics.rewardOfferViewed(AdFormat.REWARDED, AdPlacements.REWARDED_PASS) }

    var isAdLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRewardCelebration by remember { mutableStateOf(false) }
    var cooldownSeconds by remember { mutableIntStateOf(0) }

    // Cooldown countdown loop
    LaunchedEffect(snapshot.cooldownRemainingSeconds) {
        cooldownSeconds = snapshot.cooldownRemainingSeconds
        while (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds--
        }
    }

    // Auto-dismiss celebration after 4 seconds
    LaunchedEffect(showRewardCelebration) {
        if (showRewardCelebration) {
            delay(4000L)
            showRewardCelebration = false
        }
    }

    val passLabel = RewardedPassPolicy.durationLabel(rewardedConfiguration.passHours)
    val canWatch = cooldownSeconds <= 0 && !isAdLoading &&
        rewardedConfiguration.enabled && canRequestAds && activity != null

    AppDialog(
        onDismiss = onDismiss,
        title = if (showRewardCelebration) stringResource(R.string.w4m_adreward_title_unlocked, passLabel) else stringResource(R.string.w4m_adreward_title_get, passLabel),
        glow = AppTheme.colors.pro,
        hero = {
            AppHeroArt(art = R.drawable.art_hero_pro_gem, celebrating = showRewardCelebration)
            AppHeroText(
                pill = if (snapshot.isActive) stringResource(R.string.w4m_adreward_pill_active) else stringResource(R.string.w4m_adreward_pill_free),
                pillDot = snapshot.isActive,
                title = if (showRewardCelebration) stringResource(R.string.w4m_adreward_hero_unlocked, passLabel) else stringResource(R.string.w4m_adreward_title_get, passLabel),
                subtitle = if (showRewardCelebration) stringResource(R.string.w4m_adreward_sub_celebrate)
                else stringResource(R.string.w4m_adreward_sub_offer)
            )
        },
        showClose = true,
        actions = {
            AppDialogActions(
                primary = when {
                    cooldownSeconds > 0 -> stringResource(R.string.w4m_adreward_next_ad, cooldownSeconds)
                    errorMessage != null -> stringResource(R.string.w4m_adreward_try_again)
                    snapshot.isActive -> stringResource(R.string.w4m_adreward_watch_more)
                    else -> stringResource(R.string.w4m_adreward_watch_unlock)
                },
                primaryStyle = AppButtonStyle.Pro,
                primaryGlyph = when {
                    cooldownSeconds > 0 -> PillGlyph.Timer
                    errorMessage != null -> PillGlyph.Undo
                    else -> PillGlyph.Play
                },
                onPrimary = {
                    if (activity == null || !canWatch) return@AppDialogActions
                    errorMessage = null
                    isAdLoading = true
                    rewardedGateway.show(
                        activity = activity,
                        onRewarded = {
                            isAdLoading = false
                            showRewardCelebration = true
                            cooldownSeconds = releaseConfig.rewardedAdCooldownSeconds
                        },
                        onDismissed = { isAdLoading = false },
                        onFailed = { err ->
                            isAdLoading = false
                            errorMessage = err
                        }
                    )
                },
                primaryEnabled = canWatch,
                primaryLoading = isAdLoading,
                secondary = stringResource(R.string.w4m_adreward_without_ads),
                onSecondary = {
                    onDismiss()
                    onNavigateToPremium()
                }
            )
        }
    ) {
        ProBenefits()
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        FreeWeekCard(snapshot)

        val status = when {
            isAdLoading -> stringResource(R.string.w4m_adreward_status_preparing)
            errorMessage != null -> stringResource(R.string.w4m_adreward_status_failed)
            !rewardedConfiguration.enabled -> stringResource(R.string.w4m_adreward_status_unavailable)
            !canRequestAds && consentSnapshot.status == AdConsentStatus.LOADING -> stringResource(R.string.w4m_adreward_status_consent_loading)
            !canRequestAds -> stringResource(R.string.w4m_adreward_status_consent_needed)
            else -> null
        }
        if (status != null) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.md))
            AppText(
                text = status,
                style = AppTheme.typography.bodySmall,
                color = if (errorMessage != null) AppTheme.colors.error else AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        AppText(
            text = stringResource(R.string.w4m_adreward_footer),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ProBenefits() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        listOf(
            PillGlyph.Music to stringResource(R.string.w4m_adreward_benefit_music),
            PillGlyph.Controls to stringResource(R.string.w4m_adreward_benefit_action),
            PillGlyph.Sparkles to stringResource(R.string.w4m_adreward_benefit_style)
        ).forEachIndexed { index, (glyph, label) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .appReveal(index + 1)
                    .clip(RoundedCornerShape(AppTheme.radius.lg))
                    .background(AppTheme.colors.surface)
                    .padding(vertical = AppTheme.spacing.md, horizontal = AppTheme.spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
            ) {
                AppGlyphBadge(glyph = glyph, tone = Tone.Pro)
                AppText(
                    text = label,
                    style = AppTheme.typography.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FreeWeekCard(snapshot: com.blur.notch.notificationbar.data.premium.RewardedAccessSnapshot) {
    val colors = AppTheme.colors
    val days = snapshot.checkmarks
    val unlocked = days.count { it.second }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.radius.card))
            .background(colors.surface)
            .padding(AppTheme.layout.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = stringResource(R.string.w4m_adreward_free_week),
                style = AppTheme.typography.body,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            val left = snapshot.remainingDays
            AppText(
                text = if (left > 0) pluralStringResource(R.plurals.w4m_adreward_days_left, left, left) else stringResource(R.string.w4m_adreward_not_started),
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (left > 0) colors.pro else colors.textTertiary
            )
        }
        if (days.isNotEmpty()) {
            val track = colors.surfaceVariant
            val pro = colors.pro
            val dayGap = AppTheme.spacing.lg
            val lineWidth = AppTheme.stroke.focus
            val reduced = LocalReducedMotion.current
            var revealed by remember { mutableStateOf(reduced) }
            LaunchedEffect(Unit) {
                delay(AppMotion.DurationFast.toLong())
                revealed = true
            }
            // Days fill one after another; the connector into a day draws just before its dot lands.
            val fillProgress by animateFloatAsState(
                targetValue = if (revealed) unlocked.toFloat() else 0f,
                animationSpec = tween(durationMillis = 160 * unlocked.coerceAtLeast(1), easing = LinearEasing),
                label = "free_week_fill"
            )
            val pulse by rememberBreathing(min = 0.3f, max = 1f, durationMillis = 1100)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val segment = size.width / days.size
                        val y = size.height / 2f
                        val gap = dayGap.toPx()
                        val stroke = lineWidth.toPx()
                        for (i in 0 until days.size - 1) {
                            val start = Offset(segment * (i + 0.5f) + gap, y)
                            val end = Offset(segment * (i + 1.5f) - gap, y)
                            drawLine(track, start, end, strokeWidth = stroke, cap = StrokeCap.Round)
                            val f = (fillProgress - i - 0.5f).coerceIn(0f, 0.5f) * 2f
                            if (days[i + 1].second && f > 0f) {
                                drawLine(pro, start, Offset(start.x + (end.x - start.x) * f, y), strokeWidth = stroke, cap = StrokeCap.Round)
                            }
                        }
                    }
            ) {
                days.forEachIndexed { index, (_, isUnlocked) ->
                    val isNext = !isUnlocked && index == unlocked
                    val filled = isUnlocked && fillProgress > index
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled || !isUnlocked) 1f else 0.86f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
                        label = "free_week_dot"
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(AppTheme.size.dayDot)
                                .graphicsLayer { scaleX = dotScale; scaleY = dotScale }
                                .clip(CircleShape)
                                .background(
                                    when {
                                        filled -> pro
                                        isNext -> pro.copy(alpha = 0.14f)
                                        else -> track
                                    }
                                )
                                .border(AppTheme.stroke.focus, if (isNext) pro.copy(alpha = pulse) else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (filled) {
                                PillIcon(glyph = PillGlyph.Check, tint = colors.onAccent, size = AppTheme.size.iconSmall)
                            } else {
                                AppText(
                                    text = "${index + 1}",
                                    style = AppTheme.typography.caption,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isNext) pro else colors.textTertiary
                                )
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                days.forEachIndexed { index, (label, isUnlocked) ->
                    AppText(
                        text = if (index == 0) stringResource(R.string.w4m_trial_today) else label,
                        style = AppTheme.typography.badge,
                        color = if (isUnlocked || index == 0) colors.textPrimary else colors.textTertiary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (snapshot.isActive && snapshot.expiresAtMillis > 0L) {
            val expiry = remember(snapshot.expiresAtMillis) {
                SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(snapshot.expiresAtMillis))
            }
            val stacked = if (snapshot.extraDaysStacked > 0) stringResource(R.string.w4m_adreward_stacked, snapshot.extraDaysStacked) else ""
            AppText(
                text = stringResource(R.string.w4m_adreward_pro_until, expiry, stacked),
                style = AppTheme.typography.caption,
                color = colors.textSecondary
            )
        }
    }
}

