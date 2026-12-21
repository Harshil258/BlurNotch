package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.analytics.AnalyticsEventNames
import com.blur.notch.notificationbar.data.analytics.AnalyticsParamNames
import com.blur.notch.notificationbar.data.analytics.AnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.model.ActionAppShortcut
import com.blur.notch.notificationbar.data.model.ActionCustomShortcut
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.model.defaultActionSystemTiles
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppPageIndicator
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import androidx.compose.ui.draw.alpha
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.navigation.LocalIsKeptWarmBehindChild
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class SlideFeature(
    val glyph: PillGlyph,
    val title: String,
    val description: String
)

private data class OnboardingSlide(
    val eyebrow: String,
    val stepName: String,
    val badgeColor: Color,
    val title: String,
    val subtitle: String,
    val compactState: IslandDemoState,
    val expandedState: IslandDemoState,
    val expandedHeight: Dp,
    val features: List<SlideFeature>
)

@Composable
private fun OnboardingHeroStage(
    modifier: Modifier = Modifier,
    targetHeight: Dp,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AppStage(
            targetHeight = targetHeight,
            modifier = Modifier
                .widthIn(max = 390.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleExpand
                ),
            content = content
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PillIcon(
                glyph = if (isExpanded) PillGlyph.Reset else PillGlyph.Expand,
                tint = AppTheme.colors.textTertiary,
                size = AppTheme.size.chevron
            )
            AppText(
                text = if (isExpanded) stringResource(R.string.onb_tap_collapse) else stringResource(R.string.onb_tap_expand),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textTertiary
            )
        }
    }
}

@Composable
private fun SlideFeatureChips(
    features: List<SlideFeature>,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
        features.forEach { feature ->
            AppCard(modifier = Modifier.weight(1f), padding = AppTheme.spacing.md) {
                AppGlyphBadge(glyph = feature.glyph)
                Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                AppText(
                    text = feature.title,
                    style = AppTheme.typography.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(
                    text = feature.description,
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit = {},
    onSkip: () -> Unit = {},
    analyticsTracker: AnalyticsTracker = FirebaseAnalyticsTracker(LocalContext.current)
) {
    val colors = AppTheme.colors
    val slides = run { // ponytail: was remember(colors); stringResource needs composable scope, list is cheap
        listOf(
            OnboardingSlide(
                eyebrow = stringResource(R.string.onb_eyebrow_alerts),
                stepName = "✦ SMART ALERTS",
                badgeColor = colors.accent,
                title = stringResource(R.string.onb_s1_title),
                subtitle = stringResource(R.string.onb_s1_subtitle),
                compactState = IslandDemoState.NotificationCompact,
                expandedState = IslandDemoState.NotificationExpanded,
                expandedHeight = 156.dp,
                features = listOf(
                    SlideFeature(PillGlyph.Bell, stringResource(R.string.onb_feat_heads_up_title), stringResource(R.string.onb_feat_heads_up_desc)),
                    SlideFeature(PillGlyph.Lock, stringResource(R.string.onb_feat_privacy_title), stringResource(R.string.onb_feat_privacy_desc)),
                    SlideFeature(PillGlyph.Chat, stringResource(R.string.onb_feat_quick_actions_title), stringResource(R.string.onb_feat_quick_actions_desc))
                )
            ),
            OnboardingSlide(
                eyebrow = stringResource(R.string.onb_eyebrow_media),
                stepName = "✦ LIVE MEDIA",
                badgeColor = colors.accent,
                title = stringResource(R.string.onb_s2_title),
                subtitle = stringResource(R.string.onb_s2_subtitle),
                compactState = IslandDemoState.MusicCompact,
                expandedState = IslandDemoState.MusicExpanded,
                expandedHeight = 238.dp,
                features = listOf(
                    SlideFeature(PillGlyph.Music, stringResource(R.string.onb_feat_all_audio_title), stringResource(R.string.onb_feat_all_audio_desc)),
                    SlideFeature(PillGlyph.Waveform, stringResource(R.string.onb_feat_waveform_title), stringResource(R.string.onb_feat_waveform_desc)),
                    SlideFeature(PillGlyph.Satellite, stringResource(R.string.onb_feat_companion_title), stringResource(R.string.onb_feat_companion_desc))
                )
            ),
            OnboardingSlide(
                eyebrow = stringResource(R.string.onb_eyebrow_controls),
                stepName = "✦ QUICK CONTROLS",
                badgeColor = colors.accent,
                title = stringResource(R.string.onb_s3_title),
                subtitle = stringResource(R.string.onb_s3_subtitle),
                compactState = IslandDemoState.Minimal,
                expandedState = IslandDemoState.ActionControlExpanded,
                expandedHeight = 244.dp,
                features = listOf(
                    SlideFeature(PillGlyph.Torch, stringResource(R.string.onb_feat_utilities_title), stringResource(R.string.onb_feat_utilities_desc)),
                    SlideFeature(PillGlyph.Controls, stringResource(R.string.onb_feat_sliders_title), stringResource(R.string.onb_feat_sliders_desc)),
                    SlideFeature(PillGlyph.Shortcut, stringResource(R.string.onb_feat_launcher_title), stringResource(R.string.onb_feat_launcher_desc))
                )
            )
        )
    }

    // Realistic demonstration models
    val sampleMessage = stringResource(R.string.w4h_onb_sample_message)
    val flashlightLabel = stringResource(R.string.live_fixture_flashlight)
    val lockScreenLabel = stringResource(R.string.live_fixture_lock_screen)
    val sampleNotifications = remember {
        listOf(
            NotificationInfo(
                id = "onboarding_notif",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                title = "Sarah Jenkins",
                text = sampleMessage,
                isPriority = true,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    val sampleTrack = remember {
        MusicTrack(
            title = "Heat Waves",
            artist = "Glass Animals",
            durationMs = 238_000L,
            positionMs = 68_000L
        )
    }

    val sampleCustomActions = remember {
        listOf(
            ActionCustomShortcut(actionId = "torch", label = flashlightLabel, iconKey = "torch", order = 0),
            ActionCustomShortcut(actionId = "lock", label = lockScreenLabel, iconKey = "lock", order = 1)
        )
    }

    val sampleApps = remember {
        listOf(
            ActionAppShortcut(packageName = "com.whatsapp", appName = "WhatsApp", order = 0),
            ActionAppShortcut(packageName = "com.spotify.music", appName = "Spotify", order = 1),
            ActionAppShortcut(packageName = "com.google.android.apps.maps", appName = "Maps", order = 2)
        )
    }

    // Per-slide expansion state: default to expanded for impressive presentation
    val expandedStates = remember {
        mutableStateMapOf(
            0 to true,
            1 to true,
            2 to true
        )
    }

    val pagerState = rememberPagerState(initialPage = 0) { slides.size }
    val coroutineScope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == slides.lastIndex

    BackHandler(enabled = !LocalIsKeptWarmBehindChild.current && pagerState.currentPage > 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1)
        }
    }

    LaunchedEffect(Unit) {
        analyticsTracker.logEvent(AnalyticsEventNames.ONBOARDING_STARTED)
    }

    LaunchedEffect(pagerState.currentPage) {
        analyticsTracker.logEvent(
            AnalyticsEventNames.ONBOARDING_STEP_VIEWED,
            mapOf(
                AnalyticsParamNames.STEP_INDEX to pagerState.currentPage,
                AnalyticsParamNames.STEP_NAME to slides[pagerState.currentPage].stepName
            )
        )
    }

    AppScreen(
        scrollable = false,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AppTheme.spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 10.dp)
                            .clip(CircleShape)
                            .background(AppTheme.colors.textPrimary)
                    )
                    AppText(
                        text = "Blur Notch",
                        style = AppTheme.typography.body,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.colors.textPrimary
                    )
                }
                AppTextButton(
                    text = stringResource(R.string.onb_skip),
                    color = AppTheme.colors.textSecondary,
                    enabled = !isLast,
                    modifier = Modifier.alpha(if (isLast) 0f else 1f),
                    onClick = {
                        analyticsTracker.logEvent(
                            AnalyticsEventNames.ONBOARDING_COMPLETED,
                            mapOf("skipped" to true, AnalyticsParamNames.STEP_INDEX to pagerState.currentPage)
                        )
                        onSkip()
                    }
                )
            }
        },
        bottomAction = {
            AppPageIndicator(
                count = slides.size,
                selectedIndex = pagerState.currentPage,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                onSelect = { index -> coroutineScope.launch { pagerState.animateScrollToPage(index) } }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = pagerState.currentPage > 0) {
                    AppIconButton(
                        glyph = PillGlyph.ChevronLeft,
                        onClick = { coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        contentDescription = stringResource(R.string.onb_previous_step)
                    )
                }
                AppButton(
                    modifier = Modifier.weight(1f),
                    text = if (isLast) stringResource(R.string.onb_get_started) else stringResource(R.string.onb_continue),
                    style = AppButtonStyle.Primary,
                    onClick = {
                        analyticsTracker.logEvent(
                            AnalyticsEventNames.ONBOARDING_STEP_COMPLETED,
                            mapOf(
                                AnalyticsParamNames.STEP_INDEX to pagerState.currentPage,
                                AnalyticsParamNames.STEP_NAME to slides[pagerState.currentPage].stepName
                            )
                        )
                        if (isLast) {
                            analyticsTracker.logEvent(
                                AnalyticsEventNames.ONBOARDING_COMPLETED,
                                mapOf("skipped" to false, AnalyticsParamNames.STEP_INDEX to pagerState.currentPage)
                            )
                            onComplete()
                        } else {
                            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    }
                )
            }
        }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = true
        ) { page ->
            val slide = slides[page]
            val isExpanded = expandedStates[page] ?: true
            val activeState = if (isExpanded) slide.expandedState else slide.compactState
            val targetHeight = if (isExpanded) slide.expandedHeight else 116.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md, Alignment.CenterVertically)
            ) {
                OnboardingHeroStage(
                    targetHeight = targetHeight,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedStates[page] = !isExpanded
                    }
                ) {
                    when (page) {
                        0 -> BlurNotchPill(
                            state = activeState,
                            notifications = sampleNotifications,
                            notificationActiveIndex = 0,
                            unseenNotificationCount = 1,
                            onTap = { expandedStates[page] = !isExpanded }
                        )
                        1 -> BlurNotchPill(
                            state = activeState,
                            musicTrack = sampleTrack,
                            musicIsPlaying = true,
                            onTap = { expandedStates[page] = !isExpanded }
                        )
                        2 -> BlurNotchPill(
                            state = activeState,
                            actionSystemTiles = defaultActionSystemTiles,
                            actionApps = sampleApps,
                            actionCustomActions = sampleCustomActions,
                            brightnessLevel = 0.75f,
                            mediaVolumeLevel = 0.6f,
                            onTap = { expandedStates[page] = !isExpanded }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                AppStatusPill(text = slide.eyebrow, color = slide.badgeColor, showDot = false)

                AppText(
                    text = slide.title,
                    style = AppTheme.typography.h1,
                    color = AppTheme.colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                AppText(
                    text = slide.subtitle,
                    style = AppTheme.typography.body,
                    color = AppTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.md)
                )

                SlideFeatureChips(features = slide.features)
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Onboarding Screen · Light", showBackground = true, widthDp = 393, heightDp = 852)
@androidx.compose.ui.tooling.preview.Preview(name = "Onboarding Screen · Dark", showBackground = true, backgroundColor = 0xFF0B0F19, widthDp = 393, heightDp = 852)
@Composable
private fun OnboardingScreenPreview() {
    AppTheme {
        OnboardingScreen()
    }
}
