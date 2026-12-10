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
    val rewardedPassEnabled: Boolean = false,
    val analyticsEnabled: Boolean = false,
    val analyticsEndpoint: String = "",
    val rewardedPassHours: Int = 7 * 24,
    val mobileAdsAppId: String = "",
    val bannerAdUnitId: String = "",
    val nativeAdUnitId: String = "",
    val interstitialAdUnitId: String = "",
    val appOpenAdUnitId: String = "",
    val rewardedAdUnitId: String = "",
    val rewardedInterstitialAdUnitId: String = "",
    val resumeAdEnabled: Boolean = true,
    // Post-settings interstitial experiment (D-62), off until an A/B test turns it on.
    val isBackInterstitialEnabled: Boolean = false,
    val isExitNativeEnabled: Boolean = true,
    val tabInterstitialEnabled: Boolean = true,
    val playgroundNativeEnabled: Boolean = true,
    val studioNativeEnabled: Boolean = true,
    val liveNativeEnabled: Boolean = false,
    val callEndNativeEnabled: Boolean = true,
    val settingsBannerEnabled: Boolean = true,
    val settingsVaultNativeEnabled: Boolean = true,
    val infoBannersEnabled: Boolean = true,
    val bigNativePercentage: Int = 100,
    val screenCounterForInterstitial: Int = 4,
    val adsStartFromScreen: Int = 0,
    val fullscreenCooldownSeconds: Int = 60,
    val interstitialMinIntervalSeconds: Int = 90,
    val interstitialDailyCap: Int = 6,
    val interstitialGraceSessions: Int = 1,
    val appOpenMinBackgroundSeconds: Int = 30,
    val appOpenMinIntervalMinutes: Int = 240,
    val appOpenGraceSessions: Int = 2,
    val rewardedDailyCap: Int = 3,
    val adsTestMode: Boolean = false,
    val premiumEnabled: Boolean = true,
    val weeklyPlanId: String = "blurnotch_weekly",
    val monthlyPlanId: String = "blurnotch_monthly",
    val yearlyPlanId: String = "blurnotch_yearly",
    val lifetimePlanId: String = "blurnotch_lifetime",
    val premiumFeatures: List<String> = listOf(
        "quick_control",
        "theme_settings",
        "sound_settings",
        "call_end_disable",
        "compact_music",
        "notification_duration"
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
    val premiumRewardedAccessEnabled: Boolean = true,
    val premiumRewardDaysPerAd: Int = 1,
    val rewardedAdCooldownSeconds: Int = 15,
    val rewardedAccessMaxVisibleDays: Int = 7,
    val premiumPaywallEnabled: Boolean = true,
    // D-88: weekly hidden unless Remote Config turns it on.
    val premiumWeeklyEnabled: Boolean = false,
    val premiumMonthlyEnabled: Boolean = true,
    val premiumYearlyEnabled: Boolean = true,
    val premiumLifetimeEnabled: Boolean = true,
    val callEndPremiumControlEnabled: Boolean = true,
    val premiumFeatureGatesEnabled: Boolean = true,
    val islandIdleAutoHideEnabled: Boolean = true,
    // Paywall social proof and legal links; blank hides them (D-68).
    val paywallRating: String = "",
    val paywallReviewCount: String = "",
    val paywallUserCount: String = "",
    val termsUrl: String = "",
    val privacyUrl: String = ""
)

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
                rewardedPassEnabled = true,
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
