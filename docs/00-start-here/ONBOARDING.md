---
title: Onboarding - the app in 10 minutes
summary: What the Dynamic Island app is, what it does, and the runtime pieces you must know before touching code.
tags: [onboarding, overview, runtime, features]
---
# Onboarding - the app in 10 minutes

**TL;DR:** An Android app (app name "Dynamic Island"; package `com.blur.notch.notificationbar`, applicationId `com.blur.notch.notificationbar`) that draws an iPhone-style Dynamic Island over the camera cutout. An AccessibilityService draws the island; a NotificationListener feeds it; one state manager decides what shows; one Compose renderer draws every state. The target look and motion = a real iPhone (`appleexample/`), the state coverage = a reference Android app (`referenceapp/`), the behaviour = the owner's UX decisions.

## 1. What the user sees

| Feature | What happens | Main code |
|---|---|---|
| Idle island | Black capsule (125 x 37 pt) over the camera | `ui/components/BlurNotchPill.kt` |
| Notifications | New message -> short expanded preview -> compact pill (icon + count) -> idles out after 5 s (D-32). Tap = detail / pager inside the island | `service/IslandNotificationListener.kt`, `data/notification/IslandBehaviorEngine.kt` |
| Mini-islands | New messages while you read appear as small child islands under the main one | `ui/components/LayeredMiniIslands.kt` |
| Live activities | Timer, alarm, stopwatch, music, calls, navigation, delivery, sports, recording, download, hotspot, torch, Face ID unlock ... as compact pills that expand | `data/liveactivity/NotificationLiveActivityMapper.kt`, `data/model/LiveActivityModels.kt` |
| System alerts | Charging, silent/ring, volume HUD, Bluetooth/AirPods, airplane / mobile data | `service/*Monitor.kt`, `service/IslandOverlayService.kt` |
| Action island (Quick Controls) | Idle tap or long press on a notification opens tiles (torch, Wi-Fi, apps, shortcuts) | `ui/components/ActionControlIsland.kt`, `service/ActionSystemController.kt` |
| Settings app | 4 tabs: Island, Features, Live, Settings + ~29 sub-screens; premium/ads | `ui/screens/MainContainerScreen.kt`, `ui/kit/` |

## 2. Runtime pieces (read in this order)

| # | Piece | File | One line |
|---|---|---|---|
| 1 | Overlay service | `service/IslandOverlayService.kt` | AccessibilityService; owns the overlay window, collects state, renders, handles gestures and system broadcasts |
| 2 | Notification listener | `service/IslandNotificationListener.kt` | Turns `StatusBarNotification` into `NotificationInfo` / `LiveActivityInfo` and posts them |
| 3 | State manager | `service/IslandStateManager.kt` | Singleton; `currentState: StateFlow<IslandState>`; queue, live activities, timers |
| 4 | Behaviour engine | `data/notification/IslandBehaviorEngine.kt` | Pure reducer for notification UX (owner decisions UX-C01..C15) |
| 5 | State model | `data/model/IslandState.kt`, `LiveActivityModels.kt` | What can be shown |
| 6 | Mapper | `ui/components/IslandPresentationMapper.kt` | `IslandState` -> `IslandDemoState` (one of 76 designs) |
| 7 | Renderer | `ui/components/BlurNotchPill.kt` | Draws the state; `ui/island/**` holds the per-state composables |
| 8 | Geometry | `ui/components/IslandFamilyGeometry.kt` | Width/height/radius per state (`AppleIslandSpec` tokens) |
| 9 | Morph | `ui/components/IslandMorph.kt`, `ui/motion/AppMotion.kt` | Springs, waist, content choreography |
| 10 | Debug playground | `app/src/debug/.../playground/` | Render any state on an emulator via adb |

All paths are under `app/src/main/java/com/blur/notch/notificationbar/` unless they start with `app/`.

## 3. Sources of truth (priority order)

1. **Owner decisions** - [UX flow spec](../01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md) (UX-C01..C15 binding, PD-001..038 defaults) and [DECISIONS](../01-product/DECISIONS.md) (D-xx; newest wins).
2. **Real iOS reference** - `appleexample/` photos + recordings; measured values in [ISLAND_REFERENCE_LAYOUT_SPECS](../02-design-reference/ISLAND_REFERENCE_LAYOUT_SPECS.md) and [FACTS](../FACTS.md).
3. **Reference Android app** - `referenceapp/` (decompiled, git-ignored). Reuse assets/ideas, not code.
4. **SmartIsland** (`../SmartIsland`, GPL-3.0) - ideas/numbers only, never copy code.
5. Parity trackers in [03-parity-and-qa](../03-parity-and-qa/). Status stays "code done, device pending" until there is device evidence.

## 4. Five things that surprise new agents

- The overlay is an **AccessibilityService**, not a foreground service; it needs accessibility + notification-listener permission.
- **Measure, don't guess.** Every size comes from pixels of a settled iOS frame; the `M_*.txt` logs read ~10 % high.
- `DynamicIslandPill.kt` is 3.7k lines; find a state's composable with [STATE_CATALOG](../STATE_CATALOG.md) instead of scrolling.
- The owner usually has **uncommitted work** in the tree. Edit on top; never stash/reset/commit.
- Many states cannot be triggered on an emulator - use the debug playground (`gallery_state` extra), see [EMULATOR_AND_DEVICE_TESTING](../04-workflows/EMULATOR_AND_DEVICE_TESTING.md).

Next: [ARCHITECTURE](ARCHITECTURE.md), then [GLOSSARY](GLOSSARY.md), then the [TASK_ROUTER](../TASK_ROUTER.md).
