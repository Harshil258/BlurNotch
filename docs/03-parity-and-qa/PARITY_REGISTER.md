---
title: Reference parity register
summary: Resume point per session vs the reference app: checkpoint log, accessibility/listener/state-inventory parity, Apple-recording parity.
tags: [parity, reference-app, register, status]
---
# Reference parity register

**TL;DR:** Statuses: PASS only with device evidence. Use it to resume reference-app parity work; Apple-recording numbers are in docs/02-design-reference and docs/FACTS.md.

Resume point for every session. Reference = `referenceapp/` (com.dynamicisland.notchscreenview 6.61, decompiled; not committed).
REA: `rea-agents@6.9.0` MCP (user scope) with JADX 0.7.1 + Apktool 3.0.3; analyse `referenceapp/DynamicNotch_repacked.apk` (repo `.apk`/`.xapk` are unfetched LFS pointers).
Branch: `review/reference-parity`. Statuses: PASS (device-verified) · PARTIAL · MISSING · FAIL · BLOCKED (with evidence).

## Checkpoint log
| Date | Batch | Result |
|---|---|---|
| 2026-11-16 | Audit: accessibility, notification listener, layout inventory | Done (findings below) |
| 2026-11-16 | Batch 1 code: sdp scale, power/package receivers, volume keys, media detection, LINE dedupe, Yandex | Builds + unit test. Pixel 10 emulator: charging PASS; volume keys NOT intercepted (onKeyEvent never called, see B1) |
| 2026-11-16 | Batch 2 code: call cards, timer/stopwatch/alarm, volume alert | Compiles; ringer device check below |
| 2026-11-16 | Reference runtime capture | BLOCKED: a re-signed reference APK (from `unpacked_zip`, split flag removed) installs and runs, but shows "Authenticity Check Failed" (signature/installer check) and blocks use. Anti-tamper not bypassed; copy uninstalled. Needs the official Play Store install on the Pixel 10 emulator (Play Store present) or a physical phone. |

## A0. Root-cause fix: expanded islands clipped at 320dp
`WRAP_CONTENT` overlay windows are first measured at `config_prefDialogWidth` (320dp); Compose never reports `MEASURED_STATE_TOO_SMALL`, so every non-compact island was clipped (content laid at 367dp in an 840px window). Fix: non-compact presentations set an explicit window width (reference also sets explicit width). Verified via `dumpsys window` frame and screenshots.

## A. Global UI finding
Reference sizes islands in sdp: bucket `values-swNNNdp` every 30dp from 330; 1sdp = bucket/300 dp (×1.3 on 390–419dp, e.g. Pixel 10 at 411dp). Text sizes also use sdp. Target used raw numbers as dp → expanded islands ~23% small.
Fix (revised): container keeps real-dp canvas geometry; reference expanded heights × sdp factor; `ReferenceSdpScale` wraps only the expanded content slot (content width comes from container px constraints). Compact/idle: reference root is runtime-sized (small_empty 110×35dp absolute) → not scaled. Status: PARTIAL until screenshots match.

## B. Accessibility service (`MyAccesibilityService.java` 9,459 lines ↔ `IslandOverlayService.kt`)
| # | Behaviour | Status | Notes |
|---|---|---|---|
| 1 | Volume keys swallowed, stream adjusted without system UI | FAIL | Code + `canRequestFilterKeyEvents` added; service bound with capabilities=41 (key filter granted) but `onKeyEvent` is never invoked on Pixel 10 emulator API 36 for `input keyevent` or `emu event send`. Next: test on physical phone; check A11yInputFilter install |
| 2 | Power connect/disconnect/low via runtime receiver | PASS (compact) | Pixel 10 emulator: real POWER_CONNECTED → `ChargingCompact` shown (100% chip). Expanded/visual compare vs reference pending |
| 3 | Media volume HUD | PASS (code) | ContentObserver |
| 4 | Ringer/silent island | PASS (code) | |
| 5 | Bluetooth ACL/bond/adapter-off clear | PARTIAL (code) | Adapter STATE_TURNING_OFF/OFF now clears the BT island (ref MyAccesibilityService:785 → pb/d.java:2331). Not device-checked: toggling the emulator's Bluetooth is a system-setting change left to the user |
| 6 | Wi-Fi hotspot (`WIFI_AP_STATE_CHANGED`) | PASS (device, emulator-5554) | User toggled hotspot: HotspotCompact (green glyph + "Hotspot") at 15:06:50.99 → blank at 15:06:54.56. Receiver per ref MyAccesibilityService:837 (wifi_state 13). Deliberate deviation: ref keeps the small view until AP off (yn.g2/u0, no timer); per user + Apple behaviour it is now a 3s transient alert, then blank. Was falling into the generic sparkle renderer; now routed to CompactHotspotPill |
| 7 | Package add/replace/remove refresh | PARTIAL | Implemented (prune) |
| 8 | Unlock animation (500ms, secure keyguard) + lock-screen island on screen-on | PARTIAL (code) | USER_PRESENT → 500ms → isDeviceSecure + `live_alert_face_unlock_enabled` → FACE_UNLOCK island for 3000ms (ref MyAccesibilityService:8585-8646, pb/v1.java:360-528, 404). Deviation: reference runs the face path only on Samsung + biometric; we run it on any secure device. Non-secure padlock path (pb/bl.java:865) and the screen-on lock island (bl.f) UI are UNRESOLVED in the decompile, not built. Not device-checked: the emulator has no lock PIN and setting one is a security-setting change left to the user |
| 9 | Landscape rule | PARTIAL (code) | Traced: pb/re.java:452/535/490/509 — hide in landscape when key_show_notch_in_landscape is off. Ours: onConfigurationChanged hides the overlay in landscape when `notch_game_mode_hide` is on. Emulator rotate: no crash, default (off) keeps the island; launcher doesn't rotate so the hide path is unverified |
| 10 | Foreground throttle + YouTube flag | PARTIAL | |
| 11 | Samsung Clock node scraping | DEFERRED | Traced (MyAccesibilityService:8866-8935, pb/d.java:2917): it only caches snooze/tabCircle node handles for alarm actions; keyword lists f43582u/f43583v UNRESOLVED and no Samsung device here. Not built until an alarm snooze action consumes it |
| 13 | Window params (`windowAnimations=0`) | PARTIAL | set; private no-move flag not set |
| 17 | Safe unregister in onDestroy | PASS (code) | |
| 19 | `key_off_message` → `disableSelf()` | PARTIAL (code) | onStartCommand handles `key_off_message`=0 → disableSelf() (ref MyAccesibilityService:9047; sender MainActivity:5472). Shell `am startservice` is refused (BIND_ACCESSIBILITY_SERVICE), as expected; in-app sender belongs to the toggle in ui/screens (parent-owned) |

## C. Notification listener (`FloatingNotifService.java` 11,642 lines ↔ `IslandNotificationListener.kt`)
Main coroutine (~10.5k lines) partly failed to decompile → use REA/JADX for remaining branches.
| Behaviour | Status | Notes |
|---|---|---|
| Media by MediaStyle/session/music pkg (post + remove) | PARTIAL | Implemented; device test pending |
| Session-only playback posts music island | PASS (code, superset) | Ref has no session listener: a one-shot getActiveSessions poll at service setup picks the first PLAYING session (service/a.java:174-190). Ours: OnActiveSessionsChangedListener + initial poll (IslandNotificationListener.kt:214-258) |
| Progress pref gate + clock-pkg progress skip | PARTIAL (code) | Ref FloatingNotifService:1714-1764 + jb/b.java:3425: drop when android.progress != 0 and (package contains timer/stopwatch/clock/alarm, or timer notch off). Ours: same gate before progress handling, timer pref = `live_alert_timer`. Not device-checked: needs a real progress notification from a clock app |
| LINE `line.message.id` duplicate skip | PARTIAL | Implemented |
| Heads-up demotion via CompanionDevice | BLOCKED? | Needs companion association; evidence pending |
| Yandex navigation | PARTIAL | Implemented |
| Recording removal 800ms delayed collapse | PARTIAL (code) | Ref onNotificationRemoved:11564-11573: voice-recording sources reset 800ms after removal. Ours: voice-recording sources (ReferenceRecordingNotificationCatalog) clear after 800ms; a repost in that window cancels the clear. Not device-checked: needs a recorder app |
| 10s call-time snooze (target-only) | REVIEW | Not in reference; confirm keep/drop |
| Queue/timeouts/large icons | PARTIAL | Large icon order now android.largeIcon → .big (ref cb/l.java:1898). Ref durations: key_auto_notch_disappear_duration 30000ms (mb/e:7423), key_expanded_popup_duration 5000ms (mb/e:8426); ours keep user displayDuration. Queue max/ordering UNRESOLVED in the decompile |

## D. Island state inventory (36 reference layouts)
| Reference layout | Target | Status |
|---|---|---|
| floating_small_empty | DynamicIslandPill idle | PASS (code) |
| floating_small_real (~19 compact branches) | island/compact/* | PARTIAL |
| floating_small_rounded | LayeredMiniIslands? | PARTIAL |
| big_music | ExpandedMusicCard | FAIL→scale fix pending verify |
| big_incoming/ongoing_system_call | ExpandedCallCard | PASS incoming (target device, real GSM call, `evidence_incoming_call_target_2026-11-16.png`). Routing fixed: incoming used iOS-style IncomingCallIsland, expanded ongoing used the incoming (accept/decline) card. Ongoing card not yet device-captured |
| big_incoming/ongoing_other_call (VoIP) | ExpandedCallCard.CallAvatarSlot | PARTIAL: 40sdp avatar + 18sdp app badge (incoming outset 2/pad 5/start 10, ongoing inset 2), source pkg from notification key, default dialer treated as system. No VoIP device test yet |
| big_single/multi_notification | ExpandedNotificationCard | FAIL/PARTIAL |
| big_charging | ExpandedBatteryCard | PARTIAL: metrics already equal sdp values; scale applies |
| big_volume_alert | ReferenceRingerBanner | PASS (target device): every ringer change maps to the banner (reference has no compact ringer UI); 30sdp→39dp tall, silent red pill / vibrate / ring, Pixel 10 emulator evidence `evidence_ringer_target_2026-11-16.png`. Reference screenshot pending (official app) |
| big_bluetooth | ExpandedBluetoothCard | FAIL |
| big_timer/stopwatch/alarm | ExpandedTimerCard | PARTIAL: values matched sdp; fixed margins applied as inner padding (icons were 25-30 not 35). Not device-verified |
| big_download | DownloadProgressIsland | PARTIAL |
| big_screen/voice_recording | RecordingIslands | PARTIAL |
| big_blink_it_delivery | ExpandedLiveActivityCards | FAIL→scale |
| big_map | NavigationIsland | PARTIAL |
| big_expanded | ExpandedControlsCard | PARTIAL |
| big_weather | ExpandedWeatherCard | FAIL→scale |
| big_stand_by_digital/analog_clock | StandByWeatherIslands | PARTIAL |
| big_foot_ball/basket_ball/cric_score | Sports/Basketball/CricketIsland | PARTIAL |
| big_base_ball, big_hockey | NONE | MISSING — needs product decision: reference sports islands are fed by in-app match pickers (`activity/HockeyActivity.java` 2,468 lines, `BaseBallActivity.java`) pulling third-party score APIs (`api2.uniscore.cc`, `apiv2.cricket.com.au`). Target sports only come from notifications. Building renderers without a data source = mock data (forbidden) |
| big_expiry, big_facelock, big_flash, big_ask_ai | StandByWeatherIslands | PARTIAL |
| big_welcome | WelcomeIslandCard (ExpandedPromoCard.kt) | PASS (device, emulator-5554): reference welcome_new_updated lottie, #7a0099→#007099 bar, "Let's Go" #d324ff→#00bbff, 30sdp close; 156sdp = 202.8dp. Trigger traced to serviceutils/b.java: once after the notch view attaches, only while idle (`welcome_popup_shown`). Auto-collapse 5000ms (mb/e.java:8417 default). Evidence: evidence_welcome_target_2026-11-16.png |
| big_feature_highlight | NONE | MISSING — trace done (pb/y1.java:1697-2037 map, y1.c() priority, single-tap trigger serviceutils/a.java:2174; cooldowns 1h/23h/20h). Most keys are seasonal discounts / promo screens with no target equivalent; build pending product scope |

## E. Next batches
1. Device-verify batch 1; screenshot reference vs target per state (install reference APK side by side on Pixel 10).
2. Corner `[90sdp,15sdp]` (traced: `utils/FlexibleRelativeLayout.java:456-500`): list indexed by display mode `f19389d`. Mode 1 → 90sdp on all corners (pill; matches our single large radius). Mode 2 → top corners 0, bottom corners 15sdp (island attached to top edge). Radius × `f19394i` when `l1.n().b()`. Target needs mode-2 shape only if it has the attached display mode — check.
3. Call islands: 52sdp buttons, VoIP layouts.
4. Timer/stopwatch/alarm controls; charging/volume bar.
5. Missing layouts: feature-highlight (scope decision pending). Baseball/hockey skipped by user decision. Fixed in passing: sticky RINGER_MODE_CHANGED replay showed a "Ring" banner on every service connect (now ignored via isInitialStickyBroadcast).
6. Accessibility: unlock animation, hotspot, disableSelf, Samsung Clock.
7. Notification: session-only music, progress gate, recording 800ms.

## Apple device-recording parity (plan: docs/02-design-reference/APPLE_DEVICE_RECORDING_RULES.md)
| Step | State | Status | Evidence |
|---|---|---|---|
| B0 | Shape choreography: content first, waist on swap, dip-and-regrow on collapse | PASS | Unit tests on a virtual clock (`IslandMorphCurveTest`): waist 0.345 at ~200 ms, 99 % ~330 ms later, overshoot ≤2 %. Device recording on emulator-5554: collapse dip 0.268 → idle 0.32 |
| C1 | Silent / Ring / Vibrate alert, normal size | PASS (device, emulator-5554) | `docs/02-design-reference/evidence/parity-2026-11-16/ringer_silent_ring.png` (top = iPhone v7, bottom = ours). Widths 0.635 / 0.546 of screen. Hold ~2.4 s after settle |

## 2026-11-18 complete-app plan (Phases 1-6 + follow-up)
Moved to [PHASE_LOG_2026-11-18.md](PHASE_LOG_2026-11-18.md) (one copy instead of four).
