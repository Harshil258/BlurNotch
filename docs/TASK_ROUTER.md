---
title: Task router
summary: Decision table "if the task is X -> read A, B; edit C; verify with D" for 30 common tasks, so any model can route itself without reading everything.
tags: [routing, tasks, workflow, low-end-models]
---
# Task router

**TL;DR:** Find your task in the table, read only the listed docs, edit only the listed files, verify as listed. Always also follow [BUILD_AND_VERIFY](04-workflows/BUILD_AND_VERIFY.md). Code paths are relative to `app/src/main/java/com/blur/notch/notificationbar/`. If no row fits: read [ONBOARDING](00-start-here/ONBOARDING.md) + [CODE_MAP](CODE_MAP.md), then ask the owner.

| # | If the task is... | Read | Edit | Verify with |
|---|---|---|---|---|
| 1 | Island size of one state is wrong vs iPhone | [FIX_ISLAND_LAYOUT_PARITY](04-workflows/FIX_ISLAND_LAYOUT_PARITY.md), [FACTS](FACTS.md), [STATE_CATALOG](STATE_CATALOG.md) | `ui/components/IslandFamilyGeometry.kt` | emulator screenshot + `cmeas.py`; update LRS Results |
| 2 | Padding / icon position inside a compact pill | FIX_ISLAND_LAYOUT_PARITY, STATE_CATALOG | the pill's composable (`ui/island/compact/*`), `compactContentInset` in `DynamicIslandPill.kt` | `cmeas.py` side-by-side |
| 3 | Padding / text size inside an expanded card | [DECISIONS](01-product/DECISIONS.md) D-25/D-28, STATE_CATALOG | `ui/island/tokens/IslandLayout.kt` or the card file in `ui/island/expanded/` | playground `gallery_state` screenshot |
| 4 | Corner looks too round/square | FACTS F-020/F-033/F-034, `evidence/curves/` | `IslandFamilyGeometry.cornerSmoothing`, `AppleIslandSpec` radius | `curves.py` overlay |
| 5 | Grow/collapse animation feels wrong | [TUNE_ANIMATION](04-workflows/TUNE_ANIMATION.md), [ISLAND_ANIMATION_SPECIFICATIONS](02-design-reference/ISLAND_ANIMATION_SPECIFICATIONS.md) | `ui/components/IslandMorph.kt` (`IslandMorphSpec`) | `screenrecord` + `meas.py` strip |
| 6 | Content fade/blur timing during a morph | TUNE_ANIMATION, FACTS F-055 | `IslandMorphSpec.*CONTENT*` | recording strip |
| 7 | Button press / toggle / app UI spring | TUNE_ANIMATION, FACTS F-058 | `ui/motion/AppMotion.kt` | manual on emulator |
| 8 | Split bubble / merge with two activities | [APPLE_DEVICE_RECORDING_RULES](02-design-reference/APPLE_DEVICE_RECORDING_RULES.md) S1-S7, FACTS F-028 | `DynamicIslandPill.kt` (companion), `AppMotion.bubble*`, `IslandState.LiveActivity.companion` | two timers on emulator (`SET_TIMER` twice) |
| 9 | Add a new island design/state | [ADD_OR_CHANGE_ISLAND_STATE](04-workflows/ADD_OR_CHANGE_ISLAND_STATE.md) | model, mapper, `DynamicIslandPill.kt`, geometry | playground + build |
| 10 | A real app's notification is not shown / shown wrong | [DEBUG_NOTIFICATION_PAYLOAD](04-workflows/DEBUG_NOTIFICATION_PAYLOAD.md) | `data/notification/NotificationEventPolicy.kt`, `service/IslandNotificationListener.kt` | pulled `notifications.jsonl` + `logcat -s IslandEngine` |
| 11 | Timer/alarm/stopwatch not detected or wrong state | DEBUG_NOTIFICATION_PAYLOAD, FACTS F-079 | `data/liveactivity/NotificationLiveActivityMapper.kt`, `data/notification/ClockNotificationClassifier.kt` | `SET_TIMER` on emulator |
| 12 | Delivery / sports / navigation / recorder live activity | DEBUG_NOTIFICATION_PAYLOAD | `NotificationLiveActivityMapper.kt`, `ReferenceRecordingNotificationCatalog.kt`, `ui/components/live/*` | real payload sample |
| 13 | Tap / long press / swipe does the wrong thing | [UX spec](01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md) section 1-2, DECISIONS D-01/D-02/D-33, [ACCESS_MATRIX](03-parity-and-qa/ACCESS_MATRIX.md) | `data/model/IslandInteractionPolicy.kt`, gesture code in `DynamicIslandPill.kt` / `IslandOverlayService.kt` | emulator tap |
| 14 | Notification pager / preview / idle-out / mini-island rule | UX spec, DECISIONS D-32, [BEHAVIOUR_BASELINE](03-parity-and-qa/BEHAVIOUR_BASELINE.md) | `data/notification/IslandBehaviorEngine.kt` (pure) | unit test (only if asked) + emulator notifications |
| 15 | Which state wins when two things happen (call vs notification vs timer) | UX spec section 7.4, FACTS F-078/F-082 | `LiveActivityPrioritizer.kt`, `LiveActivitySurfacePolicy.kt`, `NotificationInterruptionPolicy.kt`, `IslandStateManager.kt` | emulator: timer + notification |
| 16 | Hold/linger duration of an alert (charging, ringer, Face ID...) | FACTS F-080/F-081, APPLE_DEVICE_RECORDING_RULES G6 | `service/IslandStateManager.kt`, `LiveActivityModels.lingerMillis` | stopwatch on emulator |
| 17 | Charging / silent / volume / Bluetooth trigger | [EMULATOR_AND_DEVICE_TESTING](04-workflows/EMULATOR_AND_DEVICE_TESTING.md) | `service/IslandOverlayService.kt` receivers, `BatteryStateReceiver.kt`, `AudioVolumeObserver.kt` | `dumpsys battery`, `cmd audio set-ringer-mode` |
| 18 | Quick Controls (Action island) tiles or collapse | DECISIONS D-33 | `ui/components/ActionControlIsland.kt`, `service/ActionSystemController.kt`, `data/model/ActionIslandModels.kt` | emulator idle tap |
| 19 | Torch / flashlight card | DECISIONS D-33, FACTS F-033/F-075 | `ActionSystemController.kt` (torch callback), `ui/island/expanded/AppleSystemCards.kt` | `evidence/parity-2026-11-18/torch/` strips |
| 20 | Island position/size on foldables or odd screens | FACTS F-021 | `AppleIslandSpec.contentScale`, `data/model/IslandPlacementPolicy.kt` | `adb emu fold/unfold` |
| 21 | Overlay window clips or swallows touches | DECISIONS D-11, [PARITY_REGISTER](03-parity-and-qa/PARITY_REGISTER.md) A0 | `service/IslandOverlayService.kt` (`syncTouchWindow`, layout params) | `dumpsys window` + taps outside island |
| 22 | Hide island in landscape / fullscreen / some apps | PHASE_LOG Phase 5 | `data/model/OverlayDisplayPolicy.kt`, `IslandOverlayService` | emulator rotate |
| 23 | Lock-screen privacy / sensitive text | UX spec section 9 | `data/model/LockScreenPrivacyPolicy.kt` | locked emulator |
| 24 | Settings-app screen looks wrong | [UI_RULES](02-design-reference/UI_RULES.md) | `ui/screens/*`, `ui/kit/*`, `ui/theme/AppTheme.kt` | screenshot on emulator |
| 25 | Add a new setting | UI_RULES | `data/preferences/AuroraPreferences.kt`, the screen in `ui/screens/` | build; check a runtime reader exists |
| 26 | Icon/glyph inside the island | DECISIONS D-28, [TOOLS](05-tools/TOOLS.md) section 3 | `ui/components/AppleIcons.kt`, `ui/icons/*` | playground screenshot |
| 27 | "What is left / status?" | [OPEN_ITEMS](03-parity-and-qa/OPEN_ITEMS.md), [PHASE_LOG](03-parity-and-qa/PHASE_LOG_2026-11-18.md) | nothing | - |
| 28 | Compare with the reference Android app | PARITY_REGISTER, [REFERENCE_PARITY_TRACKER](03-parity-and-qa/REFERENCE_PARITY_TRACKER.md), TOOLS section 4 | read `referenceapp/decompiled/` (never copy code) | - |
| 29 | Is this Android-feasible? | [ANDROID_PLATFORM_CAPABILITY_MATRIX](01-product/ANDROID_PLATFORM_CAPABILITY_MATRIX.md) | - | - |
| 30 | Build / test / install | BUILD_AND_VERIFY, EMULATOR_AND_DEVICE_TESTING | - | `./gradlew :app:compileDebugKotlin` |
| 31 | Run or fix a measurement script | TOOLS | `tools/island_parity/*` (edit hard-coded paths) | script output |
| 32 | Record a new decision or deviation | DECISIONS (append next D-xx) | `docs/01-product/DECISIONS.md`, FACTS if a number changed | - |

## Universal stop rules

- About to commit, stash, reset, or overwrite an owner file -> STOP.
- About to run unit tests without being asked -> STOP.
- About to use device `1A291FDEE004WJ` for automation -> STOP.
- About to invent a size, timing or payload field -> STOP, measure or write "unverified".
