---
title: Behaviour baseline (2026-11-16)
summary: Owner decisions UX-C01..C15 checked against code: status, evidence, gaps, P0 items.
tags: [parity, behaviour, owner-decisions, audit]
---
# Behaviour baseline: owner decisions UX-C01–C15 against our code (2026-11-16)

**TL;DR:** Snapshot audit from 2026-11-16 (implemented = code path exists, not device-verified). Line refs are stale; later fixes are in PLAN_COVERAGE / PHASE_LOG_2026-11-18. `ui/island/expanded/ExpandedNotificationCard.kt` (ENC) no longer exists; the expanded card is now `ui/components/NotificationCard.kt`.

**Product contract:** `docs/01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md`.

**What "implemented" means here:** a code path exists. It does not mean device-verified.
- Unit tests (`IslandBehaviorEngineTest`, `LayeredMiniIslandsTest`) prove the engine.
- They do not prove what is on screen.

Paths are relative to `app/src/main/java/com/blur/notch/notificationbar/`:

| Short | File |
|---|---|
| ISM | `service/IslandStateManager.kt` |
| IBE | `data/notification/IslandBehaviorEngine.kt` |
| REG | `data/notification/IslandSuppressionTombstoneRegistry.kt` |
| NIP | `data/notification/NotificationInterruptionPolicy.kt` |
| IIP | `data/model/IslandInteractionPolicy.kt` |
| IOS | `service/IslandOverlayService.kt` |
| LMI | `ui/components/LayeredMiniIslands.kt` |
| DIP | `ui/components/DynamicIslandPill.kt` |
| ENC | `ui/island/expanded/ExpandedNotificationCard.kt` |
| RED | `data/notification/NotificationReducer.kt` |

## Owner decisions
| ID | Status | Evidence / gap | Step |
|---|---|---|---|
| C01 idle tap → Quick Controls | PARTIAL | IIP:16, IOS:1376-1384. Fires only when the tap action is `EXPAND_COLLAPSE` and Quick Controls are enabled. Premium expiry can take the tap instead (IOS:1380) | D-gestures |
| C02 one item → detail in the island | PARTIAL | IBE:665-677 (no app launch ✓). ENC shows **Reply on every card** (ENC:275-289), **no real actions** (`onActionClick` not passed, DIP:1170), the time is hardcoded "now" (ENC:112), and there is no Open button | D12 |
| C03 2+ items → newest-first pager | **MISSING in UI** | The engine is correct (IBE:681-694), but DIP:1170 always draws one card. `NotificationIslandExpandedPager` (NotificationIsland.kt:386) is never called (`NotificationExpandedContent` DIP:2264 has no callers). A horizontal swipe collapses the card (ISM:1616/1682) | **D12, first** |
| C04 page kept on arrival + New/count | PARTIAL | Selection is kept (IBE:360-399), but there is no New/count indicator | D12 |
| C05 removed → next, else previous | IMPLEMENTED | RED:216-217, ISM:1639-1648 | verify on device |
| C06 × removes from the island only | IMPLEMENTED | IOS:645, 1004-1012 | verify on device |
| C07 last item → Idle | IMPLEMENTED | IBE:559-573, ISM:1465 | verify on device |
| C08 resurface only when meaningful | PARTIAL | Resurfaces on a newer timestamp alone (REG:123) and on any `inboxLines` (REG:122) | D13 |
| C09 delivery milestones | PARTIAL | Only nearby, arriving and delivered are recognised. Missing: packed, out-for-delivery, failed, canceled. Detection is a broad keyword match (REG:68-78) | D13 |
| C10 12 queued + milestone → 13 | IMPLEMENTED | ISM:618-621, IBE:460-480 | verify on device |
| C11 children under main | PARTIAL | Children only appear under an expanded Notification (IOS:831), never under expanded music | D14 / D15 |
| C12 tap promotes a child | IMPLEMENTED (engine) | IBE:714-737. The old main stays queued, but there is no pager to view it | D12 |
| C13 1–2 / 3 children + N | IMPLEMENTED | LMI:85, 41-58, 144 | — |
| C14 newest child directly under main | IMPLEMENTED | IBE:384, LMI:125-128 | — |
| C15 own timer, paused by touch, merges on expiry | IMPLEMENTED | IBE:879-962 | — |

## P0 gaps outside the owner decisions
- **U01:** swipe-up collapse is turned off for multi-item expanded cards (DIP:774). Fix in D12 with gesture routing.
- **U13:** a Reply chip shows even when the source has no `RemoteInput`. Fix in D12.
- **U18:** TalkBack next/previous only exists inside the unused pager. Fix in D12.
- **C05/C06 (concurrency):** a message arriving during compact music shows no preview; during expanded music it gets no child. Fix in D15.
- **A18:** the result of cancelling the OS notification is unchecked and there is no failure message. Fix in D13.
- **Engine/UI split:** `OutsideTap`, `TapExpandedBody` and `DoubleTapCompact` are never sent. Tombstones are stored twice (REG global vs engine state). Fix in D-gestures / D13.
- **P15:** system animator scale is ignored; only the app's own reduce-motion setting is read. Fix in F.

## Not audited (need a device)
P03, P04, P06–P08, P10, P16, P17, P19, C04, C10.

## Manual expansion and timeout audit (D-48, 2026-11-22)

| Surface | Ownership and ordinary updates | End, removal, and interruption |
|---|---|---|
| Stopwatch, timer, downloads, recordings, navigation, delivery, sports, flight and other ongoing activities | Manual expansion persists. Updates for the same source preserve expansion and a background source cannot take over merely by posting again. Paused stopwatch updates from Google Clock and ColorOS stay on the stopwatch renderer. | Explicit collapse keeps the source active. Existing source removal, terminal linger, and registered expiry still apply. Calls and critical notifications can interrupt. |
| Alarm and automatic torch preview | Alarm retains its explicit action behavior. The automatic torch preview keeps the measured 2-second display and checks that the target is still an automatic expansion. | The user can open the compact torch without inheriting the automatic timeout. Turning off the source clears it. |
| Music | Playback changes update the existing card. The paused-music timer only clears compact playback. | Session removal ends music. Call and critical notification restoration still uses the latest available track. |
| Incoming and outgoing calls | The call coordinator controls progression. The live-activity preview timer no longer participates. | Existing call priority, end and summary rules stay in force. |
| Notification and notification + music | Opening from the media split marks the card as user-owned. Paging updates the selected item in place. Auto-preview expiry belongs to the notification reducer. | Existing explicit dismissal, removal, and critical interruption rules apply. Paging and updates share selection from the queue. |
| Charging, Bluetooth, volume, and ringer | HUD expiration is scoped to the surface that armed it. A stale timeout cannot replace another surface. The expanded ringer stays open under its existing policy. | Transient HUD expiry returns to the current base surface. |
| Quick Controls and lock screen | Background payloads respect the existing user-owned Quick Controls policy. | Explicit navigation, lock-screen privacy, and approved critical events can change the surface. |

The reference stopwatch removal branch was inspected in FloatingNotifService.java at the channel-based Clock routing near line 11416. Its stopwatch XML was used to identify the compact/expanded family. D-48 follows the owner's manual expansion contract over the older glance policy. Real provider action, interruption, and frame comparisons are tracked separately from this code audit.

### Verification evidence

- The Pixel 9 AVD ran on emulator-5556 as an alternative to the unavailable Fold AVD. The production overlay showed a paused Google Clock stopwatch still expanded six seconds after reopening, past the previous 1.7-second deadline. Resume and Pause updated the same card. Reset removed Clock's source, and the overlay returned to the queued notification. An unrelated notification appeared as a child without replacing the stopwatch.
- The Google Clock pause capture exposed Start/Reset as a second source shape alongside ColorOS Resume/Reset. The automated regression exercises both through the mapper, event policy, and coordinator. The JVM suite passed 670 tests.
- The production capture also showed clipped hundredths during digit rolls. D-49 keeps fast-changing digits static within each frame and gives Lap the same glyph box as Reset. Compact timer and stopwatch share the two-slot layout at their reference insets.
- Inserting an ordinary notification left an expanded notification visible on the emulator. JVM tests verified page selection preserves manual ownership. Device swipe selection, selected-item removal, critical interruption/restoration, and service-restart behavior still need dedicated interaction verification.
- Tests and baseline render captures do not demonstrate provider control parity for media, downloads, recording, navigation, calling, or the system HUDs. Those scenarios and measured Fold/reference comparisons remain open.
- The synchronized Compose capture test produced 86 baseline frames. Fixture states without a live data model are layout smoke checks. The final production stopwatch captures confirmed complete, legible running digits, the larger Lap icon, and the compact cap insets of 18 px leading and 29 px trailing on the 420 dpi Pixel 9 emulator.

## D-85 contract states (2026-12-10)

C01 and C02 above are superseded by [D-85](../01-product/DECISIONS.md#d-85-scenario-playbook): idle tap runs the user's custom tap action (default Quick Controls), a single compact notification tap opens its app, long press / swipe down expand. C11 children now also appear under compact music, an ongoing call and a compact live activity. Code done, device pending; scenarios in [D85_SCENARIO_QA](D85_SCENARIO_QA.md).

| State | Owner and entry | Exit and interruption |
|---|---|---|
| Child badge | A child that expires (5 s, paused under the finger) retracts into its parent and leaves an app icon / "+N" badge. Posts while replying or (non-person) during a call go straight to the badge with no child and no haptic. Locked: the child is redacted; SECRET adds nothing. | The badge clears when the user opens the item (tap the parent / pager) or the source removes it. Never silently dropped. |
| Fullscreen hidden | `IslandStateManager.setForegroundFullscreen(true)` from the overlay service's debounced window check (own windows ignored). Nothing is drawn; arrivals are counted. | Incoming call, alarm and finished timer break through. On exit one summary child "N new while you were watching" when N > 0. |
