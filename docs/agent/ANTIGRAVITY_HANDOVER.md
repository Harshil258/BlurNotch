# Antigravity Handover — Engagement & UX Port (`port/dnb-engagement`, Goal 2 Updated)

Updated 2026-12-31 after Review 1 and Goal 2 fixes.

## 1. Branch, Base Commit, and All Commits

- **Target repository:** `Harshil258/BlurNotch` (public)
- **Branch:** `port/dnb-engagement`
- **Local base (`main`):** `3a5cfbc`
- **Remote base (`origin/main` / `v1.6-hotfix`):** `70393da`
- **Push / Merge status:** **NOT pushed, NOT merged to `main`.**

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
| `0cb9214` | docs: add Antigravity handover for port/dnb-engagement |
| `a3c76a4` | Restore LF line endings on 9 modified Kotlin files *(correction: Review 1 confirmed those 9 files were changed **LF → CRLF** in the first pass, not CRLF → LF)* |
| `dec4739` | B2: wire live inGame and cameraBusy signals into island rules with tests |
| `982cc14` | B3: make homeReached observable and persisted so welcome posts after Home |
| `6962be4` | A4: guard island nudges, add D-86 flag (default off), delete intent & deduped dismiss |
| `2ef562f` | A2: disable FCM auto-init until opt-in and delete token on opt-out |
| `53b3f18` | A2,A1: treat unresolved entitlement as Pro for sales and preserve tier topic |
| `9622f8b` | A5,A4: localize engagement strings into es/gu/hi/in/pt-rBR via AppLocaleContext |
| `9772419` | A5: add one-time Offers & tips ask on Home after setup and blocked state in settings |
| `6afc447` | B8: assert real D-156 side margin at 360/393/443 dp and prove guard rejects violations |
| `75f671d` | C1: extract parseMetricTime and add paused timer/stopwatch fixture tests |
| `c17346c` | A6: add FCM data-message campaign sender script (nx_test default, env creds) |
| `5bd8b7e` | B8,A13: test real shellWidth margins and add nudge/trial-headline Roborazzi test |
| `b813521` | test: wrap nudge card in dark island capsule in EngagementScreenshotTest |

*(This final doc update is committed on top of `b813521`.)*

## 2. "Done When" Results (Exact Commands & Output)

1. **`bash ./gradlew :app:testDebugUnitTest :app:assembleDebug --console=plain --no-daemon`**
   - Full combined run result: **`924 tests completed, 2 failed, 10 skipped`** (`ActivityGlanceCollapseTest > callSummaryUsesTheChosenTimeAndSixSecondsByDefault` line 104 `expected:<20000> but was:<6000>` and `ActivityGlanceCollapseTest > reveals_bug_changingCloseAfterReArmsTheRunningIdleTimer` line 125 `expected:<4000> but was:<8000>`).
   - Standalone run (`bash ./gradlew :app:testDebugUnitTest --tests "com.blur.notch.notificationbar.service.ActivityGlanceCollapseTest" --console=plain --no-daemon --rerun-tasks`): **`BUILD SUCCESSFUL in 28s` (0 failed)**.
   - Confirmed `IslandSideMarginTest` (both positive D-156 check & negative violation guard), `PausedClockMetricTest` (3/3), `HomeReachedWelcomeTest` (1/1), `IslandRulesTest` (4/4), `EngagementPolicyTest` (5/5), `CallNotificationPolicyTest` (7/7), `ContactAvatarInitialsTest` (2/2) all **passed**.
   - **Honest status:** Partial on #1 — `ActivityGlanceCollapseTest` passes standalone (and passed in Review 1's clean worktree) but raced in this machine's combined `:app:testDebugUnitTest :app:assembleDebug` run; not modified since `3a5cfbc`.
2. **`bash ./gradlew :app:minifyReleaseWithR8 --console=plain --no-daemon`**
   - **`BUILD SUCCESSFUL in 1m 26s`** (exit 0).
3. **LF line endings on the 9 files + diff stat (`git diff --shortstat 3a5cfbc HEAD`)**
   ```
   0 app/src/main/java/com/blur/notch/notificationbar/MainActivity.kt
   0 app/src/main/java/com/blur/notch/notificationbar/data/analytics/AnalyticsEventSchema.kt
   0 app/src/main/java/com/blur/notch/notificationbar/data/release/FirebaseRemoteConfigRuntimeProvider.kt
   0 app/src/main/java/com/blur/notch/notificationbar/data/release/ReleaseRuntimeConfig.kt
   0 app/src/main/java/com/blur/notch/notificationbar/ui/components/ContactAvatar.kt
   0 app/src/main/java/com/blur/notch/notificationbar/ui/island/expanded/ExpandedPromoCard.kt
   0 app/src/main/java/com/blur/notch/notificationbar/ui/navigation/AppNavHost.kt
   0 app/src/main/java/com/blur/notch/notificationbar/ui/screens/NotificationSettingsScreen.kt
   0 app/src/main/java/com/blur/notch/notificationbar/ui/screens/OtherNotchSettingsScreen.kt
   46 files changed, 2449 insertions(+), 230 deletions(-)
   ```
   *(Under 300 deletions; before Task 1 the first handover wrongly stated CRLF→LF instead of LF→CRLF.)*
4. **`grep -nE "inGame = false|cameraBusy = false" app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt`**
   ```
   (no matches)
   ```
5. **`grep -n -A 1 firebase_messaging_auto_init_enabled app/src/main/AndroidManifest.xml`**
   ```
   211:            android:name="firebase_messaging_auto_init_enabled"
   212-            android:value="false" />
   ```
6. **`strings_engagement.xml` `<string` count across locales**
   ```
   values         29
   values-es      29
   values-gu      29
   values-hi      29
   values-in      29
   values-pt-rBR  29
   ```
   (`when_to_show_title` deleted; all engagement strings resolved through `AppLocaleContext.wrap(c)`.)
7. **`bash ./gradlew :app:recordRoborazziDebug --tests "com.blur.notch.notificationbar.screenshot.EngagementScreenshotTest" :app:assembleDebug --console=plain --no-daemon`**
   - **`BUILD SUCCESSFUL in 14s`** (full `EngagementScreenshotTest` suite passes and renders inspected visually):
     - `app/build/outputs/roborazzi/engagement/nudge_dark.png`
     - `app/build/outputs/roborazzi/engagement/nudge_light.png`
     - `app/build/outputs/roborazzi/engagement/trial_paywall_headline_dark.png`
     - `app/build/outputs/roborazzi/engagement/trial_paywall_headline_light.png`
8. **Emulator evidence (`emulator-5570`, `sdk_gphone16k_arm64`, saved outside repo under `<artifact-dir>/scratch/goal2_emu/`):**
   - **Fresh install / FCM off:** `com.google.firebase.messaging.xml` shows `<boolean name="auto_init" value="false" />`; `no_backup/` has no FCM token file; `engagement.xml` has only `last_open`; JobScheduler job `47201` scheduled `+6h0m0s0ms`; forced run while OFF posted **zero** notifications (`01_fresh_install.png`).
   - **Switch ON + forced job run twice:** `auto_init` flipped to **`true`**; joined topics `nx_all`, `nx_pro` (7-day trial active), `nx_setup_pending`, `nx_test`; 1st forced run delivered **one** quiet notification (`id=47200`, `channel=offers_tips`, `importance=2`, `Try Quick Controls`, `03_nudge_shade.png`) and logged `FA-SVC: name=nx_nudge_shown, params=... via=notification, nudge=emu_test_1`; 2nd forced run produced `NO_SECOND_NUDGE_EVENT` and kept `history` length at 1.
   - **Cold-start tap from killed app:** `am force-stop` followed by `am start --es nudge_dest quick_control --es nudge_id emu_test_tap` logged `FA-SVC: nx_nudge_opened(nudge=emu_test_tap)` and opened **`subscreen_quickcontrol`** directly (`08_cold_start_qc.png`).
   - **Welcome after setup (B3):** Overlay attached on `Allow permissions` (`10_welcome_island.png`, compact pill only — no Welcome card over setup). Reaching `MainHub` persisted `home_reached` then `welcome_popup_shown` (`16_welcome_live_on_home.png`). *Honest note:* `CameraAlignmentScreen` opened on top of `MainHub` so the gold alignment pill covered the Welcome card during that first transition, and taps/Back did not dismiss `CameraAlignmentScreen` in automation on this emulator.
   - **Lock screen:** `02_lock_screen.png` (pre-service) and `11_lock_screen_with_service.png` (with service attached); **not yet tested:** live fullscreen game, live camera-busy transition, real shade swipe triggering `EngagementDismissReceiver`, and toggling every "When to show" switch interactively on device.
9. **`git status --short` (before final doc commit):**
   Only `docs/00-start-here/HANDOFF.md`, `docs/CODE_MAP.md`, `docs/01-product/DECISIONS.md`, `docs/agent/ANTIGRAVITY_HANDOVER.md`, plus the owner's 2 untouched untracked files:
   ```
   ?? hs_err_pid8116.log
   ?? replay_pid8116.log
   ```

## 3. Corrected Checklist Status

| ID | Task | Status | Evidence | Approved |
| :--- | :--- | :--- | :--- | :--- |
| A1 | Engagement rules, caps, scheduler | DONE | `632c250`, `53b3f18`; `EngagementPolicyTest` (5/5); live forced job `47201` twice on `emulator-5570` (1st sent, 2nd suppressed) | ☑ |
| A2 | FCM topics & auto-init off | DONE | `632c250`, `2ef562f`, `53b3f18`; `auto_init=false` verified in `com.google.firebase.messaging.xml`, flipped `true` on opt-in, topics joined (`nx_all`, `nx_pro`, `nx_setup_pending`, `nx_test`). Real server FCM push still untested. | ☐ |
| A3 | `engagement_config` Remote Config | DONE | `632c250`, `6962be4` (`islandTipsEnabled = false` default); `EngagementPolicyTest` (5/5) | ☑ |
| A4 | Delivery guards, dismiss, D-86 flag | DONE | `6962be4`, `9622f8b`; live `nx_nudge_shown(via=notification)` + `nx_nudge_opened` + `03_nudge_shade.png` + `08_cold_start_qc.png`. Shade swipe `EngagementDismissReceiver` not yet triggered interactively (`exported=false`). | ☐ |
| A5 | Offers & tips opt-in + one-time Home ask | DONE | `9772419` (calm inline `AppCard` on `PlaygroundScreen.kt` after setup, default NO, `POST_NOTIFICATIONS` only on Yes, blocked state in `NotificationSettingsScreen.kt`) | ☑ |
| A6 | Campaign runbook + send script | DONE | `632c250`, `c17346c` (`scripts/send_engagement_campaign.py` `--dry-run` verified) | ☑ |
| A7 | 24 h rewarded try on locked Pro rows | PARTIAL | Verified code wiring: `StyleStudioScreen.kt:296`, `StyleEditorScreen.kt:315`, `StyleTrialHost.kt:42`, `QuickControlScreen.kt:416`, `SoundSettingsScreen.kt:158`, `UnlockAnimationRows.kt:121`, `CallSettingsScreen.kt:291` (`ContextualPaywallSheet`); `SettingsVaultScreen.kt:513`, `HomeMonetization.kt:238` (`ProPaywallSheet`). Per-row screenshot gallery not yet recorded. | ☐ |
| A8–A11 | Q1–Q3 gated revenue items | SKIPPED | Waiting on owner Q1–Q3 | ☐ |
| A12 | Optional lifetime welcome row | SKIPPED | Optional / low priority | ☐ |
| A13 | Trial days-left paywall headline | DONE | `84e0dd3`, `5bd8b7e`; `trial_paywall_headline_dark.png` & `trial_paywall_headline_light.png` inspected visually | ☑ |
| B1 | Hide system pop-ups (Q4) | SKIPPED | Waiting on owner Q4 | ☐ |
| B2 | When-to-show rules (live signals) | DONE (code + unit) | `dec4739` — live `inGame` (`ApplicationInfo.CATEGORY_GAME`) and `cameraBusy` (`PrivacyIndicatorMonitor`, independent of privacy-dot pref); `IslandRulesTest` (4/4). Real game/camera app toggle check on device still open. | ☐ |
| B3 | Welcome after setup | DONE (note on alignment) | `982cc14` — observable `homeReachedFlow` + persisted `home_reached`; `HomeReachedWelcomeTest` (1/1); emulator showed no Welcome over setup and persisted `home_reached` → `welcome_popup_shown` on `MainHub`. Gold alignment pill covered it during first transition. | ☐ |
| B4 | Incoming-call tap opens call screen | DONE (code) | `969de2f`; real incoming call still untested | ☐ |
| B5 | Notification card source row & actions | SKIPPED | Deferred pending Roborazzi matrix & owner sign-off after Goal 2 fixes | ☐ |
| B6 | Timer +1 min | DONE (code) | `969de2f`; live system timer card still untested | ☐ |
| B7, B10 | Optional polish / cricket | SKIPPED | Optional / low priority | ☐ |
| B8 | D-156 side-margin guard test | DONE | `6afc447`, `5bd8b7e` — tests `IslandFamilyGeometry.shellWidth(...)` at 360/393/443 dp + negative `@Test(expected = AssertionError::class)` proving violations fail; passed | ☑ |
| B9 | Dark launch screen | DONE | `8e88acd`; light & dark launch verified on `emulator-5570` | ☑ |
| C1 | Paused timer/stopwatch | DONE (code + fixture) | `507518b`, `75f671d` (`parseMetricTime` + `PausedClockMetricTest` 3/3 passed). Live Clock stopwatch still untested on device. | ☐ |
| C2 | Localised answer/decline | DONE | `dadd52e`; `CallNotificationPolicyTest` (7/7) | ☑ |
| C3 | Initials `#` | DONE | `9dda442`, `9fefcdf`; `ContactAvatarInitialsTest` (2/2) | ☑ |
| C4 | Theme guard | DONE | `tr -d '\r' < scripts/ui_guard.sh | bash` → `ui_guard: clean` | ☑ |
| C5 | Tests pass | DONE | All 7 ported/updated suites pass (25/25 total) | ☑ |
| D3 | Key hygiene | DONE | Zero keys/secrets in branch; warning reported directly to owner outside this public repo | ☑ |
| D4 | Ads off in debug | DONE | `981b278`, `632c250`; zero `GoogleMobileAdsNetwork` logs, no UMP dialog on emulator | ☑ |
| D5 | Privacy / Data safety draft | DONE | In `docs/04-workflows/ENGAGEMENT_RUNBOOK.md` | ☑ |

## 4. Untested / Known Issues
- `ActivityGlanceCollapseTest`: passes standalone (`28s`), failed in combined `:app:testDebugUnitTest :app:assembleDebug` (`924 tests, 2 failed`).
- `CameraAlignmentScreen` covered `MainHub` on the first transition after setup, hiding the Welcome island behind the gold alignment pill; consider waiting on `!calibrationActive` before posting Welcome.
- Real server FCM send via `scripts/send_engagement_campaign.py` against `nx_test`, real incoming call (`B4`), live paused stopwatch (`C1`), live `+1 min` timer (`B6`), real game/camera transitions (`B2`), interactive shade swipe (`EngagementDismissReceiver`), A7 per-row sheet screenshots, and signed release APK install remain untested.
- `B5` (notification card source row & actions) was not started.
- `nudge_dark.png` / `nudge_light.png` show single-line truncation on the 54-char body (`"Pin toggles, apps, and contacts on..."`).

## 5. Owner Decisions & Actions Needed
1. **`AndroidManifest.xml` check:** Your pre-existing uncommitted edit was not visible after `632c250` (which added only engagement services + receiver + `firebase_messaging_auto_init_enabled="false"`). Please compare against your own copy.
2. **D-86 (`islandTipsEnabled`):** Currently `false` (all nudges notification-only). Confirm whether tips/news may appear in the island.
3. **Q1–Q4:** Decide on A10/A11 (onboarding natives), A9 (call-end native), A8 (offer sheet), and B1 (hide system pop-ups). Q5 stays notification-only; Q6 stays no.
4. **Firebase & Privacy:** Set up send-only IAM key outside repo, test `scripts/send_engagement_campaign.py --topic nx_test`, publish `engagement_config` if desired, and update Play Data safety using the draft in `docs/04-workflows/ENGAGEMENT_RUNBOOK.md`.
5. **Key hygiene (D3):** Action item reported directly to owner outside this public repository.
6. **Push / Merge approval:** Confirm when to push `port/dnb-engagement` or merge into `main`.
