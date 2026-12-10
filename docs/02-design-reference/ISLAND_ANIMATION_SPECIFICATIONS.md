---
title: Island animation specifications
summary: T1..T14 transition specs, Apple spring -> Compose conversion, interruption and reduced-motion rules, spring table, and measured reference-video choreography (D-34).
tags: [design, motion, animation, springs]
---
# Dynamic Island — Animation Specifications (Compose)

**TL;DR:** Sections 0-6 are estimates from Apple guidance; the Reference video measurements section at the end is measured and matches code. Current constants live in IslandMorphSpec / AppMotion (docs/FACTS.md F-050..F-062).

Companion to `APPLE_DYNAMIC_ISLAND_DESIGN_RULES.md`. Labels: **Apple-stated** / **Derived** / **Estimate**.
Apple does **not** publish the spring constants of the system island morphs; every per-transition number
below is an Estimate built on Apple's published spring model and tuned to the observed feel. Validate each
against `docs/02-design-reference/evidence/youtube-video/` frame captures before freezing.

## Sources

- WWDC23-10158 "Animate with springs": https://developer.apple.com/videos/play/wwdc2023/10158/
- SwiftUI `spring(response:dampingFraction:blendDuration:)`: https://developer.apple.com/documentation/swiftui/animation/spring(response:dampingfraction:blendduration:)
- HIG Live Activities: https://developer.apple.com/design/human-interface-guidelines/live-activities
- WidgetKit animating updates: https://developer.apple.com/documentation/widgetkit/animating-data-updates-in-widgets-and-live-activities
- WWDC23-10194 "Design dynamic Live Activities": https://developer.apple.com/videos/play/wwdc2023/10194/
- HIG Motion: https://developer.apple.com/design/human-interface-guidelines/motion
- Compose quick guide / choose API: https://developer.android.com/develop/ui/compose/animation/quick-guide , /choose-api

## 0. Global rules

| Rule | Source | Label |
|---|---|---|
| Live Activity animations max **2 s** | HIG-LA: "maximum duration of two seconds"; WidgetKit doc | Apple-stated |
| No animation on Always-On reduced luminance | HIG-LA, WidgetKit `isLuminanceReduced` | Apple-stated |
| Default text change = **blurred content transition**; added/removed views **fade** | WidgetKit doc | Apple-stated |
| Numbers → numeric content transition; graphics/text in-out → content-replace | WWDC23-10194 | Apple-stated |
| Move existing elements to new positions rather than remove + re-add | HIG-LA | Apple-stated |
| Avoid overlap: only the moving element moves, others fade | HIG-LA | Apple-stated |
| Island should feel like "a living organism, with a deliberate elasticity" | WWDC23-10194 | Apple-stated |
| App→island: "the app swoops up into the Dynamic Island" | WWDC23-10194 | Apple-stated |
| Let people cancel motion; don't make them wait | HIG-M | Apple-stated |
| Springs preserve velocity on retarget ("interruptions feel smooth") | WWDC23-10158 | Apple-stated |
| Bounce: 0 = smooth; ~0.15 brisk; ~0.3 noticeably bouncy; avoid > ~0.4 | WWDC23-10158 | Apple-stated |
| When unsure use bounce 0 | WWDC23-10158 | Apple-stated |
| Different properties may finish at different times — that is correct | WWDC23-10158 | Apple-stated |

## 1. Apple spring → Compose spring

Apple model (WWDC23-10158, code at 19:26): `mass = 1`, `stiffness = (2π ÷ duration)²`, and for
`bounce ≥ 0` damping c = (1 − bounce)·4π ÷ duration (the on-page transcript renders this line garbled as
"1 − 4π × bounce ÷ duration"; the form here is the one consistent with critical damping at bounce 0 —
**Derived**, verify in video at 19:26).

Compose `spring(dampingRatio, stiffness)` uses mass 1 and ζ = c / (2·√k). Substituting:

```
stiffness    = (2π / duration)²            // Derived, identical to Apple
dampingRatio = 1 − bounce        (bounce ≥ 0)   // Derived
dampingRatio = 1 / (1 + bounce)  (bounce < 0)   // Derived (overdamped, "flattened")
```

For the older `spring(response:, dampingFraction:)` API: `stiffness = (2π / response)²`,
`dampingRatio = dampingFraction` (Derived — `response` is "approximate duration", `dampingFraction` is
"fraction of ... critical damping", both Apple-stated in the SwiftUI doc).

SwiftUI default `.spring(response: 0.5, dampingFraction: 0.825)` (Apple-stated defaults) →
**Compose `spring(dampingRatio = 0.825f, stiffness = 157.9f)`** (Derived).

`duration` is a *perceptual* duration, not the settle time — don't gate UI on settle (Apple-stated).
Compose equivalent: start follow-up work on a value threshold or `delay(durationMs)`, not after
`animateTo` returns.

```kotlin
fun appleSpring(durationS: Float, bounce: Float = 0f): SpringSpec<Float> {
    val k = (2f * PI.toFloat() / durationS).let { it * it }
    val z = if (bounce >= 0f) 1f - bounce else 1f / (1f + bounce)
    return spring(dampingRatio = z, stiffness = k)
}
```

Reference values (Derived):

| duration s | stiffness | | bounce | dampingRatio |
|---|---|---|---|---|
| 0.20 | 987.0 | | 0 | 1.00 |
| 0.25 | 631.7 | | 0.10 | 0.90 |
| 0.30 | 438.6 | | 0.15 ("snappy"-like) | 0.85 |
| 0.35 | 322.3 | | 0.20 | 0.80 |
| 0.40 | 246.7 | | 0.25 | 0.75 |
| 0.45 | 195.0 | | 0.30 ("bouncy"-like) | 0.70 |
| 0.50 | 157.9 | | 0.40 (upper limit) | 0.60 |
| 0.60 | 109.7 | | | |

Compose constants for orientation: `StiffnessMediumLow = 400`, `StiffnessLow = 200`,
`DampingRatioLowBouncy = 0.75`. A 0.5 s Apple spring (158) is softer than `StiffnessLow`.

## 2. Island state model

Animate **geometry** as independent `Animatable`s owned by one state holder (Compose guide: gesture-driven
single source of truth → `Animatable` + `animateTo`/`snapTo`):

`width`, `height`, `cornerRadius` (always ≤ height/2), `offsetY`, `scaleX/scaleY` (press + squash),
`contentAlpha`, `contentBlur`, and for split: `detachedX`, `detachedSize`, `bridge` (0..1 metaball).

Render the pill in `Modifier.drawBehind`/`graphicsLayer` inside a fixed-size overlay window sized to the
largest target; **never call `WindowManager.updateViewLayout` per frame** (Estimate — relayout of an overlay
window per frame drops frames). Resize the window once before a grow and once after a shrink.

## 3. Transitions

Format: **From → To · Properties · Apple guidance · Compose spec (all Estimate unless stated)**.

### T1 Appear from sensor
- From: pill = sensor size (≈ cutout rect, or 36.67×36.67 circle), alpha 1 black, content alpha 0.
- To: compact (230×36.67).
- Props: width (sensor→compact), height (hold), content alpha 0→1 + blur 8→0 dp, content scale 0.8→1.
- Apple: "swoops up into the Dynamic Island"; living elasticity.
- Compose: width `appleSpring(0.5, 0.15)` → **ζ 0.85, k 158**; content alpha/blur start at **+80 ms**,
  `appleSpring(0.3, 0)` → **ζ 1.0, k 439**. Optional 2–3 % horizontal overshoot comes from ζ 0.85.

### T2 Compact → Expanded (bloom)
- From: 230×36.67, r 18.33. To: 371×(84..160), r 44 (Apple-stated sizes).
- Props: width, height, radius (18.33→44, clamp ≤ h/2), offsetY 0, compact content fades/blur out while
  expanded content scales 0.9→1 and fades in; elements present in both **move** (shared position, HIG-LA).
- Compose: size `appleSpring(0.45, 0.2)` → **ζ 0.80, k 195**; height may lag width by ~30 ms (organic feel,
  Apple-stated "finish at different times" is fine). Outgoing content `appleSpring(0.2,0)` alpha (k 987);
  incoming content alpha starts at 40 % of size progress, `appleSpring(0.35,0)` (k 322).
  Shared elements: `SharedTransitionLayout` + `Modifier.sharedElement` or animate their `Offset` with the
  size spring.

### T3 Expanded → Compact (collapse)
- Reverse of T2. Collapse must feel quicker than bloom (Estimate, observed).
- Compose: size `appleSpring(0.4, 0.1)` → **ζ 0.90, k 247**; expanded content alpha out immediately
  `appleSpring(0.2,0)`; compact content in after 50 % progress.

### T4 Compact width change (e.g. timer 9:59 → 10:00, new activity type)
- Props: width only; content cross-fades if structure changes.
- HIG-LA: keep wings balanced; shorten data instead of widening.
- Compose: `appleSpring(0.4, 0.15)` → **ζ 0.85, k 247**. Never relayout per digit tick — tabular digits
  keep width constant so this fires only on structural changes.

### T5 Content swap (same size, new activity/session tick)
- Apple-stated: default content-replace = blur + fade; custom = scale/opacity/movement.
- Compose: `AnimatedContent(targetState = activityId, transitionSpec = { (fadeIn(appleSpring(0.3,0)) +
  scaleIn(initialScale = 0.85f)) togetherWith (fadeOut(appleSpring(0.2,0)) + scaleOut(targetScale = 0.85f))
  using SizeTransform(clip = false) })`; blur via `Modifier.blur((1-progress)*6.dp)` (API 31+ only; below,
  skip blur). Spec: in **ζ 1.0 k 439**, out **ζ 1.0 k 987**.

### T6 Split into minimal + detached
- From: compact (one activity). To: attached minimal (leading) + detached circle 36.67 dp (trailing),
  gap 6 dp (Estimate).
- Props: island width shrinks; a blob buds off the trailing edge, stretches (metaball bridge 1→0), detaches,
  then settles; detached content fades in.
- Compose: draw island + detached circle as one `Path` with a gooey bridge (or `RenderEffect` blur + alpha
  threshold on API 31+, `Canvas` metaball path below). Island width `appleSpring(0.5, 0.2)` (**ζ 0.80, k 158**);
  `detachedX` `appleSpring(0.5, 0.25)` (**ζ 0.75, k 158**) — the extra bounce reads as surface tension;
  `bridge` 1→0 `appleSpring(0.3, 0)`.

### T7 Merge back
- Reverse of T6: detached circle travels into the island, bridge 0→1 then pill re-widens to compact.
- Compose: `detachedX` `appleSpring(0.45, 0.15)` (**ζ 0.85, k 195**); island width starts when bridge > 0.5,
  `appleSpring(0.45, 0.15)`.

### T8 Dismiss / collapse into sensor (activity ends)
- HIG-LA: ended activity is removed from the island immediately — so short, no bounce.
- Props: content alpha out first, then width/height → sensor size, then pill alpha 1→0 only if no cutout
  (with a real cutout, keep black so the camera stays hidden).
- Compose: content `appleSpring(0.2, 0)` (k 987); size `appleSpring(0.35, 0)` → **ζ 1.0, k 322**.

### T9 Tap press feedback
- HIG-M: brief, precise feedback; avoid heavy motion on frequent interactions.
- Keep the shell's top edge anchored. Press uses a subtle 1.015× horizontal / 1.02× vertical stretch,
  returning with the shared restrained spring. The same pointer-observed press state covers compact and
  expanded surfaces; child actions keep their own interaction behavior. Reduced motion disables the stretch.
- Do not translate the shell with the finger. A touch is feedback, not a drag handle.

### T10 Long-press expand
- Apple-stated: touch-and-hold compact/minimal → expanded.
- Hold threshold: `ViewConfiguration.getLongPressTimeout()` (default 400–500 ms; Android). During the hold,
  scale grows 1→1.04 to signal pending expansion (Estimate). On threshold: haptic `LongPress`, run T2 with
  the **current scale velocity** carried into the size spring (Animatable keeps velocity).
- Compose: T2 spec **ζ 0.80, k 195**.

### T11 Swipe-to-dismiss / minimise
- Vertical gesture distance selects existing collapse/dismiss behavior, but never moves or squeezes the
  shell with the finger. The shell stays at its window/layout anchor; state changes use the normal island
  morph. Cancelled or below-threshold gestures leave geometry untouched.

### T12 Number / text replacement
- Apple-stated: numeric content transition (`numericText(countsDown:)`) for counters; default text = blur.
- Per-digit roll: only the changed digits animate; direction = count up → roll up, count down → roll down.
- Compose: `AnimatedContent(targetState = digit, transitionSpec = { slideInVertically { dir*it } + fadeIn()
  togetherWith slideOutVertically { -dir*it } + fadeOut() })` per character slot, spec
  `appleSpring(0.35, 0)` → **ζ 1.0, k 322** (Estimate). Requires `"tnum"` digits. Once-per-second timers: use
  ζ 1.0 (no bounce) so a tick never overlaps the next.

### T13 Progress (download, music scrubber, ETA)
- Apple: continuously updating data makes it "feel more alive"; avoid motion for its own sake.
- Compose: `animateFloatAsState(progress, appleSpring(0.6, 0))` → **ζ 1.0, k 110**; for a ring use
  `drawArc` with `StrokeCap.Round`, track radius concentric (outer − margin). Jumps backwards (seek) snap
  with `snapTo` if delta > 20 % (Estimate).

### T14 Waveform (music / recording)
- Continuous, low amplitude; HIG-M warns against sustained oscillation (≈0.2 Hz for visionOS) — keep bars
  driven by real audio level, not a loop, when possible.
- Compose: 4–5 bars, each `Animatable` targeting the latest RMS sample every frame-batch (~60 ms),
  `appleSpring(0.2, 0)` → **ζ 1.0, k 987**. Without audio access, `rememberInfiniteTransition` with per-bar
  random phase, `tween(400–700 ms, FastOutSlowInEasing)`, `RepeatMode.Reverse` (Estimate). Stop when paused
  (bars ease to min height with `appleSpring(0.3,0)`).

## 4. Interruption rules

1. One `Animatable` per property, created once (`remember { Animatable(…) }` in the state holder) — never
   recreate on state change.
2. Retarget by calling `animateTo(newTarget, spec)` from a new coroutine on the same scope; Compose cancels
   the running call and `initialVelocity` defaults to the current `velocity`, so motion stays continuous
   (matches Apple's "velocity it had when it was retargeted"; Apple-stated principle, Compose behaviour).
3. Run grouped properties with `coroutineScope { launch { w.animateTo() }; launch { h.animateTo() } }` and
   cancel the parent `Job` when a new transition arrives (`MutatorMutex` or a stored `Job`).
4. Content cross-fades are not velocity-carrying — if T2 is interrupted by T3, reverse `AnimatedContent`
   target; it picks up from current alpha.
5. Gesture → animation hand-off: pass the `VelocityTracker` velocity as `initialVelocity`.
6. Never `snapTo` mid-flight except reduced motion or > 20 % progress jumps.
7. Queue alerts: if a new activity's alert arrives during bloom, retarget content, don't restart geometry.

## 5. Reduced motion

- Read `Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)` and
  `TRANSITION_ANIMATION_SCALE`; observe via `ContentObserver` on `Settings.Global.getUriFor(...)`.
  `ValueAnimator.areAnimatorsEnabled()` (API 26+) is the cheap check.
- Scale == 0 → every spec becomes `snap()`; replace morphs with a 150 ms cross-fade only (HIG-M: make motion
  optional, use alternatives like haptics). Keep haptics.
- 0 < scale < 1 → stiffness × (1/scale²) to keep perceived duration proportional (Derived: duration ∝ 1/√k).
  Compose's own `MotionDurationScale` already scales `tween` durations; springs are not time-based, so do it
  manually (Estimate — verify on device with the developer option).
- Also disable motion when `PowerManager.isPowerSaveMode` (Estimate) or screen not interactive
  (AOD analogue of Apple's reduced-luminance rule).

## 6. Recommended spring table

| Transition | Apple-style (duration, bounce) | Compose `dampingRatio` | `stiffness` |
|---|---|---|---|
| T1 appear (geometry) | 0.50, 0.15 | 0.85 | 157.9 |
| T1/T5 content in | 0.30, 0 | 1.0 | 438.6 |
| T2/T10 compact→expanded | 0.45, 0.20 | 0.80 | 195.0 |
| T3 expanded→compact | 0.40, 0.10 | 0.90 | 246.7 |
| T4 width change | 0.40, 0.15 | 0.85 | 246.7 |
| content out (all) | 0.20, 0 | 1.0 | 987.0 |
| T6 split — island / detached | 0.50, 0.20 / 0.50, 0.25 | 0.80 / 0.75 | 157.9 |
| T7 merge | 0.45, 0.15 | 0.85 | 195.0 |
| T8 dismiss to sensor | 0.35, 0 | 1.0 | 322.3 |
| T9 press / release | Shared restrained spring; 1.015× / 1.02× | From `AppMotion.pressSpring()` | Shared |
| T11 vertical swipe | Gesture tracking only; no visual drag transform | Normal island morph on state change | Existing morph |
| T12 digit roll | 0.35, 0 | 1.0 | 322.3 |
| T13 progress | 0.60, 0 | 1.0 | 109.7 |
| T14 waveform bar | 0.20, 0 | 1.0 | 987.0 |

All (duration, bounce) pairs are **Estimates**; the conversions are **Derived**; the bounce bands and 2 s
cap are **Apple-stated**.


> 2026-11-18: code tokens now follow this table — `IslandMorphSpec` (T2 grow, T3 shrink), `AppMotion` (T2 island/corner, T6 split, T7 merge, T1/T5 content). Device pending.
> 2026-11-18 follow-up: T5 blur crossfade, T11 originally tracked the finger at ×0.6 (superseded by D-58), T12 `IslandRollingText`, T13 `rememberIslandProgress`, T1/T8 alpha 550/50 ms in code.

## Reference video measurements (D-34, 2026-11-18)

| Phase | Reference (appleexample, M_387840) | Implementation |
|---|---|---|
| Anticipation waist before grow | width 168 -> 132pt (0.78x) in ~170 ms, height unchanged | `WAIST_RATIO` 0.78, `WAIST_MS` 180, FastOutSlowIn |
| Grow | height reaches target first; width ~critically damped, <=1% overshoot | height k400 ζ0.8; width k180 ζ0.95 |
| Collapse to idle | width 223 -> 137pt in ~200 ms, then reflates to 168 in ~270 ms | dive 280 ms to the waist, reflate k200 ζ0.8 |
| Large ringer | ζ≈0.56 k≈300 | unchanged |

### Content choreography (reference 387840 every-frame sheets, 30 fps)

| Moment | Reference | Implementation |
|---|---|---|
| Outgoing content | Leading rec dot gone in the first waist frame (2290 ms, <=35 ms) | content + under layer fade out in 40 ms at waist start |
| During the waist | Shell is empty black, no content | renderState swaps after the waist |
| Incoming content | Blurred at 2627 ms (~65 % of the width grow), sharp by 2728 ms (~85 %); leading and trailing appear together, no stagger | content alpha 0->1 over the 65-85 % window, blur radius (1-alpha) x 10 dp (T5), scale 0.95->1 |
| Press bulge | Earlier measured swell superseded by D-58 stable subtle response | Shared pressSwell scaleX 1.015, scaleY 1.02 |
| Collapse | Outgoing content blurs out while the shell dives | existing T5 blur on the under layer (132 ms) |

Device check (Pixel_10_Pro_Fold, `docs/02-design-reference/evidence/parity-2026-11-18/motion/choreo_strip.png` (strip of the recording)): waist 125 -> 98 pt in ~200 ms, height leads (146 x 64 at 3089 ms), card content appears after the shell is mostly grown.
Not measured yet: companion split/merge timing, Face ID ring -> check, digit roll.

### Face ID and companion merge (459052, 439310)

| Moment | Reference | Implementation |
|---|---|---|
| Face ID waist | 172 -> 134 pt in ~140 ms | shared waist (0.78x, 180 ms) |
| Face ID grow | height leads: 38 -> 149 pt in ~310 ms while width 134 -> 145 | height k400 ζ0.8 leads width k180 ζ0.95; card 145 x 148 R39 |
| Face ID content | ring sweeps ~350 ms, check draws ~170 ms starting ~170 ms later, hold ~280 ms | 700 ms timeline: ring 0-50 %, check 74-98 % |
| Face ID collapse | height 148 -> 40 in ~310 ms first, then width reflates 127 -> 172 | shared collapse (height spring + width dive/reflate) |
| Companion merge | bubble absorbed into the pill in ~145 ms (157 -> 209 pt), then the waist (142 pt), then the grow | bubbleMergeSpring k550 ζ0.85; gap 9 pt, bubble = pill height |
| Digit change | tabular digits roll vertically | IslandRollingText (k322.3 ζ1) on timer compact/expanded, download %, recording time |
