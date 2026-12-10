---
title: Docs index - start here
summary: Entry point for every agent - what the app is, the golden rules, reading order by task type, and a map of every doc. Machine-readable twin is INDEX.json.
tags: [index, start, navigation, onboarding]
---
# Docs index - start here

**TL;DR:** This repo is an Android "Dynamic Island" overlay app (`com.blur.notch.notificationbar`, applicationId `com.blur.notch.notificationbar`) that copies the real iPhone island look/motion. Read [ONBOARDING](00-start-here/ONBOARDING.md) (10 min), then route your task with [TASK_ROUTER](TASK_ROUTER.md). Numbers come from [FACTS](FACTS.md); files from [CODE_MAP](CODE_MAP.md); states from [STATE_CATALOG](STATE_CATALOG.md). Machine index: [INDEX.json](INDEX.json).

## Golden rules (binding, from the owner)

1. Plan first for anything non-trivial; after approval execute without stopping.
2. Edit all files for a change in one pass, build ONCE (`./gradlew :app:compileDebugKotlin` or `:app:assembleDebug`). No unit tests unless asked.
3. Never commit, stash, reset or overwrite the owner's uncommitted work - edit on top.
4. Never automate on the owner's phone `1A291FDEE004WJ`; use `emulator-5556` (Pixel_10_Pro_Fold).
5. Measure, don't guess: sizes/timings come from settled iOS frames (`appleexample/`), never from memory or the `M_*.txt` heights.
6. Owner decisions win: UX-C01..C15 + newest D-xx in [DECISIONS](01-product/DECISIONS.md). Log every deliberate deviation as a new D-xx.
7. No fake data in production renderers; "code done" is not PASS until a device frame exists.
8. Minimal comments in code (one-line `//` for real gotchas only); reference app and SmartIsland are for ideas/assets, never copied code.

## Reading order by task type

| Task type | Read in order |
|---|---|
| First time in the repo | [ONBOARDING](00-start-here/ONBOARDING.md) -> [ARCHITECTURE](00-start-here/ARCHITECTURE.md) -> [GLOSSARY](00-start-here/GLOSSARY.md) -> [TASK_ROUTER](TASK_ROUTER.md) |
| Island looks wrong (size, padding, corner) | [FIX_ISLAND_LAYOUT_PARITY](04-workflows/FIX_ISLAND_LAYOUT_PARITY.md) -> [FACTS](FACTS.md) -> [STATE_CATALOG](STATE_CATALOG.md) -> [ISLAND_REFERENCE_LAYOUT_SPECS](02-design-reference/ISLAND_REFERENCE_LAYOUT_SPECS.md) |
| Motion feels wrong | [TUNE_ANIMATION](04-workflows/TUNE_ANIMATION.md) -> [ISLAND_ANIMATION_SPECIFICATIONS](02-design-reference/ISLAND_ANIMATION_SPECIFICATIONS.md) -> [APPLE_DEVICE_RECORDING_RULES](02-design-reference/APPLE_DEVICE_RECORDING_RULES.md) |
| Behaviour / gesture / which island opens | [UX spec](01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md) sections 1-2 -> [DECISIONS](01-product/DECISIONS.md) -> [BEHAVIOUR_BASELINE](03-parity-and-qa/BEHAVIOUR_BASELINE.md) |
| Notification not handled | [DEBUG_NOTIFICATION_PAYLOAD](04-workflows/DEBUG_NOTIFICATION_PAYLOAD.md) -> [CODE_MAP](CODE_MAP.md) |
| New state / live activity | [ADD_OR_CHANGE_ISLAND_STATE](04-workflows/ADD_OR_CHANGE_ISLAND_STATE.md) -> [STATE_CATALOG](STATE_CATALOG.md) |
| Testing on emulator | [EMULATOR_AND_DEVICE_TESTING](04-workflows/EMULATOR_AND_DEVICE_TESTING.md) -> [BUILD_AND_VERIFY](04-workflows/BUILD_AND_VERIFY.md) |
| Settings-app screen | [UI_RULES](02-design-reference/UI_RULES.md) |
| Status / what's left | [OPEN_ITEMS](03-parity-and-qa/OPEN_ITEMS.md) -> [PHASE_LOG](03-parity-and-qa/PHASE_LOG_2026-11-18.md) |
| Scripts | [TOOLS](05-tools/TOOLS.md) |

## Map of every doc

| Folder | Doc | One line |
|---|---|---|
| `docs/` | [README](README.md) | This index |
| | [INDEX.json](INDEX.json) | Machine-readable list of every doc (path, title, summary, tags, read_when, status, last_verified) |
| | [TASK_ROUTER](TASK_ROUTER.md) | 32 tasks -> read / edit / verify |
| | [FACTS](FACTS.md) | Atomic numbered facts F-001.. with sources + superseded numbers |
| | [CODE_MAP](CODE_MAP.md) + [code_map.json](code_map.json) | Every important Kotlin file -> responsibility, symbols, deps, when to edit |
| | [STATE_CATALOG](STATE_CATALOG.md) + [state_catalog.json](state_catalog.json) | All 76 IslandDemoStates -> trigger, composable, geometry, reference, parity |
| `00-start-here/` | [ONBOARDING](00-start-here/ONBOARDING.md) | App in 10 minutes |
| | [ARCHITECTURE](00-start-here/ARCHITECTURE.md) | Package map + data flow |
| | [GLOSSARY](00-start-here/GLOSSARY.md) | Terms |
| `01-product/` | [DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE](01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md) | Owner UX spec (binding behaviour) |
| | [DECISIONS](01-product/DECISIONS.md) | D-01..D-88 deviation log |
| | [PRODUCT_AUDIT_D87](01-product/PRODUCT_AUDIT_D87.md) | Product audit, style studio, free vs Pro, pricing, plan (D-87/D-88) |
| | [ANDROID_PLATFORM_CAPABILITY_MATRIX](01-product/ANDROID_PLATFORM_CAPABILITY_MATRIX.md) | What Android can observe |
| `02-design-reference/` | [README](02-design-reference/README.md) | Which design doc to trust |
| | [ISLAND_REFERENCE_LAYOUT_SPECS](02-design-reference/ISLAND_REFERENCE_LAYOUT_SPECS.md) | Measured layout + parity results |
| | [ISLAND_GEOMETRY_AUDIT](02-design-reference/ISLAND_GEOMETRY_AUDIT.md) | Shared geometry rules and measurement coverage |
| | [ISLAND_ANIMATION_SPECIFICATIONS](02-design-reference/ISLAND_ANIMATION_SPECIFICATIONS.md) | T1..T14 + measured choreography |
| | [APPLE_DEVICE_RECORDING_RULES](02-design-reference/APPLE_DEVICE_RECORDING_RULES.md) | Trigger rulebook, motion grammar, small states |
| | [APPLE_DYNAMIC_ISLAND_DESIGN_RULES](02-design-reference/APPLE_DYNAMIC_ISLAND_DESIGN_RULES.md) | Apple HIG rules |
| | [YOUTUBE_VIDEO_FRAME_ANALYSIS](02-design-reference/YOUTUBE_VIDEO_FRAME_ANALYSIS.md) | Third-party video analysis + feature matrix |
| | [UI_RULES](02-design-reference/UI_RULES.md) | Settings-app UI rules |
| | [evidence/README](02-design-reference/evidence/README.md) | Index of sheets, overlays, CSVs, payload sample, video frames |
| `03-parity-and-qa/` | [OPEN_ITEMS](03-parity-and-qa/OPEN_ITEMS.md) | What is left |
| | [PHASE_LOG_2026-11-18](03-parity-and-qa/PHASE_LOG_2026-11-18.md) | Phases 1-6 changes/skips |
| | [D85_SCENARIO_QA](03-parity-and-qa/D85_SCENARIO_QA.md) | D-85 device scenario matrix (debug poster) |
| | [PLAN_COVERAGE](03-parity-and-qa/PLAN_COVERAGE.md) | Plan point status |
| | [PARITY_REGISTER](03-parity-and-qa/PARITY_REGISTER.md) | Reference-app parity resume point |
| | [REFERENCE_PARITY_TRACKER](03-parity-and-qa/REFERENCE_PARITY_TRACKER.md) | Subsystem audit vs reference APK |
| | [ISLAND_QA](03-parity-and-qa/ISLAND_QA.md) | Catalog QA (327 cases) |
| | [BEHAVIOUR_BASELINE](03-parity-and-qa/BEHAVIOUR_BASELINE.md) | UX-C01..C15 vs code (2026-11-16) |
| | [ACCESS_MATRIX](03-parity-and-qa/ACCESS_MATRIX.md) | Gestures/access audit (2026-11-16) |
| | [COMPOSE_IMPLEMENTATION_MATRIX](03-parity-and-qa/COMPOSE_IMPLEMENTATION_MATRIX.md) | Compose code audit (2026-11-16) |
| `04-workflows/` | [BUILD_AND_VERIFY](04-workflows/BUILD_AND_VERIFY.md), [EMULATOR_AND_DEVICE_TESTING](04-workflows/EMULATOR_AND_DEVICE_TESTING.md), [DEBUG_NOTIFICATION_PAYLOAD](04-workflows/DEBUG_NOTIFICATION_PAYLOAD.md), [FIX_ISLAND_LAYOUT_PARITY](04-workflows/FIX_ISLAND_LAYOUT_PARITY.md), [TUNE_ANIMATION](04-workflows/TUNE_ANIMATION.md), [ADD_OR_CHANGE_ISLAND_STATE](04-workflows/ADD_OR_CHANGE_ISLAND_STATE.md) | Step-by-step playbooks |
| `05-tools/` | [TOOLS](05-tools/TOOLS.md) | Every script in `tools/` |

## Outside docs/

| Path | What | Rule |
|---|---|---|
| `appleexample/` | Real iPhone photos + 7 screen recordings (visual/motion truth) | Read only; keep in place |
| `referenceapp/` | Decompiled reference Android app `com.dynamicisland.notchscreenview` 6.61: APK/XAPK, `decompiled/` (sources + resources), `decoded_layouts/`, `layout_specs_summary.json`, `exact_reference_specs.json`, `resources_dump.txt` | Git-ignored; ideas/assets only, never copy code |
| `tools/` | Scripts ([TOOLS](05-tools/TOOLS.md)) | Edit hard-coded paths before running |
| `app/` | The Android app | See [CODE_MAP](CODE_MAP.md) |

## Keeping docs healthy

- New fact or number -> add an F-number to FACTS (mark the old one superseded). New deviation -> D-xx in DECISIONS. New doc -> add it to this map and to INDEX.json.
- `docs/CODE_MAP.md`, `code_map.json`, `STATE_CATALOG.md`, `state_catalog.json` were generated from source on 2026-11-18; after big refactors re-check paths (every path in them existed on that date).
