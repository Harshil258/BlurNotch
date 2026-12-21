---
title: Open items
summary: Current open work, unverified items, missing references and owner questions (as of 2026-11-18). Start here when asked "what is left".
tags: [status, open-items, todo, owner-questions]
---
# Open items (as of 2026-11-18)

**TL;DR:** Most island work is "code done, device pending". The list below is the short version; details live in the trackers linked at the end.

## Not device-verified

| Item | Where tracked |
|---|---|
| Face ID card on real hardware | [PHASE_LOG](PHASE_LOG_2026-11-18.md), STATE_CATALOG |
| Companion split/merge timing vs reference 439310 | [ISLAND_ANIMATION_SPECIFICATIONS](../02-design-reference/ISLAND_ANIMATION_SPECIFICATIONS.md) |
| Digit roll on real timers (`IslandRollingText`) | PHASE_LOG follow-up |
| App-wide motion tokens (`AppMotion` press/toggle/layout/settle/selection) | [FACTS](../FACTS.md) F-058 |
| Phases 1-6 of the complete-app plan | PHASE_LOG |
| Voice memo compact 220.5 token (was FAIL at 217.9) | [ISLAND_REFERENCE_LAYOUT_SPECS](../02-design-reference/ISLAND_REFERENCE_LAYOUT_SPECS.md) |

## UX parity pass 2026-11-18 (D-35, D-36)

| Item | Status |
|---|---|
| Torch: pill tap -> card, card tap -> torch off -> idle | PASS on emulator-5556 (camera service: id 1 on/off by our PID; island back to idle) |
| Torch: swipe down on pill opens card | Device-pending (emulator top-edge swipe opens the system shade) |
| Torch: vertical drag on card sets strength | Device-pending (needs a flash with strength levels) |
| Ringer hold 2100 ms | Full hold 1.15 s measured on emulator (Apple ~1.1-1.5 s) |
| Charging 1700 ms, Snooze, AirPods Open, hotspot/Face unlock tap, ringer expand timer, bubble long press, compact swipe | Code done, device pending |
| Unit tests | PASS 664/664 (`testDebugUnitTest`, 2026-11-18); torch test renamed to `torchPillTapOpensCardAndCardTapTurnsTorchOff` |

## Parity + SmartIsland pass 2026-11-19 (D-37..D-39)

| Item | Status |
|---|---|
| 15 Apple-referenced states (ringer, charging, stopwatch, timer, voice memo, screen recording, torch, Face ID) | PASS <=1 pt in gallery; sheets in `02-design-reference/evidence/parity-2026-11-19/` |
| Large ringer W/H, split pill widths/gap, torch card height, motion timelines | Open: 387840 is another device; gallery can't render a split; stage clips the card; no timeline recorded |
| New states: SystemEventAlert, PrivacyDotCompact, IdleWidget, FingerprintUnlockCompact, TransferExpanded, FaceIdPill, StopwatchCompact, RecordingSavedExpanded | Gallery gate PASS (all 8) |
| Battery saver alert, camera privacy dot, idle widget rotation | PASS on emulator-5556 (`new_states_live_emulator.jpg`) |
| Wi-Fi, VPN, USB, wired headphones, earbud battery, mic dot, uploads/backups, fingerprint unlock, Recording Saved banner | Device-pending (no emulator signal) |
| FaceIdPill | Gallery-only: Android exposes no third-party app-unlock signal (D-05) |
| No-Apple states with no spec at all | Hotspot, Sports/Cricket/Basketball, StandBy, Weather, ActionControl, CallSummary, Satellite/FindMy/AirDrop (`phase2_gallery.csv`) |
| Unit tests | 664/664 PASS |
| Dead code | `VoiceMemoExpandedContent`, `ScreenRecordingExpandedContent` in `SystemAlertsIsland.kt` now unused (fake "00:06") |
| Home screen said "Island paused" while the overlay ran | Fixed: `IslandOverlayService` connected flag is now owned by the connecting instance, so an old instance unbinding/destroying after a restart no longer clears it. Emulator-5556: "Island is on / Running" after 3 rapid service off/on cycles; 664/664 tests |

## D-85 build 2026-12-10

Interaction + concurrency contract ([DECISIONS](../01-product/DECISIONS.md) D-85, [playbook](../01-product/DECISIONS.md#d-85-scenario-playbook)). **Code done, device pending.** Built by seven parallel agents (payload, engine, service, geometry, cards, app, docs/debug) with one compile at the end; no emulator pass yet. Scenario steps, expected results and evidence paths: [D85_SCENARIO_QA](D85_SCENARIO_QA.md). Debug poster: [DEBUG_NOTIFICATION_PAYLOAD](../04-workflows/DEBUG_NOTIFICATION_PAYLOAD.md#debug-poster-d-85).

| Verification scenario | Status |
|---|---|
| Gesture matrix: tap / long press / swipe down / swipe up per state; app below receives taps beside the pill | Device pending |
| Payload matrix: BigText, BigPicture, Inbox, Messaging 1:1 / group / image, Media, CallStyle incoming / ongoing / screening, progress determinate / indeterminate, custom RemoteViews, SECRET, publicVersion, low importance, FGS-like, 3 / 5 actions, OTP, false-payment chat, long RTL + emoji text | Device pending |
| Expanded card + 5 posts -> children + badge | Device pending |
| 8-post burst from 3 "apps" -> one expansion + merged counts | Device pending |
| Timer + music + fake call -> priority, detached circle | Device pending |
| Message during navigation / call -> child under compact | Device pending |
| Reply open + posts -> nothing until send / close | Device pending |
| Fullscreen video + posts -> hidden, one summary child on exit | Device pending |
| Low-importance flood (50) -> count only, no preview | Device pending |
| Swipe up = island only; with `notif_swipe_to_dismiss` on also clears the shade | Device pending |
| 8 s auto-close after last touch; not while replying / ringing alarm / incoming call | Device pending |
| Geometry gallery deltaW <= 1 dp at font 1.0/1.3/2.0, widths 320/393/411/673, portrait + landscape | Device pending |
| `dumpsys gfxinfo` janky frames on morph; no `Choreographer skipped frames` | Device pending |
| Listener accepts `d85:`-tagged own-package posts in debug builds (needed by the poster) | Requested from the payload owner |

## No clean iOS reference frame

Silent alert, large ringer, notification banner, multi-row expanded cards (e.g. music, call expanded). No reference media at all for music, calls, notifications, AirPods or swipe gestures (2026-11-18 review).

## Owner questions

| Question | Context |
|---|---|
| ~~D-10 (activity collapses 1.7 s after tap-open) vs UX spec section 8 (user-expanded stays open) - which wins for notifications vs activities?~~ **Resolved 2026-12-10 by D-85:** every user-expanded card (notification or activity) auto-closes 8 s after the last touch; never while replying, while an alarm/timer rings or during an incoming call | [DECISIONS](../01-product/DECISIONS.md) D-10, [UX spec](../01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md) section 8 |
| Keep the debug playground activity exported in `app/src/debug/AndroidManifest.xml`? | [EMULATOR_AND_DEVICE_TESTING](../04-workflows/EMULATOR_AND_DEVICE_TESTING.md) |
| ~~Known red test `IslandMorphCurveTest.silentSwapPassesWaistThenSettlesWithElasticBounce`~~ passes as of 2026-11-18 (664/664 green) | PHASE_LOG Phase 3 |

## Missing features

- ~~A waiting-message indicator while a live activity owns the island.~~ Covered by the D-85 child badge: a message under a compact activity, call or music emerges as a child and leaves an unread badge on the parent ([D85_SCENARIO_QA](D85_SCENARIO_QA.md) S01-S03).
- Settings with no runtime reader (from 2026-11-16 audit; re-check before acting): `gesture_partitioning_enabled`, `gesture_haptic_enabled`, `music_long_press_volume`, ~~`notif_expanded_disappear_seconds`~~ (gone from code; superseded by the D-108 "Close after" setting `user_close_after_seconds`), `weather_enabled` (`notif_swipe_to_dismiss` is read again since D-85) ([ACCESS_MATRIX](ACCESS_MATRIX.md)).

## Full trackers

[PLAN_COVERAGE](PLAN_COVERAGE.md) - [PARITY_REGISTER](PARITY_REGISTER.md) - [REFERENCE_PARITY_TRACKER](REFERENCE_PARITY_TRACKER.md) - [ISLAND_QA](ISLAND_QA.md) - [BEHAVIOUR_BASELINE](BEHAVIOUR_BASELINE.md) - [ACCESS_MATRIX](ACCESS_MATRIX.md) - [COMPOSE_IMPLEMENTATION_MATRIX](COMPOSE_IMPLEMENTATION_MATRIX.md) - [PHASE_LOG](PHASE_LOG_2026-11-18.md)
