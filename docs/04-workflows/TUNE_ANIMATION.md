---
title: Tune an animation
summary: How to change island motion safely - where each spring lives, how to measure the iOS reference timing frame by frame, and how to verify ours with a screen recording.
tags: [workflow, motion, animation, springs, morph]
---
# Tune an animation

**TL;DR:** Shape motion = `IslandMorphSpec` in `ui/components/IslandMorph.kt`; other springs = `AppMotion` in `ui/motion/AppMotion.kt`. Measure iOS timing from every-frame sheets (30 fps -> ~33 ms per frame), change one constant, record ours with `screenrecord`, compare strips.

## Where things live

| Motion | Constant / function | File |
|---|---|---|
| Waist before grow (0.78x, 180 ms) | `WAIST_RATIO`, `WAIST_MS` | `IslandMorph.kt` |
| Grow width / height | `grow` (k180 z0.95), `growHeight` (k400 z0.72) | `IslandMorph.kt` |
| Collapse dive + reflate | `COLLAPSE_DIVE_MS` 280, `reflate` (k200 z0.8) | `IslandMorph.kt` |
| Shrink T3 | `collapse`, `collapseHeight` (k247) | `IslandMorph.kt` |
| Large ringer | `largeAlertGrow` (k300 z0.56) | `IslandMorph.kt` |
| Content in/out windows | `WAIST_CONTENT_*`, `CARD_CONTENT_*`, `CONTENT_*` | `IslandMorph.kt` |
| Split / merge bubble, content, swipe snap-back | `bubbleSplitSpring`, `bubbleMergeSpring`, `islandContentSpring`, `swipeSnapBackSpring` | `AppMotion.kt` |
| App UI springs | `pressSpring`, `toggleSpring`, `selectionSpring`, `layoutSpring`, `settleSpring` | `AppMotion.kt` |
| Show / hide | `islandVisibilityEnter/Exit` | `IslandVisibilityTransitions.kt` |
| Legacy tokens (avoid) | `IslandMotionTokens` | `ui/island/tokens/IslandMotionTokens.kt` |

Reference numbers: [ISLAND_ANIMATION_SPECIFICATIONS](../02-design-reference/ISLAND_ANIMATION_SPECIFICATIONS.md) ("Reference video measurements") and [FACTS](../FACTS.md) F-050..F-062. Apple spring -> Compose: `stiffness = (2*pi/duration)^2`, `dampingRatio = 1 - bounce`.

## Steps

1. Name the transition (T1..T14) and the reference video (e.g. 387840 = ringer/recording choreography, 439310 = timer split/expand, 459052 = Face ID).
2. Get frame-accurate reference: `tools/island_parity/extract.py` sheets show frame index + ms. Size per frame: `docs/02-design-reference/evidence/apple-video/M_<id>.txt` (fine for timing/width; heights read ~10 % high).
3. Write the target as numbers: start/end width, time to 90 %, overshoot %, when content appears (as % of the grow).
4. Change ONE constant (or one spring). Keep `growHeight` leading width; keep overshoot <= 1 % for pill states.
5. Build once, install on emulator-5556.
6. Record: `a shell screenrecord --bit-rate 20000000 --time-limit 8 /sdcard/m.mp4`, trigger the transition, pull, then `python tools/island_parity/meas.py m.mp4 out fold` -> size log + strip.
7. Compare strips/logs with the reference. Example evidence: `docs/02-design-reference/evidence/parity-2026-11-18/motion/choreo_strip.png`.
8. Update ISLAND_ANIMATION_SPECIFICATIONS (implementation column) and FACTS; add a D-xx row if you deviate from the reference.

## Don't

- Don't call `WindowManager.updateViewLayout` per frame (the window waits for T3 to settle).
- Don't read animated values in composition; read them in `graphicsLayer {}` / draw lambdas.
- Don't exceed 2 s for any island animation; respect reduced motion (150 ms crossfade).
- Known red test `IslandMorphCurveTest.silentSwapPassesWaistThenSettlesWithElasticBounce` predates this work; don't "fix" it blindly.
