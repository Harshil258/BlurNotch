---
title: Fix island layout parity
summary: Step-by-step pixel-parity loop - measure the iOS reference frame, render ours, measure, compare side by side, fix tokens, re-measure. Tolerances and scale constants included.
tags: [workflow, parity, layout, geometry, measurement]
---
# Fix island layout parity (iOS -> our island)

> D-53 uses the 411 dp Pixel 9 design calibration as a ceiling. Smaller displays use a reduced shell and content scale. Available width still bounds the final shell. Historical reference measurements retain their original units and capture conditions.


**TL;DR:** Measure the settled iOS frame in pixels, convert to pt (393 / frame width), render ours on the Fold emulator in light mode, measure the same elements, compare with a side-by-side sheet, then change tokens (per-family first). Tolerance: +/-1 pt sizes, +/-1 sp text, +/-1.5 pt on soft video edges.

## Inputs

| Need | Where |
|---|---|
| iOS videos/photos | `appleexample/` (ref id = last 6 digits of `AiMess_Video_1794824NNNNNN.mp4`) |
| Contact sheets / overviews | `docs/02-design-reference/evidence/apple-video/OV_*.jpg`, `PHOTOS.jpg` |
| Already measured values | [ISLAND_REFERENCE_LAYOUT_SPECS](../02-design-reference/ISLAND_REFERENCE_LAYOUT_SPECS.md), [FACTS](../FACTS.md) |
| Current tokens | `ui/components/IslandFamilyGeometry.kt` (`AppleIslandSpec`, `targets`), `ui/island/tokens/IslandLayout.kt`, `ui/island/tokens/IslandReferenceTokens.kt` |
| Which composable draws the state | [STATE_CATALOG](../STATE_CATALOG.md) |

## Steps

1. Check [FACTS](../FACTS.md) and the "Results" table in ISLAND_REFERENCE_LAYOUT_SPECS. If the state is already PASS, stop and ask what is wrong.
2. Get reference frames: `python tools/island_parity/extract.py <dir_with_mp4s> <out_dir>` (20 fps top crops + sheets) and/or `overview.py` (40-frame overview). Pick a **settled** frame (shape not moving for 3+ frames).
3. Measure the reference in pixels (island W x H, top, padding, icon size/x/y, text cap height/baseline/colour, gaps, button diameters). Convert: `pt = px * 393 / frame_width` (videos: 384 px = 393 pt). Do NOT use `M_*.txt` heights (~10 % high).
4. Corner check (cards only): `tools/island_parity/curves.py` / `run_curves.py` fit radius + smoothing.
5. Render ours on emulator-5556 (light mode): trigger the real state ([EMULATOR_AND_DEVICE_TESTING](EMULATOR_AND_DEVICE_TESTING.md)) or `gallery_state=<State>` in the playground.
6. Measure ours: `cmeas.py` (element boxes), `tmeas.py` (timer), `gmeas.py` (gallery screenshot), `meas.py` (recording size log). Ours: folded = 2.4375 px/dp x 1.094 scale.
7. Build a sheet ref | ours | 50 % overlay with `final.py`; save to your scratchpad.
8. Fix in this order:
   - If the island W/H is off -> `AppleIslandSpec` token (per state) in `IslandFamilyGeometry.kt`.
   - If only one state is off -> add/adjust a per-family token; do NOT change a shared token used by other states.
   - If inner padding is doubled -> check `compactContentInset` (zero-shell-inset list) in `DynamicIslandPill.kt` ~L555.
   - If content is scaled wrong -> `AppleIslandSpec.contentScale` / `ReferenceSdpScale.kt`.
   - If padding/type inside expanded -> `IslandLayout` / `IslandType` tokens (D-25).
9. Build once ([BUILD_AND_VERIFY](BUILD_AND_VERIFY.md)), re-render, re-measure.
10. Record: update the Results table in ISLAND_REFERENCE_LAYOUT_SPECS, the fact in FACTS (mark old value superseded), the row in [STATE_CATALOG](../STATE_CATALOG.md) parity column, and copy the final small sheet/CSV into `docs/02-design-reference/evidence/parity-<date>/`.

## If X then Y

| If | Then |
|---|---|
| No clean reference frame exists | Write "no clean ref" - do not invent a number |
| Folded and unfolded disagree | Check available width, side clearance, cutout, and split reservation. Check the 411 dp scale ceiling in D-53. |
| Text looks right but box is 1-2 pt small | Anti-aliasing; compare columns, not single pixels |
| Change would alter many states | Stop; ask the owner or add a per-family token |

## Don't

- Don't guess sizes from memory or HIG when a measured value exists.
- Don't pad compact content twice (shell inset + own padding).
- Don't change motion here - use [TUNE_ANIMATION](TUNE_ANIMATION.md).
