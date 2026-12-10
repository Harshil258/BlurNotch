---
title: Facts
summary: Atomic numbered facts (one line each, with source) about the app, geometry, motion, behaviour and tooling. Grep by F-number or keyword and cite it.
tags: [facts, geometry, motion, behaviour, reference]
---
# Facts

> D-53 uses the 411 dp Pixel 9 design calibration as a ceiling. Smaller displays use a reduced shell and content scale. Available width still bounds the final shell. Historical reference measurements retain their original units and capture conditions.


**TL;DR:** One fact per line: `F-NNN | fact | source`. Code beats docs: when a doc number differs from code, the code value is listed and the doc value is marked superseded. Sizes are iOS pt at scale 1 (393-pt canvas); 1 pt is about 1 dp after `AppleIslandSpec.contentScale`. Last verified against source: 2026-11-18.

Sources: `AIS` = `AppleIslandSpec` in `app/src/main/java/com/blur/notch/notificationbar/ui/components/IslandFamilyGeometry.kt`; `IMS` = `IslandMorphSpec` in `ui/components/IslandMorph.kt`; `AM` = `ui/motion/AppMotion.kt`; `LRS` = [ISLAND_REFERENCE_LAYOUT_SPECS](02-design-reference/ISLAND_REFERENCE_LAYOUT_SPECS.md); `D-xx` = [DECISIONS](01-product/DECISIONS.md); ref video `NNNNNN` = `appleexample/AiMess_Video_1794824NNNNNN.mp4`.

## Identity and runtime

| ID | Fact | Source |
|---|---|---|
| F-001 | Kotlin package / namespace `com.blur.notch.notificationbar`; applicationId `com.blur.notch.notificationbar` (debug has no suffix). | `app/build.gradle.kts` |
| F-002 | minSdk 24, targetSdk 36, compileSdk 36. | `app/build.gradle.kts` |
| F-003 | The overlay is an `AccessibilityService` (`IslandOverlayService`) drawing a `TYPE_ACCESSIBILITY_OVERLAY` window with Compose. | `service/IslandOverlayService.kt` |
| F-004 | Notifications arrive through `IslandNotificationListener` (NotificationListenerService). | `service/IslandNotificationListener.kt` |
| F-005 | Single source of UI state: `IslandStateManager.currentState: StateFlow<IslandState>`, initial value `IslandState.Minimal`. | `service/IslandStateManager.kt` L83-84 |
| F-006 | `IslandState` has 17 variants; `LiveActivityKind` has 27 kinds; `IslandDemoState` has 76 entries. | `data/model/IslandState.kt`, `data/model/LiveActivityModels.kt`, `ui/components/BlurNotchPill.kt` |
| F-007 | `resolveOverlayDemoState(IslandState)` is the only runtime -> design mapping (used by service and debug fixtures). | `ui/components/IslandPresentationMapper.kt` |
| F-008 | Notification UX rules (tap, pager, mini-islands, idle-out) live in the pure reducer `IslandBehaviorEngine.reduce`. | `data/notification/IslandBehaviorEngine.kt` |
| F-009 | Logcat tag for engine traces is `IslandEngine`. | `service/NotificationDiagnostics.kt` |
| F-010 | Debug builds record every notification post/remove with extras to `/sdcard/Android/data/com.blur.notch.notificationbar/files/island_debug/notifications.jsonl` (rotates to `notifications.old.jsonl`). | `service/NotificationDebugRecorder.kt` |
| F-011 | The debug playground activity `com.blur.notch.notificationbar.playground.DynamicIslandPlaygroundActivity` is exported in debug only; extra `gallery_state=<IslandDemoState>` renders one state. | `app/src/debug/AndroidManifest.xml`, `DynamicIslandPlaygroundActivity.kt` |
| F-012 | Reference Android app = `com.dynamicisland.notchscreenview` 6.61, decompiled under `referenceapp/` (git-ignored, not committed). | [PARITY_REGISTER](03-parity-and-qa/PARITY_REGISTER.md) |

## Geometry (current tokens)

| ID | Fact | Source |
|---|---|---|
| F-020 | Pill height 36.67; idle width 125.33; all pills are true capsules (R = h/2, smoothing 0). | AIS, D-34 |
| F-021 | Island shell and content scale on smaller displays and stop growing at the approved 411 dp baseline. Physical width, cutout and companion budgets constrain final placement. | D-53, AppleIslandSpec |
| F-022 | Live compact width 218 (music, call, timer, navigation, delivery, flight, sports). | AIS `liveCompactWidth`; ref 215.8-218 |
| F-023 | Voice memo compact 220.5. | AIS; ref photo 23-22-03 |
| F-024 | Charging / low-battery wide alert 313 (ref pixels 313.2, video 479172). | AIS `wideAlertWidth` |
| F-025 | Ring alert 211 (ref 210.8, video 486215); Silent alert 249.6; Vibrate 232 (no iOS twin). | AIS |
| F-026 | Large ringer height 56; widths Silent 285 / Ring 258 / Vibrate 272. | AIS (v1 estimate) |
| F-027 | Recording-dot minimal / flashlight compact width 172 (ref 171.2-171.9). | AIS `recordingMinimalWidth`, LRS |
| F-028 | Timer split: main pill 160 + gap 7 + bubble = pill height (ref 160.7 / 7.2 / 35.8, video 439310). | AIS `splitMainWidth`, `splitGap` |
| F-029 | Timer/stopwatch expanded 374 x 86 capsule (ref 373.6 x 86.0, video 439310). | AIS `timerExpanded*` |
| F-030 | Timer expanded buttons 50 diameter at x 17.4, gap 11.3; digits cap 23.5, right pad 29.7. | LRS |
| F-031 | Alarm / firing timer card = 374 x 86, one row: 32-pt clock glyph at x 22, title + time on one baseline, 44-pt snooze "Zz" + 44-pt close, colour #EE8133. | LRS (ref 465525 f0340) |
| F-032 | Expanded banner width 369 (voice memo, screen recording, saved banners; ref height 83.3-83.9); expanded corner 44. | AIS `expandedWidth`, `expandedRadius` |
| F-033 | Flashlight card 241 x 348, R73, smoothing 0.8 (the shared clamp limits it to about 0.65). | AIS, D-34 |
| F-034 | Face ID card 145 x 148, R39, smoothing 0.8 (video 459052). | AIS |
| F-035 | Waist (empty base pill during content swaps) 135.5 (0.345 of screen). | AIS `waistWidth` |
| F-036 | HIG: compact wings 52.33 x 36.67 (393-pt screen); expanded 371 x 84-160; corner 44; minimal 36.67-45 wide. Apple-stated, we use measured 218/369 instead. | [APPLE_DYNAMIC_ISLAND_DESIGN_RULES](02-design-reference/APPLE_DYNAMIC_ISLAND_DESIGN_RULES.md) |
| F-037 | Compact pills that own their padding get 0 shell inset (music, timer, ringers incl. large, recording, flashlight, Face ID) or use `Wings(inset = 2.dp)` (charging, call, AirPods) so content sits about 13 pt from the edge. | LRS, `compactContentInset` in `DynamicIslandPill.kt` (~L555) |
| F-038 | Expanded layout contract (D-25): text inset 24, control inset 16, vertical 16, row gap 8, block gap 12, title 17, subtitle 13 at 60 %, controls 44/52, min height 84. | D-25, `ui/island/tokens/IslandLayout.kt` |
| F-039 | Reference measurement scale: video frames 384 px = 393 pt; emulator-5556 folded = 2.4375 px/dp x 1.094 scale. | LRS |
| F-040 | Size logs `M_*.txt` read heights about 10 % high (idle shows 41.3 vs real 37); measure settled frames by pixels instead. | LRS, `docs/02-design-reference/evidence/apple-video/` |

## Motion (current code)

| ID | Fact | Source |
|---|---|---|
| F-050 | Anticipation waist before every grow: width to 0.78x over 180 ms (`WAIST_RATIO`, `WAIST_MS`); ref 168 -> 132 pt in about 170 ms. | IMS, D-34 |
| F-051 | Grow: width spring k180 zeta 0.95; height spring k400 zeta 0.72 (height leads, about 4 % overshoot). | IMS `grow`, `growHeight` |
| F-052 | Collapse to idle: width dives to the waist over 280 ms (`COLLAPSE_DIVE_MS`), then reflates k200 zeta 0.8. | IMS `reflate` |
| F-053 | Shrink (T3): k247, width zeta 0.9, height zeta 1.0. | IMS `collapse`, `collapseHeight` |
| F-054 | Large ringer grow k300 zeta 0.56. | IMS `largeAlertGrow` |
| F-055 | Content: old content out in 40 ms at waist start; new content in over 65-85 % of a pill<->pill grow, 45-92 % for cards; blur radius (1 - alpha) x 10 dp, scale 0.95 -> 1. | IMS `WAIST_CONTENT_*`, `CARD_CONTENT_*` |
| F-056 | Press swell on the pill: scaleX 1.06, scaleY 1.10 (ref +6 % / +11 %). | ISLAND_ANIMATION_SPECIFICATIONS, D-12 |
| F-057 | `AppMotion`: islandSpring k195 z0.80 (T2), bubbleSplit k157.9 z0.75 (T6), bubbleMerge k300 z0.85 (T7), swipeSnapBack k246.7 z0.80 (T11), content k438.6 z1.0 (T1/T5). | AM |
| F-058 | App-wide tokens: pressSpring k600 z0.9, toggleSpring k500 z0.85, layoutSpring k380 z0.9, plus settleSpring, selectionSpring. | AM |
| F-059 | Show/hide: alpha 550 ms in, 50 ms out; reduced motion = 150 ms crossfade. | [PHASE_LOG](03-parity-and-qa/PHASE_LOG_2026-11-18.md) |
| F-060 | Grow waits 3 frames and reads the measured height (no two-step height jump); window relayout waits for T3 collapse to settle. | `IslandMorph.kt` (owner session notes, 2026-11-18) |
| F-061 | Apple spring -> Compose: stiffness = (2 pi / duration)^2, dampingRatio = 1 - bounce. | ISLAND_ANIMATION_SPECIFICATIONS section 1 |
| F-062 | Live Activity animations are capped at 2 s (Apple-stated). | ISLAND_ANIMATION_SPECIFICATIONS section 0 |

## Behaviour

| ID | Fact | Source |
|---|---|---|
| F-070 | Idle tap -> Quick Controls (UX-C01); 1 notification tap -> its detail inside the island (C02); 2+ -> newest-first horizontal pager (C03). | [UX flow](01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md) section 2 |
| F-071 | A new ordinary notification must not steal a card the user is reading; it becomes a mini-island child (C04/C11). | UX flow |
| F-072 | Close (x) removes from the island only; the Android shade is untouched by default (C06). | UX flow |
| F-073 | Compact notification pill idles back to idle after 5 s; queue kept; ongoing/live items exempt (D-32, supersedes A05/D-17). | D-32, `CompactIdleOutTest` |
| F-074 | Long press on a notification -> Quick Controls; idle long press -> app settings (D-01, D-33); long press on an activity -> expand it (D-02). | D-01, D-02, D-33 |
| F-075 | Quick Controls collapse after an action that leaves the screen and after torch off; torch on hands off to the flashlight card (glance 2000 ms, then compact). Tap or swipe down on the torch pill reopens the card (torch stays on); tap on the card turns the torch off and the island goes straight to idle; vertical drag on the card sets torch strength where the flash supports levels (Apple 446894). | D-33, D-35 |
| F-076 | Superseded by D-48. User-expanded activities stay open through ordinary updates. Automatic previews have their own scoped timeouts. | D-48 |
| F-077 | Same notification key + newer chat message counts as a new arrival (`isNewChatMessage`). | `IslandBehaviorEngine.kt` |
| F-078 | A firing alarm/timer outranks queued notifications (`outranksQueuedNotifications`). | `data/liveactivity/LiveActivitySurfacePolicy.kt` |
| F-079 | Android 17 Clock: a running timer is a MetricStyle / grouped non-ongoing notification with chronometer; a firing timer is `category=alarm` on channel "Firing" with Stop / Add 1 min actions. | device capture 2026-11-18, `evidence/notification-samples/` |
| F-080 | Measured in appleexample (2026-11-18): ringer full ~1.1-1.5 s, whole cycle ~2.0-2.2 s (486215); large ringer full ~1.0-1.2 s (387840); charging full ~0.7 s, cycle ~1.7 s (479172); Face ID square ~1 s (459052); flashlight card ~1.5-2.0 s before compact (446894). We use ringer 2100 ms, large ringer 1600 ms, charging 1700 ms, flashlight card 2000 ms (D-36). Supersedes "normal alerts hold 2.4 s". | [APPLE_DEVICE_RECORDING_RULES](02-design-reference/APPLE_DEVICE_RECORDING_RULES.md) G6 |
| F-081 | Live activity terminal linger: transfer done 2.5 s, failed 5 s, finished timer 5 s; non-transient activities auto-end 8 h after first post. | PHASE_LOG Phase 2/5 |
| F-082 | Presentation priority: privacy > user ownership > ringing call > alarm/timer/nav turn > user-expanded > ongoing indicators > transient preview > status HUD > idle. | UX flow section 7.4 |
| F-083 | Back key is not handled (overlay is non-focusable outside reply); swipe up / outside tap collapse instead (D-18). | D-18 |
| F-084 | In-app Face ID square (T11) and "Recording Saved" are skipped: Android exposes no signal (D-05, D-14). | D-05, D-14 |

## Environment and tooling

| ID | Fact | Source |
|---|---|---|
| F-090 | Automation emulator: `emulator-5556` = AVD `Pixel_10_Pro_Fold`. Never automate on the owner's phone `1A291FDEE004WJ`. | owner rule |
| F-091 | adb lives at `%LOCALAPPDATA%/Android/Sdk/platform-tools/adb.exe`; in Git Bash set `MSYS_NO_PATHCONV=1` before `adb pull /sdcard/...`. | owner session |
| F-092 | Fold emulator screenshots need a display id: `adb exec-out screencap -d <displayId> -p` (id used: 4619827551948147201, unverified on other AVDs). | session scripts |
| F-093 | Build once: `./gradlew :app:assembleDebug` or `:app:compileDebugKotlin`; do not run unit tests unless asked. | owner rule |
| F-094 | Parity scripts in `tools/island_parity/` have hard-coded input/output paths at the top; edit before running. | [TOOLS](05-tools/TOOLS.md) |

## Superseded numbers (do not use)

| Old value | Where it appears | Current | Fact |
|---|---|---|---|
| Timer expanded height 100 / 87, width 377 | D-08, D-34, first table of LRS, `AppleTimerExpanded.kt` KDoc | 374 x 86 | F-029 |
| Split gap 9, main 156 | D-34, APPLE_DEVICE_RECORDING_RULES S3 | gap 7, main 160 | F-028 |
| Charging 317 / 321 | APPLE_DEVICE_RECORDING_RULES section 1, D-29, a KDoc in IslandFamilyGeometry.kt | 313 | F-024 |
| Silent/Ring expanded 250 | D-29 | 249.6 | F-025 |
| Flashlight ~232 x 322 R~50 | APPLE_DEVICE_RECORDING_RULES section 1, `targets` map base | 241 x 348 R73 | F-033 |
| Face ID ~143 square R32 | APPLE_DEVICE_RECORDING_RULES section 1 | 145 x 148 R39 | F-034 |
| Alarm ~374 x 90 / 377 x 87 | APPLE_DEVICE_RECORDING_RULES, D-08 | 374 x 86 | F-031 |
| Height spring zeta 0.8 / 0.85 | D-34, PHASE_LOG Phase 3 | zeta 0.72 | F-051 |
| bubbleMerge k550 or k195 | ISLAND_ANIMATION_SPECIFICATIONS (Face ID table), PHASE_LOG Phase 3 | k300 z0.85 | F-057 |
| Compact island 230 (HIG) | HIG docs, T1/T2 in animation spec | 218 measured | F-022 |
| Press 0.96 shrink | `IslandMotionTokens.PressScale` | swell 1.06/1.10 | F-056 |
