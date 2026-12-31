package com.blur.notch.notificationbar.data.release

import android.content.Context
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Safe app-owned defaults for release-controlled switches. A remote provider
 * can replace this snapshot without leaking network/config concerns into UI.
 */
data class ReleaseRuntimeConfig(
    val adsEnabled: Boolean = false,
    val ratingEnabled: Boolean = true,
    val updateEnabled: Boolean = false,
    val latestVersionCode: Int = 0,
    val minimumVersionCode: Int = 0,
    val updateNotes: String = "",
    val updateUrl: String = "",
    val updateCheckIntervalHours: Int = 24,
    // D-142 (M-16): the all-Pro rewarded pass is retired; per-feature 24 h tries replace it. Kept only so
    // the Settings row compiles until it is removed; no remote key can turn it back on.
    val rewardedPassEnabled: Boolean = false,
    val analyticsEnabled: Boolean = false,
    val analyticsEndpoint: String = "",
    val rewardedPassHours: Int = 24,
    val mobileAdsAppId: String = "",
    val bannerAdUnitId: String = "",
    val nativeAdUnitId: String = "",
    val interstitialAdUnitId: String = "",
    val appOpenAdUnitId: String = "",
    val rewardedAdUnitId: String = "",
    val rewardedInterstitialAdUnitId: String = "",
    // D-101: calm defaults. Every switch stays remotely controllable.
    val resumeAdEnabled: Boolean = false,
    // D-101: the only interstitial, after a completed task (style applied or preset saved), capped below.
    val isBackInterstitialEnabled: Boolean = true,
    val isExitNativeEnabled: Boolean = false,
    val tabInterstitialEnabled: Boolean = false,
    val playgroundNativeEnabled: Boolean = true,
    val studioNativeEnabled: Boolean = true,
    val liveNativeEnabled: Boolean = false,
    val callEndNativeEnabled: Boolean = false,
    val settingsBannerEnabled: Boolean = true,
    val settingsVaultNativeEnabled: Boolean = false,
    val infoBannersEnabled: Boolean = true,
    val bigNativePercentage: Int = 100,
    // Completed tasks per interstitial: AdMob allows at most one per two user actions.
    val screenCounterForInterstitial: Int = 2,
    val adsStartFromScreen: Int = 0,
    val fullscreenCooldownSeconds: Int = 60,
    val interstitialMinIntervalSeconds: Int = 180,
    val interstitialDailyCap: Int = 3,
    val interstitialGraceSessions: Int = 3,
    val appOpenMinBackgroundSeconds: Int = 30,
    val appOpenMinIntervalMinutes: Int = 240,
    val appOpenGraceSessions: Int = 3,
    // No ad of any format during the first N sessions (D-101).
    val adsGraceSessions: Int = 3,
    // M-21 (D-142): and none within this many hours of first install.
    val adsGraceHours: Int = 48,
    // No full-screen ad this soon after a paywall was shown or a purchase started.
    val adsAfterPaywallCooldownSeconds: Int = 300,
    val rewardedDailyCap: Int = 3,
    val adsTestMode: Boolean = false,
    val premiumEnabled: Boolean = true,
    val weeklyPlanId: String = "blurnotch_weekly",
    val monthlyPlanId: String = "blurnotch_monthly",
    val yearlyPlanId: String = "blurnotch_yearly",
    val lifetimePlanId: String = "blurnotch_lifetime",
    // D-101: theme, turning off the after-call screen and close-after are free.
    val premiumFeatures: List<String> = listOf(
        "quick_control",
        "sound_settings",
        "call_end_customization",
        "compact_music"
    ),
    // Style/preset features are Pro by default; ids listed here are free (D-88).
    val freeFeatures: Set<String> = emptySet(),
    // Off until the console sets real numbers, so the paywall never shows placeholder stats.
    val trustSectionVisible: Boolean = false,
    val trustSectionTitle: String = "Trusted by Thousands",
    val trustStat1Value: String = "1.1K+",
    val trustStat1Label: String = "Happy Users",
    val trustStat2Value: String = "4.9+",
    val trustStat2Label: String = "Ratings",
    val trustStat3Value: String = "30+",
    val trustStat3Label: String = "Reviews",
    val premiumInstallTrialDays: Int = 7,
    val premiumExpiryIslandEnabled: Boolean = true,
    // D-142 (M-15): "Watch an ad for 1 free day" competed with the purchase; retired, not remote-controllable.
    val premiumRewardedAccessEnabled: Boolean = false,
    val premiumRewardDaysPerAd: Int = 1,
    val rewardedAdCooldownSeconds: Int = 15,
    val rewardedAccessMaxVisibleDays: Int = 7,
    // D-102: "Try free for 24 h" on a locked feature (first try free, later ones rewarded).
    val featureTryEnabled: Boolean = true,
    val featureTryHours: Int = 24,
    // D-104: unsolicited upsell cards (post-delight, Day-14 intro offer).
    val upsellCooldownHours: Int = 72,
    // D-103: plan pre-selected on every paywall (yearly | lifetime | monthly).
    val paywallDefaultPlan: String = "yearly",
    val premiumPaywallEnabled: Boolean = true,
    // D-96: weekly visible unless Remote Config disables it.
    val premiumWeeklyEnabled: Boolean = true,
    val premiumMonthlyEnabled: Boolean = true,
    val premiumYearlyEnabled: Boolean = true,
    val premiumLifetimeEnabled: Boolean = true,
    val callEndPremiumControlEnabled: Boolean = true,
    val premiumFeatureGatesEnabled: Boolean = true,
    val islandIdleAutoHideEnabled: Boolean = true,
    // Paywall social proof; blank hides it (D-68). Legal links always show (D-142): blank URLs fall back to
    // Play's subscription page and the in-app privacy summary.
    val paywallRating: String = "",
    val paywallReviewCount: String = "",
    val paywallUserCount: String = "",
    val termsUrl: String = "",
    val privacyUrl: String = "",
    val engagementConfigJson: String = ""
)

/** Play's own manage/cancel page; the fallback for a blank [ReleaseRuntimeConfig.termsUrl] (D-142). */
const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"

interface ReleaseRuntimeConfigProvider {
    val config: StateFlow<ReleaseRuntimeConfig>
    val lastRefreshError: StateFlow<String?>
    suspend fun refresh()
}

/** Offline default until a release build supplies remote configuration. */
class LocalReleaseRuntimeConfigProvider(
    initial: ReleaseRuntimeConfig = ReleaseRuntimeConfig()
) : ReleaseRuntimeConfigProvider {
    private val snapshot = MutableStateFlow(initial)

    override val config: StateFlow<ReleaseRuntimeConfig> = snapshot
    override val lastRefreshError: StateFlow<String?> = MutableStateFlow(null)

    override suspend fun refresh() = Unit
}

/** One process-wide release snapshot shared by settings and ad navigation. */
object AppReleaseRuntimeConfig {
    private val sharedProvider = MutableStateFlow<ReleaseRuntimeConfigProvider?>(null)

    /** Latest snapshot for non-UI policy code; defaults before any screen or service creates the provider. */
    fun current(): ReleaseRuntimeConfig = sharedProvider.value?.config?.value ?: ReleaseRuntimeConfig()

    /** Same as [current] as a stream; does not create the provider. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val updates: Flow<ReleaseRuntimeConfig> =
        sharedProvider.flatMapLatest { it?.config ?: flowOf(ReleaseRuntimeConfig()) }

    @Synchronized
    fun provider(context: Context, isDebugBuild: Boolean): ReleaseRuntimeConfigProvider {
        sharedProvider.value?.let { return it }
        val initial = if (isDebugBuild) {
            ReleaseRuntimeConfig(
                adsEnabled = true,
                adsTestMode = true
            )
        } else {
            ReleaseRuntimeConfig()
        }
        return FirebaseRemoteConfigRuntimeProvider(
            context = context.applicationContext,
            isDebug = isDebugBuild,
            initial = initial
        ).also { sharedProvider.value = it }
    }
}
