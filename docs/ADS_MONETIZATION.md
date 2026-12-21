---
title: Ads monetization
summary: Placement matrix, frequency caps (Remote Config keys + defaults), free vs paid behaviour, architecture, analytics event dictionary, measurement plan and change log for the AdMob Next-Gen integration.
tags: [ads, admob, monetization, analytics, premium]
---
# Ads monetization

Decisions: D-60..D-66 in [DECISIONS](01-product/DECISIONS.md). Plan: `~/.claude/plans/pasted-content-id-78b4-critic-goofy-nest-of-2c5c9ce6-7d40-4cc2-b694-bb567b2f9e75.md`.

## Free vs paid
| User | Ads | Rewarded offers |
|---|---|---|
| Free | all placements below | shown |
| 7-day trial / rewarded pass (`isPro`, not paid) | all placements (`AdFreePolicy`, D-60) | shown |
| Paid (weekly/monthly/yearly/lifetime, `isAdFreePaidUser`) | none: no init, no loads, preloaders destroyed the moment entitlement flips | hidden (D-61) |
| Entitlement not loaded yet | treated as ad-free (no request) | — |

> **2026-12-21 (D-101..D-106) supersedes the defaults below:** tab interstitial, app-open, call-end, exit and Vault natives default **off**; the only interstitial is `task_complete` (after a style apply / preset save, 2 tasks, 180 s, 3/day, 5 min after a paywall); no ads in the first 3 sessions; Home native is Medium. See DECISIONS D-101.

## Placement matrix (final)
| Placement (`AdPlacements`) | Screen / trigger | Format | RC switch (default) |
|---|---|---|---|
| `app_resume` | warm resume (`MainActivity.onStart`) | App open (preloader) | `resumeAdEnabled` (true) |
| `tab_transition` | hub tab switch, after the switch | Interstitial (preloader) | `tabInterstitialEnabled` (true) |
| `settings_exit_interstitial` | leaving Display/Theme/Notification/Battery settings after a change | Interstitial | `isBackInterstitialEnabled` (**false**, experiment) |
| `playground_native` | Island tab, between Calibration and the premium card | Native, media layout | `playgroundNativeEnabled` (true) |
| `studio_native` | Features tab, after the first section | Native, compact | `studioNativeEnabled` (true) |
| `live_native` | Live tab, above "Interactive controls", never while a demo runs | Native, compact | `liveNativeEnabled` (**false**, experiment) |
| `settings_membership_native` | Settings Vault Membership card (+ "Remove ads") | Native | `settingsVaultNativeEnabled` (true) |
| `display/notification/call/other_notch/battery/music/sound/theme_settings_banner` | end of each deep settings screen | Inline adaptive banner | `settingsBannerEnabled` (true) |
| `about_banner`, `faq_banner`, `help_banner` | end of About / FAQ / Help | Inline adaptive banner | `infoBannersEnabled` (true) |
| `exit_dialog` | exit confirmation | Native, compact | `isExitNativeEnabled` (true) |
| `rewarded_pass` | Reward dialog (Settings, Premium, overlay intent) | Rewarded (preloader, cold load fallback) | `rewardedPassEnabled` |
| `rewarded_interstitial_bonus` | Premium "one extra Pro day" | Rewarded interstitial | `premiumRewardedAccessEnabled` |
| — | island overlay, onboarding, language, setup, Action Island editor, paywalls | none | — |

All switches also require `adsEnabled`. Removed: the second banner in the Membership card, the splash/"loading ad" dialog path.

## Full-screen caps (`FullscreenAdLimits`, RC key = default)
| Rule | RC key | Default |
|---|---|---|
| No full-screen ad within N s of another | `fullscreenCooldownSeconds` | 60 |
| Interstitial every N tab switches | `screenCounterForInterstitial` | 4 |
| Min gap between interstitials | `interstitialMinIntervalSeconds` | 90 |
| Interstitials per day | `interstitialDailyCap` | 6 |
| No interstitial in the first N sessions | `interstitialGraceSessions` | 1 |
| App open only after N s in background | `appOpenMinBackgroundSeconds` | 30 |
| Min gap between app-open ads | `appOpenMinIntervalMinutes` | 240 |
| No app open in the first N sessions | `appOpenGraceSessions` | 2 |
| Rewarded + rewarded interstitial per day | `rewardedDailyCap` | 3 |

Also: one full-screen ad at a time; no interstitial while a Live demo runs; no app open on blocked keys (setup flow, editor, Premium) or right after our own Play purchase sheet. Rewarded skips the cooldown (user-initiated) but starts it. Natives refresh hourly while visible; slots reserve height while loading and fold away (animated) only on a definitive no-fill. Legacy keys `adsStartFromScreen` and `bigNativePercentage` are still decoded; the first is ignored. Deleted keys: `isSplashInterstitialEnabled`, `isPreload*`, `preloadAppOpen`, `clickCounterForInterstitial`.

## Architecture (`data/premium` unless noted)
- `AdsInitializer` – the only `MobileAds.initialize`: once, `Dispatchers.IO`, after UMP `canRequestAds` and only if `AdRuntime.allowsAny()`; test device ids (`-PadmobTestDeviceIds`) in debug; gateways `awaitReady()`.
- `AdRuntime` / `AdAccessPolicy` – process gate (adsEnabled, consent, adFree); turning ads off calls `AdPreloadManager.stopAll()`.
- `AdPreloadManager` – interstitial, app-open, rewarded, rewarded-interstitial preloaders (buffer 1 = 4 of the SDK cap of 6); `sync(config)` from `MainActivity`; show paths `poll*()`.
- `FullscreenAdCoordinator` + pure `FullscreenAdPolicy` – single owner of full-screen decisions, persisted history (`ad_frequency` prefs), returns `AdSkipReason`.
- `InterstitialAds`, `AppOpenAds` – show from preloader. `MobileAdsRewardedPassGateway`, `MobileAdsRewardedInterstitialGateway` – opt-in rewards via `RewardedAccessManager` only.
- `MobileAdsBannerGateway`, `MobileAdsNativeAdGateway` + `ui/components/AdaptiveBannerAdSlot`, `NativeAdCard`, `QuietBannerPlacement`/`QuietNativePlacement`.
- `PlayBillingPremiumAccessGateway.getInstance` – one BillingClient; `reconcilePurchases()` on every foreground.
- `data/analytics/AdAnalytics` – the only ad analytics writer.

## Analytics event dictionary (Firebase / GA4)
Common params on every event: `ad_format`, `ad_placement`, `ad_unit` (last 10 chars), `ad_source` (loaded adapter name, when known), `entitlement_tier`.

| Event | When | Extra params |
|---|---|---|
| `ad_request` | a load or preloader starts | — |
| `ad_loaded` | fill (preloader refills included) | `latency_ms` |
| `ad_failed_load` | no fill / error | `error_code`, `error_message` |
| `ad_show_skipped` | a due full-screen/rewarded opportunity did not show | `reason`: cap_daily, cooldown, first_session, not_ready, consent, ad_free, blocked_screen, demo_running, flag_off |
| `ad_shown` | full-screen shown / banner-native impression | — |
| `ad_impression` | paid event (GA4 revenue, from `AdMobRevenueTracker`) | `value`, `currency`, `ad_platform`, `ad_unit_id`, `placement`, `ad_placement`, `precision_type` |
| `ad_click` | click | — |
| `ad_dismissed` | full-screen closed | `visible_ms` |
| `ad_failed_show` | full-screen could not show | `error_code`, `error_message` |
| `ad_reward_offer_viewed` | reward dialog / bonus intro shown | — |
| `ad_reward_started` | rewarded ad on screen | — |
| `ad_reward_earned` | SDK reward callback | `reward_type` |
| `ad_reward_abandoned` | closed without reward | — |
| `ad_slot_collapsed` | banner/native slot folded after no-fill | — |
| `paywall_viewed`, `purchase` | existing | + `last_ad_placement`, `minutes_since_ad` if a full-screen ad was seen ≤30 min before |
| user property `ads_seen_today` | after each `ad_shown` | 0, 1-3, 4-10, 10+ |

Tab-switch skips for flag_off/consent/ad_free reset the switch counter, so they log once per 4 switches. Debug builds echo every event: `adb logcat -s AdAnalytics`.

### GA4 setup
Register custom dimensions (event scope): `ad_placement`, `ad_format`, `ad_source`, `reason`, `last_ad_placement`, `entitlement_tier`; metrics: `latency_ms`, `visible_ms`, `minutes_since_ad`; user property `ads_seen_today`.

Explorations to build:
- Revenue and eCPM by placement: sum(`ad_impression.value`) by `ad_placement`; eCPM = revenue / count(`ad_impression`) x 1000.
- Fill rate = `ad_loaded` / `ad_request` by format, placement, `ad_source`.
- Show rate = `ad_shown` / (`ad_shown` + `ad_show_skipped`), and skipped broken down by `reason` (which caps cost impressions).
- CTR = `ad_click` / `ad_shown`.
- Reward completion = `ad_reward_earned` / `ad_reward_started`; offer take rate = started / `ad_reward_offer_viewed`.
- Layout cost = `ad_slot_collapsed` / slot requests.
- Paywall conversion after ad = `purchase` with `last_ad_placement` / `paywall_viewed` with `last_ad_placement`.

## Measurement plan
North star ARPDAU = (ad revenue + IAP revenue) / DAU. Guardrails per experiment: D1/D7 retention, island activation rate, paywall view -> purchase conversion, uninstalls, ANR/crash rate. A/B (Firebase Remote Config + A/B Testing): (1) `isBackInterstitialEnabled` on vs off, (2) `liveNativeEnabled`, (3) `screenCounterForInterstitial` 4 vs 6, (4) `appOpenGraceSessions` 2 vs 3. Ship a variant only if ARPDAU rises with no guardrail drop beyond noise.

## Pending / blockers
- Real AdMob app id (`-PadmobAppId` or gradle.properties) and real unit ids in Remote Config (`adsdetailsnew`); release stays on test ids / `adsEnabled=false` until then.
- Picture-in-Picture and SqueezeBack formats: limited beta, need account-manager access; not used (SqueezeBack would shrink app content).
- Device validation (owner).

## Change log (2026-11-24)
Created
- `data/premium/AdsInitializer.kt` – single background init.
- `data/premium/AdPreloadManager.kt` – preloaders.
- `data/analytics/AdAnalytics.kt` – ad funnel, skip reasons, attribution, `ads_seen_today`.
- `test/.../data/premium/FullscreenAdPolicyTest.kt` – caps, cooldowns, grace, paid-only ad-free.
- `docs/ADS_MONETIZATION.md` – this file.

Edited
- `gradle/libs.versions.toml` – ads SDK 1.2.1 -> 1.7.0.
- `app/build.gradle.kts` – `ADMOB_APP_ID`/`ADMOB_TEST_DEVICE_IDS` BuildConfig, `admobAppId` manifest placeholder.
- `AndroidManifest.xml` – app id from placeholder; `res/values/strings.xml` – removed `admob_app_id`.
- `data/premium/AdAccess.kt` – `AdFreePolicy`, placements + RC switches, `allowsAny`, `skipReason`, stop preloaders on ad-free.
- `data/premium/FullscreenAdCoordinator.kt` – limits, history, policy, skip reasons (absorbs `InterstitialAdFrequencyPolicy`).
- `data/premium/InterstitialAdGateway.kt`, `AppOpenAdGateway.kt` – preloader-backed `InterstitialAds` / `AppOpenAds` (old gateways, frequency repo, `AppOpenAdPolicy` removed).
- `data/premium/MobileAdsBannerGateway.kt` – no init, adaptive test id `/9214589741`, analytics.
- `data/premium/MobileAdsNativeAdGateway.kt` – no init, hourly refresh, destroys replaced ads, analytics.
- `data/premium/MobileAdsRewardedPassGateway.kt` – preloader + cold-load fallback, daily cap, reward via `RewardedAccessManager` only.
- `data/premium/MobileAdsRewardedInterstitialGateway.kt` – same model.
- `data/premium/RewardedPassGateway.kt` (no `preload`), `RewardedPassPolicy.kt` (`rewardDays`).
- `data/premium/PlayBillingPremiumAccessGateway.kt` – singleton, `foregroundActivity`, silent `reconcilePurchases()`, suppress app-open after purchase sheet.
- `data/premium/EntitlementManager.kt` – `EntitlementSnapshot.isResolved`.
- `data/preferences/AuroraPreferences.kt` – `isProActive` from `EntitlementManager`, legacy `rewarded_pass` never paid, `settingsFingerprint`, removed `setProEntitlement`.
- `data/release/ReleaseRuntimeConfig.kt`, `RemoteReleaseRuntimeConfigProvider.kt` – new switches/caps, dead flags removed.
- `data/analytics/AnalyticsTracker.kt`, `AnalyticsEventSchema.kt`, `AdMobRevenueTracker.kt`, `SubscriptionConversionTracker.kt` – names, params, `ad_placement`, attribution.
- `MainActivity.kt` – init order, AdRuntime from resolved entitlement, preload sync, app-open via coordinator, reconcile on foreground, sessions/background tracking.
- `ui/screens/MainContainerScreen.kt` – switch first then interstitial; dead `isAdLoading` dialog removed.
- `ui/navigation/AppNavHost.kt` – `SettingsExitInterstitial`; `AppKey.kt` – Premium blocks app-open.
- `ui/components/AdaptiveBannerAdSlot.kt`, `NativeAdCard.kt`, `QuietBannerPlacement.kt` – reserved height, animated collapse, `QuietNativePlacement`.
- `ui/dialogs/AdRewardDialog.kt` (paid guard, offer event, honest duration label), `ExitConfirmationDialog.kt`, `ProPaywallSheet.kt`, `PurchaseFunnelSheet.kt`.
- `ui/screens/SettingsVaultScreen.kt` (banner dropped, singleton billing), `PremiumScreen.kt`, `QuickControlScreen.kt`, `AboutScreen.kt` (privacy row only when required), `PlaygroundScreen.kt`, `StudioScreen.kt`, `LiveActivitiesScreen.kt`, `Display/Notification/Call/OtherNotch/Battery/Music/Sound/ThemeSettingsScreen.kt`.
- Tests: `Sprint10AdMobAndRemoteConfigTest.kt`, `FeatureEntitlementPolicyTest.kt`, `ReleaseProviderContractTest.kt` (removed asserts on deleted APIs).
- Docs: `01-product/DECISIONS.md` (D-60..D-66), `CODE_MAP.md`.

Deleted
- `data/release/FirebaseEventManager.kt` (no references), `ui/dialogs/AdLoadingDialog.kt` (dead path), `test/.../AppOpenAdPolicyTest.kt`, `test/.../InterstitialAdFrequencyPolicyTest.kt` (replaced by `FullscreenAdPolicyTest`).

## Progress
Code items 1-6 done. `./gradlew :app:assembleDebug :app:compileDebugUnitTestKotlin` = BUILD SUCCESSFUL (2026-11-24). Unit tests not run; device validation pending (owner).

## Device validation (2026-11-24, emulator-5556, debug, EEA debug geography)
Passed: UMP form first, single init after consent, interstitial/app-open/rewarded preloaded (5-8 s), no ads during language/onboarding/setup; Island and Features natives in place (Google native validator: no implementation issues); interstitial skipped in session 1 (`first_session`), shown in session 2 on a tab switch, next attempt skipped (`cooldown`); deep-settings adaptive banner at end of Battery settings; island overlay untouched above full-screen ads.
Fixed during validation:
- `data/premium/*Gateway.kt` (6): test mode always uses Google test units (Remote Config ids were overriding, banner got the fixed 320x50 unit with black bars).
- `data/release/RemoteReleaseRuntimeConfigProvider.kt`: Remote Config cannot turn test mode off in debug builds.
- `data/premium/FullscreenAdCoordinator.kt`: tab-switch count resets per session (a returning user got an interstitial on the first tap).
Not validated here: purchase/restore and instant ad removal (emulator has no Play billing - "Billing service unavailable"), app-open on warm resume (needs session 3 + 30 s background), offline slot collapse, Live demo suppression.

## Premium screen redesign (2026-11-24)

Paywall rebuilt per owner brief (D-67, D-68, D-69). Purchase, restore, rewarded and analytics wiring unchanged (`paywall_view`, plan select, purchase, `last_ad_placement`, `AdAnalytics` rewarded events).

Files changed:
- `ui/screens/PremiumScreen.kt`: new layout (top bar with Close + Restore, live island hero, benefits, optional social proof, plan picker with "More plans", Compare expander, trust row, sticky purchase bar, purchase celebration).
- `ui/kit/AppPaywallComponents.kt`: `AppPlanSelectorRow` redesigned (gradient ring, spring scale, radio fill, price caption, badge, disabled state); new `PaywallCtaButton`; "AURORA PRO" chip now reads "PRO".
- `ui/dialogs/ProPaywallSheet.kt`: uses `PaywallCtaButton`; plan rows pick up the new card.
- `data/premium/PaywallPricing.kt` (new) + `PaywallPricingTest`: per-week equivalent, save %, period/trial labels from Play pricing phases.
- `data/release/ReleaseRuntimeConfig.kt`, `RemoteReleaseRuntimeConfigProvider.kt`: `paywallRating`, `paywallReviewCount`, `paywallUserCount`, `termsUrl`, `privacyUrl` (blank = hidden).
- `ui/screens/ReferralProgramScreen.kt`: placeholder code no longer shows the internal codename.
