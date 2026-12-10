---
title: Design reference - which doc to trust
summary: Authority order for visual/motion numbers, one line per design doc, and the list of superseded values so nobody re-uses an old number.
tags: [design, reference, authority, superseded]
---
# Design reference - which doc to trust

**TL;DR:** Current numbers = code tokens (`AppleIslandSpec`, `IslandMorphSpec`, `AppMotion`) summarised in [FACTS](../FACTS.md). Measured evidence = [ISLAND_REFERENCE_LAYOUT_SPECS](ISLAND_REFERENCE_LAYOUT_SPECS.md) "Results" table. Everything else is background; when numbers disagree, use FACTS and its "Superseded numbers" table.

## Authority for a visual/motion number (highest first)

1. Measured pixels of a settled iOS frame (`appleexample/`) -> recorded in ISLAND_REFERENCE_LAYOUT_SPECS / FACTS.
2. Current code tokens (they were set from 1).
3. [ISLAND_ANIMATION_SPECIFICATIONS](ISLAND_ANIMATION_SPECIFICATIONS.md) "Reference video measurements" (D-34) section.
4. [APPLE_DEVICE_RECORDING_RULES](APPLE_DEVICE_RECORDING_RULES.md) (first pass, fractions of screen width; several sizes superseded).
5. [APPLE_DYNAMIC_ISLAND_DESIGN_RULES](APPLE_DYNAMIC_ISLAND_DESIGN_RULES.md) (Apple HIG text; Apple-stated vs estimate labels).
6. Reference Android app (`referenceapp/`) for state coverage and assets only.

## Docs in this folder

| Doc | Use it for | Status |
|---|---|---|
| [ISLAND_REFERENCE_LAYOUT_SPECS](ISLAND_REFERENCE_LAYOUT_SPECS.md) | Element-level measurements ref vs ours; parity results | authoritative (Results table); first two tables are pre-fix |
| [ISLAND_ANIMATION_SPECIFICATIONS](ISLAND_ANIMATION_SPECIFICATIONS.md) | T1..T14 transitions, Apple spring maths, measured choreography | sections 0-6 = estimates; "Reference video measurements" = measured |
| [APPLE_DEVICE_RECORDING_RULES](APPLE_DEVICE_RECORDING_RULES.md) | Trigger -> state rulebook (T1..T14), motion grammar G1..G6, small states S1..S7 | rules valid; sizes in section 1 partly superseded; "Our code today" is historical |
| [APPLE_DYNAMIC_ISLAND_DESIGN_RULES](APPLE_DYNAMIC_ISLAND_DESIGN_RULES.md) | HIG presentations, concentric corners, margins, typography, do-nots | background (Apple-stated) |
| [YOUTUBE_VIDEO_FRAME_ANALYSIS](YOUTUBE_VIDEO_FRAME_ANALYSIS.md) | Feature-by-feature observations from a YouTube review + feature matrix appendix | background, low-medium confidence |
| [UI_RULES](UI_RULES.md) | Binding rules + component contract for the settings app screens | authoritative for app UI |
| [evidence/](evidence/README.md) | Sheets, overlays, CSVs, payload sample, YouTube frames | evidence |

## Superseded values

See the table at the end of [FACTS](../FACTS.md#superseded-numbers-do-not-use). Do not edit the historical docs to "fix" old numbers; add the new number to FACTS and mark the old one there.
