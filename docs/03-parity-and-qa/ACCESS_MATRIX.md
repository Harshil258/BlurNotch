---
title: Access matrix (2026-11-16)
summary: What opens the island and how: gestures, notification access, states, holds, unread settings - reference vs ours vs decision.
tags: [parity, gestures, access, audit]
---
# Access matrix: what opens the island, and how (2026-11-16)

**TL;DR:** Snapshot audit from 2026-11-16; line numbers are stale and several gaps were fixed later (see PLAN_COVERAGE, PHASE_LOG_2026-11-18). Re-check code before acting on a row. `ui/island/expanded/ExpandedNotificationCard.kt` (ENC) no longer exists; the expanded card is now `ui/components/NotificationCard.kt`. Gesture rows 1-3, 5a, 5b, 6, 10b and the activity hold were updated to D-85 on 2026-12-10.

**Authority order:** safety → owner decisions UX-C01–C15 → Apple recordings (look and motion) → reference app (state coverage) → PD defaults.
- Full plan: `docs/02-design-reference/APPLE_DEVICE_RECORDING_RULES.md` and `docs/01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md`.
- Paths are relative to `app/src/main/java/com/blur/notch/notificationbar/`.
- Abbreviations: Policy = `data/model/IslandInteractionPolicy.kt`, Svc = `service/IslandOverlayService.kt`, SM = `service/IslandStateManager.kt`, Pill = `ui/components/DynamicIslandPill.kt`, NI = `ui/components/NotificationIsland.kt`, ENC = `ui/island/expanded/ExpandedNotificationCard.kt`, Prefs = `data/preferences/AuroraPreferences.kt`.

## Gestures
| # | Reference | Ours today | Decision | Step |
|---|---|---|---|---|
| 1 | Idle tap → feature highlight / StandBy | Quick Controls (Policy:16 → Svc:1376-1385) | ~~Keep C01~~ **D-85: the user's custom Gestures tap action (default Quick Controls).** Feature highlight appears only as the first-run welcome | D-85 (device pending) |
| 2 | Idle long press → weather / music volume | Quick Controls (Policy:81-94) | ~~Island settings (PD-007)~~ **D-85: Quick Controls** (also the free-user path; the premium-expiry island never answers a gesture) | D-85 (device pending) |
| 3 | Long press on an active activity | Quick Controls when compact (Policy:82-94) | **Expand that activity** (Apple + UX doc §8); **D-85:** swipe down also expands, a plain tap opens the source app / activity open action, swipe up collapses | D-85 (device pending) |
| 4 | Long press + horizontal drag = volume ±1 per 40 px | MISSING. The `music_long_press_volume` pref is only read by the settings UI | Opt-in, using that existing pref | E17 |
| 5a | Double tap: nothing | Configured action, default LOCK_SCREEN (Pill:904-911) | ~~Keep~~ **D-85: removed from the pill** (`onDoubleClick` delayed every single tap ~300 ms); double tap does nothing, matching Apple | D-85 (device pending) |
| 5b | Horizontal swipe on compact | Svc callbacks exist (894-899), but the Pill never calls `onSwipeLeft`/`onSwipeRight` | Wire them: in Apple the swipe switches between two activities; otherwise run the configured action. **D-85:** horizontal swipe pages notifications only in Notification / NotificationWithMusic states | D-85 (device pending) |
| 5c | Swipe up on expanded → dismiss | Works for a single card; turned off for 2+ items (Pill:770) | Pager: a vertical swipe collapses, a horizontal one pages, never both from one pointer (UX §8 routing) | D12 |
| 6 | Touch outside → collapse | Done (Svc:555, 603-612) | Keep, **D-85:** only when a user-owned surface is EXPANDED; outside touches never dismiss HUDs or restart idle timers | D-85 (device pending) |
| 7 | Tap partition: left = Quick Controls / right = notifications | MISSING | Opt-in, off by default | E17 |
| 8 | Long-press partition: left = weather / right = volume | Toggle exists (GesturesConfigScreen:187-190) but nothing reads it. Its label wrongly says left = Quick Controls | Wire it and fix the label | E17 |

| 11a | Source app in front (Motu `hideSourceApp`, iPhone) | **D-109:** a live activity, song or call whose app is in front steps aside (next activity, other music or idle shows instead); a user-opened card stays; the shade / QS / keyboard / our windows keep the previous app; the lock screen shows everything. Toggle Notifications › "Hide while the app is open" (`hide_source_app`, default on, Free). `ForegroundSourcePolicy`, SM `publishSurface` | Adopt (Motu parity) | D-109 |
| 11b | Gesture action catalogue | **D-99:** grouped picker (Island / System / Media / Apps) adds Home, Power menu, Assistant, Play/pause, Next, Previous, Open app… (`GestureActionCatalog`, Svc `executeConfiguredAction`) | Adopt (Motu parity) | D-99 |
| 11c | Music card swipe | **D-109:** horizontal drag > 56 dp and 1.5x vertical on the expanded music card = next (left) / previous (right); drags on the seek bar stay seeks | Adopt (Motu parity) | D-109 |

## Notification access
| # | Target | Ours today | Step |
|---|---|---|---|
| 9 | C02: one item → detail in the island. C03: 2+ items → newest-first horizontal pager | Expanded always renders the single `ExpandedNotificationCard` (Pill:1170-1174). The full pager `NotificationIslandExpandedPager` (NI:386) and `ExpandedMultiNotificationCard` (ENC:330) are **unreachable** | **D12 (highest impact)** |
| 10 | Real actions, RemoteInput reply, clear-one / clear-all | Live card: `onActionClick` is unused, so no real actions. Reply ends with "Reply unavailable" because `replyingNotificationId` is only set by the pager path (Svc:942-947, 963-970). "Clear all" clears only the active item (ENC:308-315) | D12 |
| 10b | Opt-in swipe-to-remove an item | MISSING. `notif_swipe_to_dismiss` is only read by the settings UI | **D-85: read again.** Swipe up removes from the island only (`IslandStateManager.hideFromIsland`); when `notif_swipe_to_dismiss` is on it also clears the shade (`cancelNotification(key)`) |
| 12 | Expanded-popup timeout | Missing at runtime. `notif_expanded_disappear_seconds` is only read by the settings UI | D11 (PD-003/004 decide) |

## States
| State | Ours today | Step |
|---|---|---|
| StandBy clock | Renderer exists (Pill:1480). Reached only from the inventory and playground. The analog clock is never called | E16 |
| Weather / Ask-AI / Flashlight islands | Renderers exist (Pill:1015-1040). Nothing creates WEATHER/ASK_AI/FLASHLIGHT. The weather card text is hardcoded "Cupertino" | E16, C10 (torch) |
| Premium expiry | Posted (Svc:1650-1657); holds 4500 ms | E16 |
| Delivery / Download / Sports | Come from notifications (`NotificationLiveActivityMapper`) | E16 |
| Torch | Only the gesture action toggles it (Svc:1432); no island | C10 |
| Welcome | Shown once (Svc:1140-1144); holds 5000 ms | done |
| Companion split | Only NotificationWithMusic (Pill:285); pops in by scale | C4 (generic bud) |

## Holds today vs target
| Event | Ours | Target (Apple) | Step |
|---|---|---|---|
| Ringer | 2500 ms (SM:1127) | 2400 ms (normal), 1500 ms (large) | C1/C2 |
| Charging | 3500 ms (SM:1055) | 2400 ms | C3 |
| Hotspot, face unlock | 3000 ms | face unlock ~1000 ms (compact) | C6 |
| Activity tap-expand | no auto-collapse | ~~1700 ms after the last touch~~ **D-85: 8 s after the last touch** for every user-expanded card (not while replying, alarm/timer ringing, incoming call; D-10 retired by D-48) | D-85 |

## Settings that nothing reads at runtime (each to be wired or removed)
Re-checked 2026-11-18: `gesture_partitioning_enabled`, `gesture_haptic_enabled`, `music_long_press_volume`, `notif_expanded_disappear_seconds` and `weather_enabled` are now read. `notif_swipe_to_dismiss` is read again since D-85 (2026-12-10) as the opt-in "also clear from the shade" for a swipe-up dismiss (D-36 compact left/right behaviour unchanged). `hapticFeedbackEnabled` is ignored for non-Pro users. Hold times above are superseded by F-080 / D-36.
