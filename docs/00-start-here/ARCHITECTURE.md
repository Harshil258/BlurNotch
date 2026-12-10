---
title: Architecture
summary: Package map with real file paths and the end-to-end data flow notification -> listener -> policy/engine -> IslandStateManager -> IslandState -> mapper -> DynamicIslandPill/IslandMorph -> overlay window.
tags: [architecture, data-flow, packages, runtime]
---
# Architecture

**TL;DR:** Producers (`service/`) post into one singleton `IslandStateManager`, which applies pure policies (`data/`) and exposes `currentState: StateFlow<IslandState>`. `IslandOverlayService` collects it, maps it with `resolveOverlayDemoState` to an `IslandDemoState`, and `DynamicIslandPill` draws it, sized by `IslandFamilyGeometry` and animated by `IslandMorph`. Paths below are relative to `app/src/main/java/com/blur/notch/notificationbar/`. Per-file detail: [CODE_MAP](../CODE_MAP.md).

## 1. Data flow

```mermaid
flowchart LR
  N[Android notification] --> L[service/IslandNotificationListener]
  L -->|NotificationInfo| P{data/notification/NotificationEventPolicy}
  L -->|ongoing payload| M[data/liveactivity/NotificationLiveActivityMapper]
  S[System broadcasts / monitors<br/>battery, ringer, volume, BT, torch, hotspot, network] --> SM
  P --> SM[service/IslandStateManager]
  M --> SM
  SM <-->|reduce + effects| E[data/notification/IslandBehaviorEngine<br/>+ NotificationReducer]
  SM -->|currentState: StateFlow of IslandState| O[service/IslandOverlayService]
  O --> MAP[ui/components/IslandPresentationMapper<br/>resolveOverlayDemoState]
  MAP -->|IslandDemoState| PILL[ui/components/DynamicIslandPill]
  PILL --> G[IslandFamilyGeometry / AppleIslandSpec]
  PILL --> MO[IslandMorph / AppMotion]
  PILL --> UI[ui/island/compact, expanded, kit]
  O --> W[TYPE_ACCESSIBILITY_OVERLAY window]
  O --> LMI[ui/components/LayeredMiniIslands]
  W -->|touch| O
  O -->|gesture -> IslandInteractionPolicy| SM
```

Text version (for models that cannot read mermaid):
1. `IslandNotificationListener.onNotificationPosted` normalises the notification, calls `NotificationDebugRecorder.posted` (debug), tries `NotificationLiveActivityMapper.map`, then `NotificationEventPolicy.evaluate`.
2. It calls `IslandStateManager.postNotification(...)` / `postNotificationBackedLiveActivity(...)` / `postMusicPlayback(...)` / call APIs.
3. `IslandStateManager` feeds `IslandBehaviorEngine.reduce` (pure) and runs the returned effects (preview timer, idle-out, children), then sets `_currentState`.
4. System producers call `postCharging`, `postRingerMode`, `postVolumeLevel`, `postBluetoothDevice`, `postLiveActivity`, `postWelcome`, `postPremiumExpiry` directly.
5. `IslandOverlayService` collects `currentState`, maps it (`resolveOverlayDemoState`), renders `DynamicIslandPill` (+ `LayeredMiniIslands`) in its overlay window, and sizes the touch window.
6. Taps/long presses go through `IslandInteractionPolicy` (what to do) and back into `IslandStateManager` (dispatchBehaviorEvent, collapseExpanded, select...).

## 2. Package map

| Package | Role | Key files |
|---|---|---|
| `service/` | Android components and producers | `IslandOverlayService`, `IslandNotificationListener`, `IslandStateManager`, `ActionSystemController`, `AudioVolumeObserver`, `BatteryStateReceiver`, `BluetoothAccessoryMonitor`, `SystemLiveActivityMonitor`, `MediaRouteActivityMonitor`, `SatelliteActivityMonitor`, `CallSessionCoordinator`, `NotificationDebugRecorder` |
| `data/model/` | State types and pure UI policies | `IslandState`, `LiveActivityModels`, `IslandInteractionPolicy`, `ActionIslandModels`, `IslandPlacementPolicy`, `OverlayDisplayPolicy`, `LockScreenPrivacyPolicy` |
| `data/notification/` | Notification rules (pure, unit-tested) | `IslandBehaviorEngine`, `NotificationReducer`, `NotificationEventPolicy`, `NotificationInterruptionPolicy`, `IslandSuppressionTombstoneRegistry`, `ClockNotificationClassifier` |
| `data/liveactivity/` | Live-activity mapping and precedence | `NotificationLiveActivityMapper`, `LiveActivitySurfacePolicy`, `LiveActivityPrioritizer`, `LiveActivityAlertSettings` |
| `data/preferences/` | All settings (DataStore) | `AuroraPreferences` |
| `data/premium`, `data/analytics`, `data/release` | Billing, ads, analytics, remote config | out of island scope |
| `ui/components/` | Renderer + shared island pieces | `DynamicIslandPill` (IslandDemoState, dispatch), `IslandFamilyGeometry` (AppleIslandSpec), `IslandMorph`, `IslandPresentationMapper`, `IslandContinuousShape`, `LayeredMiniIslands`, `ReferenceSdpScale` |
| `ui/island/compact`, `ui/island/expanded` | Per-state composables | `AppleCompactPills`, `CompactLiveActivityPills`, `AppleTimerExpanded`, `AppleSystemCards`, `IslandExpandedScaffold` |
| `ui/island/kit`, `ui/island/tokens` | Allowed in-island elements and tokens (D-25/D-28) | `IslandKit`, `IslandLayout`, `IslandReferenceTokens` |
| `ui/motion/` | Spring tokens | `AppMotion` |
| `ui/screens/`, `ui/kit/`, `ui/theme/`, `ui/dialogs/` | Settings app | `MainContainerScreen`, `PlaygroundScreen`, `AppKit`, `AppTheme` |
| `playground/` (main) + `app/src/debug/.../playground/` | Gallery + debug Island Lab | `PlaygroundGallery`, `DynamicIslandPlaygroundActivity` |

## 3. Rules that shape the code

| Rule | Where it is enforced |
|---|---|
| One state, one renderer: playground and production both render `DynamicIslandPill` | `IslandPresentationMapper`, playground |
| Policies are pure Kotlin objects with unit tests in `app/src/test/...` (112 test files) | `data/**` |
| Sizes only from `AppleIslandSpec` / `IslandFamilyGeometry`; per-family tokens preferred over shared ones | `ui/components/IslandFamilyGeometry.kt` |
| Inside the island only kit elements, `IslandAccent` colours, `IslandType` text | `ui/island/kit/IslandKit.kt`, `IslandKitGuardTest` |
| Overlay window wraps content (D-11); relayout only when params change | `IslandOverlayService` |
| No mock data in production renderers (D-15, D-29) | renderers |

## 4. Tests

- JVM unit tests: `app/src/test/java/com/blur/notch/notificationbar/**` (engine, policies, geometry, morph curves). Run only when asked: `./gradlew :app:testDebugUnitTest`.
- Instrumented: `app/src/androidTest/...` (`IslandCatalogInstrumentedTest` renders 327 cases, `IslandSafeAreaInstrumentedTest`, `TouchTargetAccessibilityTest`).
