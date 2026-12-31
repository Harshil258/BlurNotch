# Antigravity Handover — BlurNotch `port/dnb-engagement` (Goal 3 Final)

Updated 2026-12-31 after Review 2 and Goal 3 fixes + emulator evidence.

## 1. Branch, Base Commit, and Commits

- **Target repository:** `Harshil258/BlurNotch` (public)
- **Branch:** `port/dnb-engagement` (NOT pushed, NOT merged to `main`)
- **Local base:** `3a5cfbc`
- **Remote base (`origin/main` / `v1.6-hotfix`):** `70393da`
- **Diff stat (`git diff --shortstat 3a5cfbc HEAD`):** `51 files changed, 2540 insertions(+), 112 deletions(-)` *(prior to this final handover update)*

Goal 3 commits (on top of `bf44be4`):

| Hash | Subject |
| :--- | :--- |
| `7a927fd` | B2: keep privacy indicator dot visible with camera/game/landscape rules (D-162) |
| `73ea9f0` | B3: gate welcome card on WelcomeGate (homeReached + camera alignment finished) |
| `8411047` | chore: restore LF line endings on PrivacyIndicatorMonitor.kt |
| `c7c28c8` | A2: delete FCM token independently of unsubscribe and retry offline from scheduled job |
| `6bd8eca` | fix: register dismiss early, cancel on action, wrap 90-char nudge body & restore HANDOFF notes |
| `181876f` | fix: prevent CameraAlignment reopening before DataStore clears pending flag |

Earlier branch commits (`507518b` .. `bf44be4`): `507518b` C1, `dadd52e` C2, `9dda442` C3, `981b278` D4, `8e88acd` B9, `632c250` A1–A6, `84e0dd3` A13, `969de2f` B2/B3/B4/B6/A4, `9fefcdf` C5/B8, `0cb9214` handover v1, `a3c76a4` LF restore (9 files), `dec4739` B2 signals, `982cc14` B3 observable `homeReached`, `6962be4` A4 guards/D-86/dismiss, `2ef562f` A2 auto-init off, `53b3f18` unresolved entitlement guard, `9622f8b` 5 translations, `9772419` A5 Home card, `6afc447` B8 D-156 test, `75f671d` C1 `parseMetricTime`, `c17346c` A6 send script, `5bd8b7e` `shellWidth` + Roborazzi test, `b813521` capsule wrap, `bf44be4` docs/D-161.

## 2. "Done When" Results (Exact Commands & Output)

1. **`bash ./gradlew :app:testDebugUnitTest :app:assembleDebug --console=plain --continue --no-daemon`**
   - `:app:assembleDebug` **succeeded**.
   - `:app:testDebugUnitTest`: **`928 tests completed, 2 failed, 10 skipped`** — only the two pre-existing `ActivityGlanceCollapseTest` failures (`ActivityGlanceCollapseTest.kt:104` and `:125`) that Review 2 confirmed also fail on `3a5cfbc` in full runs and pass standalone.
2. **Camera privacy dot test (H1 / D-162):**
   - `IslandRulesTest.cameraAndMicPrivacyDotsSurviveDefaultRulesAndInGame` fails if `PRIVACY_INDICATOR` is hidden when `cameraBusy = true` with default rules, when `inGame = true`, or when locking from a game. Passed in the run above.
3. **Welcome gate tests (H2 / B3):**
   - `WelcomeGateTest.doesNotMarkOrPostWhileCameraAlignmentIsPendingOrActive` fails if welcome is marked shown or posted while `alignmentPending = true` or `calibrationActive = true`.
   - `WelcomeGateTest.doesNotMarkOrPostUntilHomeReachedBecomesTrue` fails if the `homeReached` gate is removed.
   - `WelcomeGateTest.abortsWithoutPostingIfWelcomeAlreadyShown` checks idempotency. All 3 passed in the run above.
   - `IslandOverlayService.showWelcomeOnce()` delegates directly to `WelcomeGate.awaitAndPostWelcome(...)`.
4. **`PrivacyIndicatorMonitor.kt` LF restore (M2):**
   ```
   git diff --stat 3a5cfbc HEAD -- app/src/main/java/com/blur/notch/notificationbar/service/monitors/PrivacyIndicatorMonitor.kt
    .../service/monitors/PrivacyIndicatorMonitor.kt | 10 +++++++++-
    1 file changed, 9 insertions(+), 1 deletion(-)
   git diff --ignore-space-at-eol --stat 3a5cfbc HEAD -- app/src/main/java/com/blur/notch/notificationbar/service/monitors/PrivacyIndicatorMonitor.kt
    .../service/monitors/PrivacyIndicatorMonitor.kt | 10 +++++++++-
    1 file changed, 9 insertions(+), 1 deletion(-)
   grep -c $'\r' app/src/main/java/com/blur/notch/notificationbar/service/monitors/PrivacyIndicatorMonitor.kt
   0
   ```
5. **`bash ./gradlew :app:recordRoborazziDebug --tests "com.blur.notch.notificationbar.screenshot.EngagementScreenshotTest" :app:minifyReleaseWithR8 --console=plain --no-daemon`**
   - **`BUILD SUCCESSFUL in 1m 21s`** (both Roborazzi and R8 minification succeeded).
   - Inspected `app/build/outputs/roborazzi/engagement/nudge_dark.png`: full 90-char body (`"Pin your favorite toggles, apps, and contacts just one quick tap away from the island bar."`) renders across 2 clean lines with **zero truncation**.
6. **Emulator evidence (`emulator-5570`, `sdk_gphone16k_arm64`)** — all saved outside repo at `/Users/harshil/.gemini/antigravity/brain/28a35c29-9581-466e-a787-21866e116d98/scratch/goal3_emu/` (every screenshot listed below was opened and visually inspected before naming):
   - **Fresh install & FCM off (`02_switch_off_prefs.txt`, `e02_setup_ready.png`):**
     - `engagement.xml`: only `last_open` (no `offers_tips_on`, no `topics`).
     - `com.google.firebase.messaging.xml`: `<boolean name="auto_init" value="false" />`.
     - `no_backup/`: no `com.google.android.gms.appid-no-backup` token file.
   - **Welcome gate & CameraAlignment fix (`e03_alignment_no_welcome.png`, `e03_alignment_prefs.txt`, `e04_welcome_card_LIVE.png` (misnamed: it shows Home with a 0:05 timer, no welcome card), `e04_welcome_prefs.txt`, `e05_welcome_card_REAL.txt`, `e05_welcome_card_REAL.png`):**
     - During `CameraAlignmentScreen`, DataStore shows `setup_done`, `camera_alignment_pending`, `home_reached` — **`welcome_popup_shown` absent**.
     - After tapping **Looks right**, `CameraAlignmentScreen` closed immediately (fixed by `181876f`) and landed on Home (`e04_welcome_card_LIVE.png`).
     - After the emulator's live `0:05` timer cleared, `welcome_popup_shown` persisted in exact order `home_reached → camera_alignment_seen → welcome_popup_shown` (`e05_welcome_card_REAL.txt`).
     - **Not captured on screen (honest gap):** `e05_welcome_card_REAL.png` was taken after the script's 19 s total elapsed delay, so the 12 s Welcome card had already auto-closed before the screenshot fired.
   - **Offers ask card on Home + denied permission state (`e06c_offers_scrolled.png`, `n01_perm_prompt.png`, `n02_offers_denied_blocked.png`, `n02_offers_denied.txt`):**
     - `e06c_offers_scrolled.png`: inline `"Get occasional setup tips?"` card (`Not now` / `Turn on`) clearly visible on Home.
     - `n01_perm_prompt.png`: real Android 13+ notification permission dialog after tapping **Offers and tips**.
     - `n02_offers_denied_blocked.png` & `n02_offers_denied.txt`: after tapping **Don't allow**, switch stays **OFF**, subtitle reads `"Notifications are blocked in system settings."`, `offers_tips_on=false`, `auto_init=false`.
   - **Camera privacy dot live (`c03_camera_dot_REAL.png`, `c03_camera_dot_REAL.txt`):**
     - Emulator Camera viewfinder open with active `CameraDeviceClient[1]` (`CONNECT device 1 client for package com.android.camera2 (PID 2774)`).
     - `c03_camera_dot_REAL.png`: green camera privacy dot visible at the top inside BlurNotch's island (`Window #2` `540x115`), no other island content.
     - **Games rule (`CATEGORY_GAME`):** **Not tested on emulator** — zero `CATEGORY_GAME` apps are installed on `emulator-5570` (verified by `IslandRulesTest`).
   - **FCM switch OFF → ON → OFF online → OFF offline (`f02_on_online.txt`, `f03_off_online.txt`, `f04_off_offline.txt`, `f05_retry_online.txt`):**
     - **ON online (`f02_on_online.txt`):** `offers_tips_on=true`, `auto_init=true`, `token_delete_pending=false`, `com.google.android.gms.appid-no-backup` created.
     - **OFF online (`f03_off_online.txt`):** `offers_tips_on=false`, `auto_init=false`, `token_delete_pending=true` (deletion did not complete within timeout on emulator, so retry flag remained set!).
     - **OFF offline (`f04_off_offline.txt`, Wi-Fi & mobile data disabled):** `offers_tips_on=false`, `auto_init=false`, `token_delete_pending=true`, and `topics` (`nx_all`, `nx_pro`, `nx_test`) preserved for retry.
     - **Online retry (`f05_retry_online.txt`, after network restored + forced job `47201`):** `token_delete_pending` and `topics` still present (cause: a bug, not the emulator. `await()` on a successful `Task<Void>` returns null, so success was never recorded; fixed after this run in `Engagement.completes`).
   - **Real shade tap with app killed (`s01_shade_notif.png`, `s01_shade_notif.txt`, `s02_after_real_shade_tap.png`, `s02_real_shade_tap_logcat.txt`):**
     - Killed app PID `28756` (`kill -9`) leaving notification `id=47200` in the shade.
     - Tapped the real shade notification at `(500, 1400)` → `s02_real_shade_tap_logcat.txt` records `nx_nudge_opened(nudge=goal3_shade_tap)` and `screen_view(subscreen_quickcontrol)`; `s02_after_real_shade_tap.png` shows **Quick controls**.
   - **Real swipe-away in shade (`s03_before_swipe.png`, `s03_after_swipe.png`, `s03_swipe_dismiss_logcat.txt`):**
     - `s03_before_swipe.png`: `Try Quick Controls` visible in shade under **Silent**.
     - Swiped right `(250, 1400 → 1200, 1400)` → `s03_after_swipe.png` shows it removed.
     - `s03_swipe_dismiss_logcat.txt`: `FA-SVC: name=nx_nudge_dismissed, params=... nudge=goal3_swipe_test`.
7. **`git status --short`:** only the owner's two untouched untracked `*.log` files (`hs_err_pid8116.log`, `replay_pid8116.log`).

## 3. Task 7 (A7) & Other Honest Gaps
- **A7 (per-row Pro sheet screenshot gallery):** **Not done** — code wiring verified across `StyleStudioScreen`, `StyleEditorScreen`, `StyleTrialHost`, `QuickControlScreen`, `SoundSettingsScreen`, `UnlockAnimationRows`, `CallSettingsScreen`, `SettingsVaultScreen`, and `HomeMonetization`, but per-row screenshots were not captured.
- **Not tested on emulator/device:** Welcome card visible in-frame (auto-closed before `e05` screencap), game-app hiding (`no CATEGORY_GAME app installed`), live FCM server push via `scripts/send_engagement_campaign.py` against `nx_test`, real incoming call (`B4`), live paused stopwatch (`C1`), live `+1 min` timer (`B6`), signed release APK install, and confirming Play Services clears `token_delete_pending=false` on a device with full GMS connectivity.
- **Deferred:** `B5` (notification card source row and actions) and Q1–Q4 (`A8`–`A11`, `B1`).
- **Low item kept as-is:** `postWelcome()` duration remains `12_000L` (matching the original B3 brief).

## 4. Open Owner Decisions
1. Check your own copy of `AndroidManifest.xml` for the pre-existing uncommitted edit from before the first run.
2. Confirm D-86 (`islandTipsEnabled` currently `false`, all nudges notification-only).
3. Decide Q1, Q2, Q3 (`A10`, `A9`, `A8`), Q4 (`B1`), and whether to do or drop `B5`.
4. Confirm whether 7-day trial users should count as Pro for sales messages (currently they do).
5. Approve push / merge of `port/dnb-engagement` into `main`.
6. Key hygiene warning (`D3`) was reported directly to the owner outside this public repository.
