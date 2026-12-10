---
title: Tools
summary: What every script in tools/ and tools/island_parity/ does, its inputs/outputs, and how to run it. Most reverse-engineering scripts are one-off and have hard-coded Windows paths.
tags: [tools, scripts, measurement, reverse-engineering, parity]
---
# Tools

**TL;DR:** For island pixel/motion parity use `tools/island_parity/` (current, Python + OpenCV). `tools/*.py` at the top level are mostly one-off reverse-engineering scripts over `referenceapp/` (decompiled reference app) - read them for method, expect to edit paths. Requirements: Python 3 with `opencv-python`, `numpy`, `Pillow`; `imageio-ffmpeg` for `measure_island.py`. Run from the repo root unless stated.

> Many scripts hard-code paths at the top (`C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\...`, a deleted session scratchpad, or `/tmp/svgtools`). Edit those lines before running. Nothing here is wired into Gradle except `test-island-playground.sh` (calls Gradle).

## 1. Island parity (`tools/island_parity/`) - current workflow

| Script | Does | Input -> Output | Run |
|---|---|---|---|
| `extract.py` | Every-3rd-frame (~20 fps) top-32 % crops + labelled sheets (24/sheet, frame + ms) | dir of `.mp4` -> `<out>/<video>/fNNNN.jpg`, `<out>/<video>_sheetNN.jpg` | `python tools/island_parity/extract.py appleexample <out>` |
| `overview.py` | 40-frame overview per video | dir of `.mp4` -> `appleref/OV_<id>.jpg` (relative to cwd) | `python tools/island_parity/overview.py appleexample` |
| `measure.py` | Per-frame island bbox in pt (393/W) | dir of `.mp4` -> `appleref/M_<id>.txt` | `python tools/island_parity/measure.py appleexample` - heights read ~10 % high |
| `measure_island.py` | 60 fps top-edge width/height via ffmpeg (moved from `research/apple-recordings/`) | `<video> <w> <h> [t0] [dur]` -> stdout | edit `FF` (ffmpeg path) first |
| `curves.py` | Fit corner radius + continuous smoothing; Python port of `islandContinuousPath` | hard-coded `A` (appleexample) -> `appleref/curves/*.png` | edit `A`/`OUT` |
| `run_curves.py` | Runs `curves.py` on chosen frames (timer expanded, large ringer...) | frames from `appleexample` | edit list `S` |
| `meas.py` | Size log + strip of size-change frames from OUR screen recording | `meas.py video.mp4 out_prefix fold\|unfold` | as shown |
| `cmeas.py` | Element boxes (white/green/dark-green) inside the island + right padding; also `island()`/`sheet()` helpers | screenshot | imported by `final.py` |
| `tmeas.py` | Timer-specific element measurement (ppt = 2.4375*430/393; ref 384/393) | `tmeas.py <dir>` | as shown |
| `gmeas.py` | Island size in a playground gallery screenshot (pt) | screenshot | small helper |
| `final.py` | PASS/FAIL table + ref/ours/overlay sheets for charging, ring, timer, silent | `final.py <ours_dir> fold\|unfold` -> CSV rows + sheets | edit `L` (reference crops dir) and the `sys.path` line |

Outputs from the last run are archived in `docs/02-design-reference/evidence/` (see its [README](../02-design-reference/evidence/README.md)).

## 2. Host test and screenshot checks

| Script | Does |
|---|---|
| `test-island-playground.sh [SERIAL]` | `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:processReleaseMainManifest`; with a serial also installs and runs `IslandLayoutInstrumentedTest`, `DynamicIslandPlaygroundTest`, then `check-island-playground-screenshots.py`. Writes `build/reports/island-playground/`. Runs unit tests - only when the owner asks |
| `check-island-playground-screenshots.py` | Pixel regression of deterministic Compose fixtures vs `docs/design/playground-goldens` (that folder does not exist in the repo today - unverified) |

## 3. Figma / icon / asset generation ("aurora" = internal codename)

| Script | Does |
|---|---|
| `extract_icons.py` | Builds `ui/icons/IslandVectorCatalog.kt` from iOS 17 Dynamic Island Figma SVG exports |
| `svgkit.py` | Dependency-free SVG reader used by `extract_icons.py` |
| `explore.py` | Clusters a reference SVG into pieces and dumps each (uses `/tmp/svgtools/render.js`) |
| `build_launcher.js` | Renders launcher icons into `app/src/main/res` (needs `/tmp/svgtools/node_modules/sharp`) |
| `extract-aurora-figma.py`, `extract-aurora-exact-glyphs.py`, `build-aurora-exact-glyphs.py` | Figma exports -> exact glyphs -> `ui/icons/FigmaExactGlyphCatalog.kt` |
| `audit-aurora-figma-detail.py`, `report-aurora-figma.py`, `report-aurora-v43.py` | Compare device crops with Figma at design scale; build review indexes (never invent evidence) |
| `capture-aurora-gallery.py`, `index-aurora-gallery.py`, `index-aurora-device-captures.py`, `aurora_gallery_semantics.py` | Capture/crop gallery states on a device by Compose semantics; index captures |
| `aurora-hotswan.py` | HotSwan IDE bridge helper (no APK build/install) |

## 4. Reference-app reverse engineering (one-off, read for method)

All read `referenceapp/decompiled/...` or `referenceapp/decoded_layouts/...` (git-ignored). Many write JSON/MD next to themselves.

| Group | Scripts | Target |
|---|---|---|
| Accessibility service | `analyze_accessibility_service.py`, `inspect_acc_touch.py`, `inspect_touch_methods.py`, `inspect_gestures.py`, `deep_service_audit.py` | `MyAccesibilityService.java`, `service/` |
| Notification service | `analyze_notif_service.py`, `analyze_notif_coroutine.py`, `analyze_floating_service_details.py`, `inspect_on_notif_posted.py` | `FloatingNotifService.java` |
| Obfuscated helpers | `analyze_da_o0.py`, `analyze_da_r.py`, `inspect_da_helpers.py`, `analyze_oe.py`, `extract_oe_detectors.py`, `find_controllers.py`, `inspect_animators.py`, `inspect_motion_transitions.py`, `inspect_f36667b.py` | `da/*.java`, `pb/oe.java`, `pb/ha.java` |
| Layout specs | `analyze_layouts.py`, `analyze_all_reference_layouts.py`, `dump_all_views_and_ids.py`, `extract_layout_specs.py`, `extract_all_reference_specs.py`, `extract_compact_specs.py`, `extract_notif_layout.py`, `extract_timer_layout.py`, `extract_screen_record_layout.py`, `inspect_layouts.py`, `inspect_big_layouts.py`, `inspect_big_notch_layouts.py`, `inspect_small_real.py`, `inspect_small_sections.py`, `inspect_layout_floating_small_real.py`, `inspect_specific_layouts.py`, `inspect_call_layouts.py`, `inspect_clock_weather.py`, `inspect_single_notif.py`, `inspect_single_notif_direct.py`, `inspect_sys_layouts.py`, `inspect_timer_alarm_specs.py`, `read_expanded_specs.py`, `inspect_quick_controls.py`, `Audit-ReferenceLayouts.ps1` | `res/layout/*`, `layout_specs_summary.json`, APK via `aapt2` |
| Resources | `parse_resources.py`, `resolve_resources.py`, `parse_dump.py` | `resources_dump.txt`, APK |
| Settings / prefs | `extract_mbe_keys.py`, `extract_all_mb_e_settings.py`, `extract_all_reference_settings.py`, `check_preferences_keys.py`, `inspect_display_settings.py`, `inspect_settings_vault.py` | `mb/e.java`, `strings.xml` -> `mbe_preference_keys.json` |
| Screens / flows / ads | `analyze_entry_flow.py`, `analyze_main_and_info.py`, `analyze_navigation_and_interactions.py`, `audit_reference_activities.py`, `audit_premium_system.py`, `analyze_reference_ad_placements.py`, `inspect_ad_helpers.py`, `find_dialog_callers.py`, `inspect_dynamic_info.py`, `inspect_notification_activity.py`, `scan_layouts_for_reward.py`, `search_streak.py`, `inspect_streak.py`, `inspect_target_screens.py` | activities, helpers |
| Matrices / reports | `build_complete_interaction_matrix.py`, `build_exhaustive_matrix.py`, `generate_goal5_matrix.py`, `build_goal5_artifacts.py`, `generate_remaining_goal5_artifacts.py`, `generate_interaction_matrix_artifact.py`, `generate_mermaid_artifact.py`, `generate_reference_audit_report.py`, `generate_visual_audit_evidence.py`, `summarize_matrix.py`, `summarize_reference_inventory.py` | write to an old Gemini "brain" folder or tools JSON |
| Our code inspection | `inspect_island_states.py`, `inspect_demo_state.py`, `inspect_pill_branches.py`, `inspect_live_activities.py`, `inspect_catalog_items.py` | enum `IslandDemoState`, `when(state)` branches - superseded by [STATE_CATALOG](../STATE_CATALOG.md) |
| Historic one-offs | `apply_service_improvements.py` (rewrote `IslandOverlayService.kt` once - do not re-run), `install_android_skills.py` (Gemini skills install) | - |

## 5. Data files in `tools/`

| File | Size | What |
|---|---|---|
| `reference_app_full_matrix.json` | 324 KB | Reference app interaction matrix |
| `complete_activity_views.json` | 490 KB | All reference activity views/IDs |
| `reference_activities_audit.json` | 30 KB | Activity audit |
| `mbe_preference_keys.json` | 33 KB | Reference preference keys |
| `reference_island_layouts_audit.txt` | 125 KB | Island layout audit text |
