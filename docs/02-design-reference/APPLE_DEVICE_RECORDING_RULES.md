---
title: Apple device recordings - measured rules
summary: First-pass measurements from appleexample/ recordings, trigger->state rulebook T1..T14, motion grammar G1..G6, small-state rules S1..S7.
tags: [design, apple, motion, measurements, rules]
---
# Apple device recordings — measured island rules

**TL;DR:** Rules (T1..T14, G1..G6, S1..S7) are valid. Sizes in section 1 are first-pass fractions; several were re-measured (flashlight, Face ID, charging, alarm, split) - use docs/FACTS.md. The Our-code-today / Planned-fix paragraphs are historical (2026-11-16).

Source: appleexample/ (8 photos, 7 screen recordings), measured 2026-11-16 with tools/island_parity/measure_island.py (60 fps sampling, top-edge width with corner correction). Fractions are of screen width; x393 = pt.

## 1. Measurements (fractions of screen width, ×393 = pt)
Every size below was measured at the top edge of the island with a corner correction (`W` = width, `H` = height). The recording phone is ~393–402 pt wide.

| State | W | H | pt (≈) | Source |
|---|---|---|---|---|
| Plain island (camera pill, HIG) | 0.32 | 0.093 | 125 × 36.7 | HIG |
| Island + screen-recording dot (minimal) | 0.453 | 0.096 | 178 × 37.7 | v7, v6, v4 idle |
| "Waist" during content swaps | 0.34–0.38 | 0.096 | 134–149 | all |
| Silent alert, normal size | 0.635 | 0.096 | 250 × 37.7 | v7 2.97 s |
| Ring alert, normal size | 0.546 | 0.096 | 215 × 37.7 | v7 8.1 s |
| Silent / Ring, large (Action-button hold) | 1.65× / 1.50× the dot pill | 1.53× pill | 285 / 258 × 56 | v1 6.6 s, 10.2 s |
| Charging | 0.807 | 0.096 | 317 × 37.7 (ours: 321 ✓) | v6 5.1 s |
| Split: main pill / detached bubble / gap | ~0.40 / ~0.096 circle / ~0.018 | 0.096 | 156 / 37 / 7. The pair is centred as a group, so the main pill shifts left | v2 3.0 s |
| Stopwatch, expanded | 0.96 | 0.221 | 377 × 87, capsule | v2 6.5 s |
| Alarm, expanded | ~0.95 | ~0.23 | ~374 × 90, capsule | v5 13.5 s |
| Face ID in-app (auth) | 0.365 square | 0.365 | 143 × 143, radius ~32 | v4 2.3 s |
| Face ID unlock (lock screen → home) | ~0.48 | 0.096 | ~190 × 37.7 | v5 0.5 s |
| Flashlight card | ~0.59 | ~0.82 | ~232 × 322, radius ~50 | v3 2.6 s |

## 2. Trigger → state rulebook
| # | Trigger (iOS) | Island response | Ends by | Android trigger we can observe |
|---|---|---|---|---|
| T1 | Silent toggled from Control Center or a switch | **Normal-size alert**: Silent (bell.slash on a red capsule + red "Silent") or Ring (white bell + white "Ring") | auto after **2.4 s** | `RINGER_MODE_CHANGED`, not the sticky broadcast |
| T2 | Action-button **hold that completes** | **Large alert** (taller, bigger text). It opens showing the new mode dimmed and blurred, then sharpens and the bell animates (wiggle, or slash draws in) when the change succeeds | auto after **1.5 s** | the user taps **our** Silent toggle (island control / app). We can't see Android's own mode-change keys |
| T3 | Action-button **short press** (cancelled) | Island swells +12% W / +50% H for ~100 ms, then falls back through the waist. No mode change | ~0.7 s | press on the island without the action completing |
| T4 | Charger plugged in | Charging alert | auto after **2.4 s** | `ACTION_POWER_CONNECTED` |
| T5 | A timed activity starts (stopwatch, timer) while another is live | **Split**: main pill shows the newest activity's glyph; the older one becomes the right bubble | activity ends → bubble merges | progress or chronometer notification |
| T6 | **Tap** on a compact activity | Press swell (+4% W, +10% H, ~170 ms) → bubble merges → waist → **expanded** controls | **auto-collapse after ~1.7 s** idle; stays while the user interacts | tap on overlay |
| T7 | Button inside expanded (pause) | Icons swap in place (pause → play, reset → ✕); size unchanged | — | control action |
| T8 | ✕ / stop in expanded | Shrink below idle (waist) → regrow to idle; bubble activity becomes the main pill | ~0.7 s | control action |
| T9 | Flashlight on (Control Center) | Old content fades, holds the waist ~250 ms, then the **tall flashlight card** | auto after **~2.3 s** → compact torch glyph (+ bubble) | `CameraManager.TorchCallback` |
| T10 | Alarm fires | **Expanded alarm** grows in width and height together, content blurs in | stays until Snooze / ✕ | alarm-category notification |
| T11 | In-app biometric auth | Square Face ID: spinning ring → circle → check draws → hold ~0.6 s → collapse | ~1.6 s | not observable on Android → **skip** |
| T12 | Unlock with Face ID | **Compact**: green face glyph at left, green check-circle at right, both blur in | auto after **~1 s** | `USER_PRESENT` on a secure keyguard |
| T13 | Screen recording | Dot pill. Tap → expanded "● 00:05 / Screen Recording" + stop. On stop → "Recording Saved to Photos" + thumbnail (transient) | live / ~3 s | recording notification (screen-recorder packages) |
| T14 | Voice memo | Red waveform + red time + stop | live | recorder notification |

## 3. Motion grammar (measured, applies to every row above)
- **G1 Content leaves first.** Old content blurs and fades out over ~100–130 ms before the shape moves. A live dot fades out, then back in after collapse.
- **G2 Swaps go through the base pill.** When the content changes and both ends are non-empty, width first drops to the empty base pill (0.34–0.38, ~200 ms), then springs to the target (~330–370 ms). New content blurs in during the last ~60% of the grow. Overshoot ≤1% for pill states, ~+18% for the large ringer (0.777 → 0.656).
  - Example: Silent 0.453 → 0.343 (2.40–2.60 s) → 0.635 (2.97 s).
- **G3 Collapse to idle:** content out → shrink below the idle width (0.36–0.38) → regrow to idle with ≤1% overshoot (Charging 7.57 → 7.80 → 8.07 s).
- **G4 Compact → expanded:** if started by touch, a press swell first; then G2's waist; then width and height grow together (~370 ms, no visible overshoot). **Expanded → compact on timeout** goes straight down with no waist, and the bubble buds off near the end (v2 8.23 → 8.97 s, ~700 ms).
- **G5 Shape variants:** expanded = capsule (radius = h/2) when h ≤ ~90 pt. The Face ID square uses radius ≈ 0.22 × side; the flashlight card ≈ 0.22 × width.
- **G6 Holds:** normal alerts 2.4 s, large ringer 1.5 s, Face ID unlock ~1 s, auto-collapse after tap 1.7 s, flashlight ~2.3 s.

## 3b. Small island states (minimal: attached + detached)
Zoomed 20 fps crops: v2 1.9–3.1 s (split appears), 5.65–6.25 s (tap merges), 8.2–9.1 s (split re-appears), v7 0–2 s (dot).

- **S1 Attached minimal (single tiny activity, e.g. screen recording).**
  - The base island widens 125 → ~178 pt and shows one red dot at the leading edge.
  - The dot is ~13 pt across, centred half a pill-height from the left edge (concentric).
  - It **breathes**: scale ~1.15 ↔ 1.0 and brightness ~0.8 ↔ 1.0, period ~1.5–2 s.
  - On a dark background a thin red **keyline** outlines the pill (v2 1.9 s, Clock app). This is the HIG `keylineTint`.
- **S2 Detached bubble.**
  - A **circle exactly the pill height** (~37 pt), ~7 pt gap, content centred (the same breathing dot).
  - It appears by **budding**: the dot fades out → the island drops to the empty base pill → a blob grows out of the right end, joined by a visible neck (metaball, v2 2.40–2.45 s) → it snaps free and slides right.
  - The dot fades into the bubble blurred → sharp.
  - At the same time the main pill grows left and its glyph blurs in. The stopwatch glyph also draws its ring stroke in.
- **S3 Layout.** Main + gap + bubble is **centred as one group**, so the main pill shifts left of centre.
  - In the split, the main pill shows **only the leading glyph** (no time); it is ~156 pt.
  - With one activity, the same activity shows full compact (glyph + time, photo 3).
- **S4 Who goes where.** The newest or most relevant activity is attached (main pill). The older one is detached (bubble).
- **S5 Tap the main pill.**
  - Press swell (both shapes, +4% W / +10% H).
  - The bubble slides back in, the neck forms and it is absorbed (~150 ms), while both contents blur out.
  - Then the waist, then expanded.
- **S6 Expanded → split on timeout.** Monotonic shrink; the bubble buds off during the last ~40% (v2 8.43 s) and settles by 8.97 s.
- **S7 One activity ends.** The bubble merges into the pill, then the waist, then the survivor becomes full compact. If nothing is left, the island returns to idle.

**Our code today:**
- `usesCompanionBubble()` is true only for `NotificationWithMusicCompact` (`DynamicIslandPill.kt:285`). The bubble is a separate `Box` that **scales/alpha-pops from 0** (L1512–1530).
- No neck or bud, no group centring, no dot breathing, no keyline. Screen recording has no attached-dot minimal.

**Planned fix (step 4):**
- Make the split generic: any two live activities, ranked per S4.
- Draw the pill and bubble from one `Canvas` path with a neck. The neck's width follows the bubble's distance, using cubic bridges, the same on all API levels (no `RenderEffect` dependency).
- Add the group-centring offset, an `AttachedDot` minimal (S1) with breathing via `rememberInfiniteTransition` read in `graphicsLayer`, and a keyline border only when the background behind the island is dark (use the theme as a proxy).

