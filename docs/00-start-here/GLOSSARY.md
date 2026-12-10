---
title: Glossary
summary: Definitions of project terms (IslandState, IslandDemoState, compact/split/expanded, live activity, mini-island, action island, waist, contentScale, sdp, D-xx/UX-Cxx/PD-xxx...) with the file that defines each.
tags: [glossary, terms, onboarding]
---
# Glossary

**TL;DR:** Look up a word here before guessing. Paths are relative to `app/src/main/java/com/blur/notch/notificationbar/`.

| Term | Meaning | Defined in |
|---|---|---|
| Island / pill | The black shape over the camera cutout drawn by the overlay | `ui/components/DynamicIslandPill.kt` |
| `IslandState` | Runtime state (sealed class, 17 variants) produced by services | `data/model/IslandState.kt` |
| `IslandDemoState` | One of 76 visual designs; what the renderer draws. Named "demo" for history - it is used in production too | `ui/components/DynamicIslandPill.kt` (enum) |
| Mapper | `resolveOverlayDemoState(IslandState) -> IslandDemoState` | `ui/components/IslandPresentationMapper.kt` |
| Idle | Empty island (125.33 x 36.67) | `AppleIslandSpec.idleWidth` |
| Minimal | Default `IslandState` at start; same idle size. In Apple terms "minimal" = the tiny view used when 2+ activities run | `IslandState.Minimal` |
| Compact | One-row pill with leading + trailing content, pill height 36.67 | `isCompactPresentation()` |
| Expanded | Card-size island (usually 369 wide, 84+ high, R44) shown on tap, long press or alert | `IslandPresentationMode.EXPANDED` |
| Split / companion bubble | Two activities: main pill (160) + gap (7) + circle bubble (pill height). iOS "attached + detached minimal" | `AppleIslandSpec.splitMainWidth/splitGap`, `IslandState.LiveActivity.companion` |
| Bud / neck | The metaball-like bridge when the bubble splits off or merges | `drawIslandBudNeck` in `IslandMorph.kt` |
| Live activity | Ongoing task shown on the island (timer, delivery, navigation, recording...) | `LiveActivityKind`, `LiveActivityInfo` in `data/model/LiveActivityModels.kt` |
| Notification-backed activity | A live activity mapped from a real notification payload | `NotificationLiveActivityMapper` |
| Preview | Short automatic expanded view of a new notification before it goes compact | `IslandBehaviorEngine` (StartPreviewTimer) |
| Idle-out | Compact notification pill returns to idle after 5 s, queue kept (D-32) | `StartCompactIdleTimer` / `CompactIdleTimeout` |
| Pager | Horizontal newest-first list of notifications when 2+ are queued (UX-C03) | `ui/components/NotificationIsland.kt` |
| Mini-island / child | Small island under the main one for arrivals while the user reads (UX-C11..C15) | `ui/components/LayeredMiniIslands.kt` |
| Action island / Quick Controls | Expanded grid of tiles (torch, toggles, apps, shortcuts); idle tap or long press on a notification | `ActionControlIsland.kt`, `ActionSystemController.kt`, `data/model/ActionIslandModels.kt` |
| HUD | Short status alert (charging, volume, ringer, Bluetooth) | `IslandState.Charging/RingerVolume/...` |
| Large ringer | Taller (56) Silent/Ring alert shown when our own Silent toggle is used (iOS Action-button hold) | `IslandState.RingerMode.large` |
| Waist | Empty base pill (~0.78x width, 135.5 pt) the shape passes through before a grow or after a collapse | `IslandMorphSpec.WAIST_RATIO`, `AppleIslandSpec.waistWidth` |
| Reflate | The spring back to idle width after the collapse dive | `IslandMorphSpec.reflate` |
| Press swell | +6 % W / +10 % H bulge on touch before a morph (replaced the old 0.96 shrink) | `DynamicIslandPill.kt`, D-12 |
| `contentScale` | Smallest display width clamped to 320–411 dp, divided by 393. See D-53. | `AppleIslandSpec.contentScale` |
| sdp | Reference-app scalable dp (bucket/300 dp); used only for migrated expanded content slots | `ReferenceSdpScale.kt` |
| Zero-shell-inset list | Compact states whose composable owns its padding, so the shell adds none | `compactContentInset` in `DynamicIslandPill.kt` (~L555) |
| Continuous corner / smoothing | Squircle corner (figma-squircle port); 0 = circular. Pills use 0 | `IslandContinuousShape.kt`, `IslandFamilyGeometry.cornerSmoothing` |
| Family geometry | Width/height/radius target per `IslandDemoState` | `IslandFamilyGeometry.targets/target()` |
| T1..T14 | Transition IDs (appear, bloom, collapse, width change, swap, split, merge, dismiss, press, long press, swipe, digit roll, progress, waveform) | [ISLAND_ANIMATION_SPECIFICATIONS](../02-design-reference/ISLAND_ANIMATION_SPECIFICATIONS.md) |
| G1..G6, S1..S7 | Measured motion grammar and small-state rules from the iPhone recordings | [APPLE_DEVICE_RECORDING_RULES](../02-design-reference/APPLE_DEVICE_RECORDING_RULES.md) |
| UX-C01..C15 | Owner-approved interaction decisions (binding) | [UX flow spec](../01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md) |
| PD-001..038 | Architect defaults (not owner-approved; tunable with evidence) | same |
| A01..A40, U01..U18, C01..C12, P01..P20 | Acceptance scenario IDs (Appendix B of the UX spec) | same |
| D-01..D-34 | Decision log: deliberate deviations; newest wins | [DECISIONS](../01-product/DECISIONS.md) |
| Reference app | `com.dynamicisland.notchscreenview` 6.61 decompiled in `referenceapp/` (git-ignored) | [PARITY_REGISTER](../03-parity-and-qa/PARITY_REGISTER.md) |
| `appleexample/` | Real iPhone photos + screen recordings (the visual/motion truth) | repo root |
| Ref video `NNNNNN` | Short id = last 6 digits of `appleexample/AiMess_Video_1794824NNNNNN.mp4` | [FACTS](../FACTS.md) |
| Playground / Island Lab | Debug activity that renders any `IslandDemoState` | `app/src/debug/.../playground/DynamicIslandPlaygroundActivity.kt` |
| Aurora | Internal codename used in preferences, analytics and some tools (`AuroraPreferences`, `tools/*aurora*`) | `data/preferences/AuroraPreferences.kt` |
| "code done, device pending" (📱) | Implemented + unit-tested but not verified on a device frame; never call it PASS | trackers |
