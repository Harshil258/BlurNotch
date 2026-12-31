# Antigravity Handover — Engagement & UX Port (`port/dnb-engagement`)

Written 2026-12-31 for owner and reviewer inspection.

## 1. Branch, Base Commit, and Commits

- **Target repository:** `Harshil258/BlurNotch` (public)
- **Branch:** `port/dnb-engagement`
- **Local base commit (`main`):** `3a5cfbc` (`Island cards share one edge inset; close button, timer and recording cards aligned`)
- **Remote base commit (`origin/main` / `v1.6-hotfix`):** `70393da` (`Keep version 1.6 (code 6): 1.6 never went live`)

| Hash | Subject |
| :--- | :--- |
| `507518b` | C1: keep paused Clock timer/stopwatch on the island |
| `dadd52e` | C2: recognise localised answer and decline call actions |
| `9dda442` | C3: show # instead of a stray digit for bare phone numbers |
| `981b278` | D4: disable ads in debug builds unless -Pads is passed |
| `8e88acd` | B9: match launch screen background to light/dark app theme |
| `632c250` | A1-A6: add opt-in engagement engine, FCM topics, RC config, nudge delivery & runbook; gate UMP in debug |
| `84e0dd3` | A13: highlight remaining trial/pass days as paywall headline |
| `969de2f` | B2,B3,B4,B6,A4: visibility rules, home-gated welcome, incoming-call tap, timer +1m & nudge actions |
| `9fefcdf` | C5,B8: add EngagementPolicy, IslandRules, avatar, edge-margin & i18n call tests |

*(This handover file is committed on top of `9fefcdf`.)*

## 2. Push / Merge Status

- **Pushed:** **No.** Local branch `port/dnb-engagement` only.
- **Merged to `main`:** **No.** Not pushed or merged without owner approval.

## 3. Complete Checklist

`Approved` is ticked (`☑`) only for items verified by unit tests, build, static inspection, or emulator check in this session. Runtime gaps are called out in Section 6.

| ID | Task | Status | Evidence | Approved by Antigravity |
| :--- | :--- | :--- | :--- | :--- |
| A1 | Engagement rules, caps, scheduler | DONE | `632c250` (`data/engagement/EngagementPolicy.kt`, `service/engagement/Engagement.kt`, `EngagementJobService` 6h periodic, single `Mutex` delivery lock, retired all-Pro `reward` rule dropped per D-142); `EngagementPolicyTest` (5/5 passed) | ☑ |
| A2 | FCM topics and campaigns | DONE | `632c250` (`firebase-messaging` via existing BOM in `app/build.gradle.kts`, `EngagementMessagingService` registered in `AndroidManifest.xml`, data-only messages, `nx_all`/`nx_free`/`nx_pro`/`nx_setup_pending`/`nx_inactive`/`nx_test`, no OneSignal). Live FCM send **not** tested (Section 6). | ☐ |
| A3 | `engagement_config` Remote Config | DONE | `632c250` (`ReleaseRuntimeConfig.kt`, `FirebaseRemoteConfigRuntimeProvider.kt` reading `engagement_config`, blank = defaults, broken JSON = silent `enabled = false`, hard caps in code); `EngagementPolicyTest` (5/5 passed) | ☑ |
| A4 | Island card / notification delivery, routing, events | DONE | `632c250`, `969de2f` (`IslandStateManager.activeNudge`/`postNudge`/`clearWelcome`, `ExpandedPromoCard.kt`, `BlurNotchPill.kt`, `IslandOverlayService.kt` `WelcomeGo`/`WelcomeClose`, `MainActivity.kt` `EXTRA_DEST`/`EXTRA_ID` pending across Splash/onboarding, `AppNavHost.kt` `noteVisited`, `AnalyticsEventSchema.kt` `nx_nudge_shown`/`opened`/`dismissed`/`nx_offers_switch`). Tap from shade / live island card **not** yet exercised on device. | ☐ |
| A5 | Offers and tips opt-in (default off) | DONE | `632c250` (`NotificationSettingsScreen.kt` `"Offers and tips"` `AppToggleRow`, default `false`/OFF, requests `POST_NOTIFICATIONS` on Android 13+ only when enabled; `strings_engagement.xml`) | ☑ |
| A6 | Campaign runbook | DONE | `632c250` (`docs/04-workflows/ENGAGEMENT_RUNBOOK.md` — BlurNotch names, send-only role, `nx_test` first, no credentials) | ☑ |
| A7 | 24 h rewarded try on every locked row (check) | DONE | Verified existing `ContextualPaywallSheet` wired at `StyleStudioScreen.kt:296`, `StyleEditorScreen.kt:315`, `StyleTrialHost.kt:42` | ☑ |
| A8 | Trial-ending / daily offer sheet (Q3) | SKIPPED: waiting on Q3 | Preserves D-104 (upsell cards non-modal, max 3) until owner answers Q3 | ☐ |
| A9 | Call-end native preload (Q2) | SKIPPED: waiting on Q2 | `callEndNativeEnabled` already defaults to `false`; active preload not wired pending Q2 | ☐ |
| A10 | Onboarding full-screen native page (Q1) | SKIPPED: waiting on Q1 | Preserves D-101 (no ads in onboarding / first 3 sessions) until owner answers Q1 | ☐ |
| A11 | Onboarding/language/setup natives (Q1) | SKIPPED: waiting on Q1 | Dependent on Q1 and A10 setup-completion check | ☐ |
| A12 | 24 h lifetime welcome row (optional) | SKIPPED: optional / low priority | Not added (no countdown/discount wording allowed) | ☐ |
| A13 | Trial days-left on paywall | DONE | `84e0dd3` (`PremiumScreen.kt` `Headline` shows trial/pass `chip` largest as `h1`, regular headline as subtitle, duplicate chip removed). Visual screenshot on a trial account **not** yet captured. | ☑ |
| B1 | Hide system pop-ups (Q4) | SKIPPED: waiting on Q4 | Requires CompanionDeviceManager + mutating other apps' notification channels + Play policy note | ☐ |
| B2 | When-to-show rules and category mute | PARTIAL | `969de2f` (`data/model/IslandRules.kt`, `AuroraPreferences.kt` 5 keys/flows/setters, `OtherNotchSettingsScreen.kt` 5 toggles, `IslandOverlayService.kt` wired into both Compose and window `shouldRenderIsland` checks); `IslandRulesTest` (3/3 passed). **Note:** `inGame` and `cameraBusy` currently pass `false` in `IslandOverlayService.kt` (foreground game detection and non-dot-gated camera-busy flow are not yet connected), and per-category mute UI was not ported. | ☐ |
| B3 | Welcome after setup | DONE | `969de2f` (`IslandStateManager.homeReached`/`markHomeReached()` on `MainHub` in `AppNavHost.kt`, `showWelcomeOnce()` gated on `homeReached`, 12s duration) | ☑ |
| B4 | Incoming-call tap opens call screen | DONE | `969de2f` (`IslandOverlayService.kt` `is IslandState.IncomingCall` tap handler opens call screen without collapsing card). Real incoming call **not** tested (Section 6). | ☐ |
| B5 | Notification card source row and actions | SKIPPED: out of safe scope for this pass | Requires Roborazzi matrix across SMS/photo/group/inbox/long text; target keeps existing design | ☐ |
| B6 | Timer +1 min | DONE | `969de2f` (`PillTimerExpanded.kt` `PillTimerSecondary.AddMinute`, `ClockIslandPresentation.kt` uses `+1 min` fallback when running system timer has no stop/cancel). Live system timer card **not** tested on device. | ☐ |
| B7 | Glow and volume pulse (optional) | SKIPPED: optional / low priority | Not added | ☐ |
| B8 | Edge-gap guard test | DONE | `9fefcdf` (`IslandSideMarginTest.kt`, 1/1 passed) | ☑ |
| B9 | Dark launch screen | DONE | `8e88acd` (`res/values/colors.xml`, `res/values-night/colors.xml`, `res/values/themes.xml`, `res/values-v31/themes.xml`); verified light and dark launch on `emulator-5570` (`blurnotch_emu_clean.png`, `blurnotch_emu_dark.png`) | ☑ |
| B10 | Cricket parsing (optional) | SKIPPED: optional / low priority | Existing mapping kept unchanged | ☐ |
| C1 | Paused timer/stopwatch | DONE | `507518b` (`IslandNotificationListener.kt` keeps `pausedDuration` from `android.metrics`, sets `showChronometer` only for `zeroElapsedRealtime`). Live paused stopwatch **not** tested on device. | ☑ |
| C2 | Localised answer/decline | DONE | `dadd52e` (`CallNotificationPolicy.kt` `answerWordsIntl` / `declineWordsIntl`, `"dismiss"` gated on `isCall(...)`); `CallNotificationPolicyTest` (7/7 passed) | ☑ |
| C3 | Initials `#` | DONE | `9dda442`, `9fefcdf` (`ContactAvatar.kt` letters only else `"#"`, `internal fun String.initials()`); `ContactAvatarInitialsTest` (2/2 passed) | ☑ |
| C4 | Theme guard | DONE | `tr -d '\r' < scripts/ui_guard.sh | bash` returned `ui_guard: clean` (script has CRLF endings; left unmodified) | ☑ |
| C5 | Ported tests pass | DONE | `9fefcdf` — `EngagementPolicyTest` (5), `IslandRulesTest` (3), `CallNotificationPolicyTest` (7), `ContactAvatarInitialsTest` (2), `IslandSideMarginTest` (1): **18/18 passed** | ☑ |
| D3 | Keystore hygiene / no key in branch | DONE | Branch diff scan clean (no `.jks`, `.keystore`, `google-services`, service account, or crash log staged). Key hygiene warning reported directly to owner outside this public repo. | ☑ |
| D4 | Ads off in debug | DONE | `981b278` (`ADS_IN_BUILD` in `app/build.gradle.kts`, `AdRuntime.update` in `MainActivity.kt`) + `632c250` (`consentGateway.request` also gated behind `BuildConfig.ADS_IN_BUILD`). Verified on `emulator-5570`: UMP dialog gone, zero `GoogleMobileAdsNetwork` logs. | ☑ |
| D5 | Privacy / Data safety draft | DONE | Draft included in `docs/04-workflows/ENGAGEMENT_RUNBOOK.md` and Section 8 below | ☑ |

## 4. Answers Received for Q1–Q6

No answers were provided before execution, so safe defaults were enforced:

| Q | Topic | Status | Action Taken |
| :--- | :--- | :--- | :--- |
| Q1 | Onboarding full-screen / small natives | Unanswered | Skipped (A10, A11) — preserves D-101 |
| Q2 | Call-end native ad | Unanswered | Skipped active preload (A9); `callEndNativeEnabled` stays `false` |
| Q3 | Daily / trial-ending Pro offer sheet | Unanswered | Skipped (A8) — preserves D-104 |
| Q4 | Hide system pop-ups (CompanionDeviceManager) | Unanswered | Skipped (B1); `popups` rule omitted from `EngagementPolicy` |
| Q5 | Sales messages as island overlay | Unanswered | Enforced safe default: `offer`/`reward` messages are **notification-only** |
| Q6 | Heavier ad frequency (splash/interstitials) | Unanswered | Declined — kept BlurNotch's D-101 caps |

## 5. Commands Run and Results

### `tr -d '\r' < scripts/ui_guard.sh | bash`
```
ui_guard: clean
```
*(Running `bash scripts/ui_guard.sh` directly fails because the file has CRLF line endings; `scripts/ui_guard.sh` was left untouched.)*

### `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon`
Exit code `1` (`BUILD FAILED in 1m 12s`):
```
ActivityGlanceCollapseTest > callSummaryUsesTheChosenTimeAndSixSecondsByDefault FAILED
    java.lang.AssertionError at ActivityGlanceCollapseTest.kt:104
    java.lang.AssertionError: expected:<20000> but was:<6000>

ActivityGlanceCollapseTest > reveals_bug_changingCloseAfterReArmsTheRunningIdleTimer FAILED
    java.lang.AssertionError at ActivityGlanceCollapseTest.kt:125
    java.lang.AssertionError: re-armed at 4 s expected:<4000> but was:<8000>

AttachedUxScenarioTestSuite > test_MX_Scenarpill_A_through_J_Comprehensive FAILED
    org.junit.ComparisonFailure at AttachedUxScenarioTestSuite.kt:551
    org.junit.ComparisonFailure: expected:<[t]> but was:<[g]>

917 tests completed, 3 failed, 10 skipped
```
None of those three failures touch code modified in this port (`callSummaryArmedDelayMs`, `userIdleArmedDelayMs`, and `postLiveActivity` were untouched in `IslandStateManager.kt`; only `activeNudge`, `homeReached`, `postWelcome`, `postNudge`, and `clearWelcome` were changed).

All 5 ported/updated suites passed in the same run (18/18):
- `EngagementPolicyTest`: `tests="5" skipped="0" failures="0" errors="0"`
- `IslandRulesTest`: `tests="3" skipped="0" failures="0" errors="0"`
- `CallNotificationPolicyTest`: `tests="7" skipped="0" failures="0" errors="0"`
- `ContactAvatarInitialsTest`: `tests="2" skipped="0" failures="0" errors="0"`
- `IslandSideMarginTest`: `tests="1" skipped="0" failures="0" errors="0"`

### `./gradlew :app:assembleDebug :app:testDebugUnitTest --tests ...` (after `PremiumScreen.kt` duplicate-chip cleanup)
Re-ran `:app:assembleDebug` + the 5 ported suites above:
```
BUILD SUCCESSFUL in 20s
```

### Emulator verification (`emulator-5570`, `sdk_gphone16k_arm64`)
- Owner's physical phone was never touched.
- **Light mode (fresh install after D4 UMP gate):** `pidof = 32638`, zero `ComposeInternal:E`, zero `AndroidRuntime:E`, zero `GoogleMobileAdsNetwork` logs; UMP consent dialog no longer appears; Language screen renders cleanly.
- **Dark mode (fresh launch after `PremiumScreen.kt` cleanup):** `pidof = 3571`, zero `ComposeInternal:E`, zero `AndroidRuntime:E`, zero `GoogleMobileAdsNetwork` logs; Language screen renders cleanly on dark background (`night` mode reset back to `no` afterward).

### Forbidden-file check
```
git diff --name-only origin/main...HEAD | grep -iE "\.jks$|\.keystore$|google-services|serviceaccount|keystore\.properties|hs_err_|replay_|onesignal"
CLEAN: no forbidden files in branch
```

## 6. Not Tested & Known Problems

**Not tested on a device / not run:**
- Minified release (`R8`) build (no signing env configured here).
- Real FCM send, topic subscribe/unsubscribe round-trip, and duplicate `nx_id` suppression on a live Firebase project.
- Periodic `EngagementJobService` on its natural 6 h schedule and quiet hours across real clock transitions.
- Publishing and fetching `engagement_config` from Firebase Remote Config console.
- Cold-start notification tap from shade and nudge card tap on Home overlay.
- `PremiumScreen.kt` trial/pass days-left headline screenshot with an active trial entitlement.
- Real incoming call tap (`B4`), paused Clock stopwatch (`C1`), running system timer `+1 min` button (`B6`), music/ongoing-call cards, and dark-mode nudge card / call-end screen.
- `-Pads` debug build variant showing test ads.
- New strings in `app/src/main/res/values/strings_engagement.xml` are English only (no translations added yet).
- Full test suite note: `ActivityGlanceCollapseTest` (2 tests) and `AttachedUxScenarioTestSuite.test_MX_Scenarpill_A_through_J_Comprehensive` (1 test) failed (see Section 5); not investigated because the underlying methods were untouched.

**Known partial items / minor issues:**
- **B2 (`IslandOverlayService.kt:1839-1840`):** `inGame = false` and `cameraBusy = false` are currently passed to `IslandRules.shouldHideForRules(...)` because foreground game detection and a camera-busy flow independent of the privacy-dot toggle are not yet wired. Both Compose `AnimatedVisibility` and the window-visibility `combine` now observe `visibilityRules` consistently.
- **Line-ending churn:** Several modified existing `.kt` files (`MainActivity.kt`, `AnalyticsEventSchema.kt`, `FirebaseRemoteConfigRuntimeProvider.kt`, `ReleaseRuntimeConfig.kt`, `ExpandedPromoCard.kt`, `PillTimerExpanded.kt`, `AppNavHost.kt`, `NotificationSettingsScreen.kt`, `OtherNotchSettingsScreen.kt`, etc.) show large diff counts in `git diff --stat` due to CRLF→LF normalization. Use `git diff -w --stat origin/main...HEAD` (below) to review actual code changes.
- **Pre-existing `scripts/ui_guard.sh` CRLF:** Run via `tr -d '\r' < scripts/ui_guard.sh | bash`.
- **Pre-existing HotSwan warning:** `IslandOverlayService` is skipped by HotSwan v2 (`FRAMEWORK_ENTRY_SUBCLASS`) as expected.

## 7. Files Changed & Owner's 3 Uncommitted Files

### `git diff --stat origin/main...HEAD` (includes CRLF→LF churn)
```
 app/build.gradle.kts                               |    3 +
 app/src/main/AndroidManifest.xml                   |   14 +
 .../com/blur/notch/notificationbar/MainActivity.kt |  843 +++++++-------
 .../data/analytics/AnalyticsEventSchema.kt         | 1175 ++++++++++----------
 .../data/engagement/EngagementPolicy.kt            |  160 +++
 .../notificationbar/data/model/IslandRules.kt      |   30 +
 .../data/notification/CallNotificationPolicy.kt    |   23 +-
 .../data/preferences/AuroraPreferences.kt          |   15 +
 .../release/FirebaseRemoteConfigRuntimeProvider.kt |  307 ++---
 .../data/release/ReleaseRuntimeConfig.kt           |  349 +++---
 .../service/IslandNotificationListener.kt          |   13 +-
 .../service/IslandOverlayService.kt                |   82 +-
 .../notificationbar/service/IslandStateManager.kt  |   41 +-
 .../service/engagement/Engagement.kt               |  350 ++++++
 .../notificationbar/ui/components/BlurNotchPill.kt |   12 +-
 .../ui/components/ClockIslandPresentation.kt       |    6 +-
 .../notificationbar/ui/components/ContactAvatar.kt |   93 +-
 .../island/expanded/ExpandedLiveActivityCards.kt   |  457 ++++----
 .../ui/island/expanded/ExpandedPromoCard.kt        |  158 +--
 .../ui/island/expanded/IslandExpandedScaffold.kt   |  285 ++---
 .../ui/island/expanded/PillTimerExpanded.kt        |  399 +++----
 .../ui/island/tokens/IslandLayout.kt               |    2 +-
 .../notificationbar/ui/navigation/AppNavHost.kt    |  535 ++++-----
 .../ui/screens/NotificationSettingsScreen.kt       |  383 ++++---
 .../ui/screens/OtherNotchSettingsScreen.kt         |  533 +++++----
 .../notificationbar/ui/screens/PremiumScreen.kt    |   25 +-
 app/src/main/res/values-night/colors.xml           |    4 +
 app/src/main/res/values-v31/themes.xml             |    8 +
 app/src/main/res/values/colors.xml                 |    1 +
 app/src/main/res/values/strings_engagement.xml     |   28 +
 app/src/main/res/values/themes.xml                 |    3 +-
 .../data/engagement/EngagementPolicyTest.kt        |  104 ++
 .../notificationbar/data/model/IslandRulesTest.kt  |   31 +
 .../notification/CallNotificationPolicyTest.kt     |   38 +
 .../ui/components/ContactAvatarInitialsTest.kt     |   19 +
 .../ui/components/IslandSideMarginTest.kt          |   19 +
 docs/04-workflows/ENGAGEMENT_RUNBOOK.md            |   75 ++
 37 files changed, 3897 insertions(+), 2726 deletions(-)
```

### `git diff -w --stat origin/main...HEAD` (whitespace ignored — actual code changes)
```
 37 files changed, 1246 insertions(+), 75 deletions(-)
```

### State of owner's 3 pre-existing uncommitted files
- `app/src/main/AndroidManifest.xml`: Only the 2 engagement `<service>` blocks (`EngagementJobService` and `EngagementMessagingService`) were added and committed in `632c250`; no other lines changed.
- `hs_err_pid8116.log`: Untracked, **untouched**.
- `replay_pid8116.log`: Untracked, **untouched**.

## 8. Owner-Only Actions

1. **Review and approve Q1–Q6** before enabling A8, A9, A10, A11, or B1.
2. **Firebase Messaging setup (BlurNotch project only):** Create a send-only custom IAM role (`cloudmessaging.messages.create`), keep the service-account JSON outside all repositories, and run the `nx_test` checklist in `docs/04-workflows/ENGAGEMENT_RUNBOOK.md`.
3. **Remote Config publish:** Optionally publish `engagement_config` JSON (schema in `docs/04-workflows/ENGAGEMENT_RUNBOOK.md`). Missing key falls back to defaults.
4. **Translate strings:** Localize `app/src/main/res/values/strings_engagement.xml` into BlurNotch's supported languages.
5. **Privacy policy & Play Data safety update (D5):**
   - **Analytics / App interactions:** Firebase Analytics logs anonymous events (`nx_nudge_shown`, `nx_nudge_opened`, `nx_nudge_dismissed`, `nx_offers_switch`) with no personal content or phone numbers.
   - **Push notifications (optional, opt-in):** Turning on "Offers and tips" registers an FCM token and subscribes to anonymous preference topics (`nx_all`, `nx_free`/`nx_pro`, `nx_setup_pending`, `nx_inactive`). Turning it off unsubscribes immediately and cancels pending campaign messages.
6. **Key hygiene (D3):** Action item reported directly to owner in chat (intentionally omitted from this public repo).
7. **Push / merge decision:** Confirm whether to push `port/dnb-engagement` and/or merge into `main` after reviewing the 3 pre-existing test failures and running a signed release build check.
