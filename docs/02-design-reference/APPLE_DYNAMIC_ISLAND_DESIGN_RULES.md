---
title: Apple Dynamic Island design rules (HIG)
summary: Apple HIG / WWDC rules translated to Compose: presentations and sizes, concentric corners, margins, typography, colour, multiple activities, lifetime, do-nots, gaps.
tags: [design, apple, hig, rules]
---
# Apple Dynamic Island — Design Rules (Compose translation)

> D-53 uses the 411 dp Pixel 9 design calibration as a ceiling. Smaller displays use a reduced shell and content scale. Available width still bounds the final shell. Historical reference measurements retain their original units and capture conditions.


**TL;DR:** Apple-stated background. HIG sizes (compact 230, expanded 371) differ from what we measured on the device (218, 369) - measured values win (docs/FACTS.md).

Target: `com.blur.notch.notificationbar` (minSdk 24, targetSdk 36). Fetched 2026-11-16.

Labels: **Apple-stated** = published by Apple (quoted/cited). **Derived** = computed from Apple values.
**Estimate** = our judgement / observation; not published by Apple.

## Sources

| Key | URL |
|---|---|
| HIG-LA | https://developer.apple.com/design/human-interface-guidelines/live-activities (rev. 2025-12-16) |
| HIG-M | https://developer.apple.com/design/human-interface-guidelines/motion |
| AK-DISPLAY | https://developer.apple.com/documentation/activitykit/displaying-live-data-with-live-activities |
| AK-VIEWS | https://developer.apple.com/documentation/activitykit/creating-custom-views-for-live-activities |
| WK-ANIM | https://developer.apple.com/documentation/widgetkit/animating-data-updates-in-widgets-and-live-activities |
| WWDC23-10194 | https://developer.apple.com/videos/play/wwdc2023/10194/ (Design dynamic Live Activities) |
| WWDC26-223 | https://developer.apple.com/videos/play/wwdc2026/223/ (Live Activities essentials — **exists**; iOS 27 landscape island) |

---

## 1. Presentations

| Presentation | When (Apple-stated) | Size (pt, Apple-stated, HIG-LA Specifications) |
|---|---|---|
| Compact (leading + trailing) | Exactly one active Live Activity | leading/trailing each **52.33×36.67** (393×852 screen) / **62.33×36.67** (430×932) |
| Minimal | 2+ activities; one attached, one detached | **36.67–45 × 36.67** (width is a range) |
| Expanded | Touch-and-hold, or an alerting update | **371×84–160** (393 pt screens) / **408×84–160** (430 pt screens) |
| Lock Screen | Banner at bottom of Lock Screen | same as expanded: 371/408 × 84–160 |
| Island width, compact/minimal | — | **230** pt (6.1" Pro/base) / **250** pt (Max/Plus/Air) |
| Corner radius | — | **44 pt**, "rounded corner shape matches the TrueDepth camera" (HIG-LA) |

- Compact: "two separate elements: one on the leading side ... and one on the trailing side" (HIG-LA).
- Expanded triggers: "touch and hold a Live Activity in compact or minimal presentation" (HIG-LA); also
  "appears briefly for Live Activity updates" (AK-DISPLAY).
- Height cap: "The system may truncate a Live Activity if its height exceeds 160 points." (AK-DISPLAY)
- Asset cap: minimal image "shouldn't exceed 45x36.67 points" (AK-DISPLAY).
- Expanded regions (AK-DISPLAY): `center` = below the camera; `leading`/`trailing` = beside the camera and
  wrap below; `bottom` = below all. Center width is solved first; leading/trailing get equal width by
  default; `priority` gives one region full width; `belowIfTooWide` drops leading under the camera.
- iOS 27 (WWDC26-223): compact/minimal also shown in **landscape**, where compact "don't have room to grow
  in width" → `isDynamicIslandLimitedInWidth`; show an alternate narrow trailing view.

**Derived (Android scaling).** 1 pt ≈ 1 dp is the working assumption (Estimate — iOS pt and Android dp are
both ~160 dpi logical units). Scale by `screenWidthDp / 393` to reproduce the iPhone proportion:
- Pill height 36.67 → `36.67dp × s`; island width 230 → `230dp × s` (≈ 58.5 % of screen width; Derived).
- Expanded width 371/393 = **94.4 %** of screen width → side inset (393−371)/2 = **11 pt** each side (Derived).
- Sensor gap: island width − 2 × compact element = 230 − 2×52.33 = **125.3 pt** reserved for the camera
  region on 393 pt devices; 250 − 2×62.33 = **125.3 pt** on 430 pt devices (Derived — the camera window is
  the same width on both; only the wings grow).

> **Compose translation:** `object IslandSpec { val pillH = 36.67.dp; val compactW = 230.dp; val wing = 52.33.dp;
> val sensorW = 125.33.dp; val expandedMinH = 84.dp; val expandedMaxH = 160.dp; val outerRadius = 44.dp }`, all
> multiplied by `LocalConfiguration.current.screenWidthDp / 393f`. Measure the real cutout with
> `WindowInsetsCompat.getDisplayCutout()?.boundingRects` (API 28+; `DisplayCutout.getCutoutPath()` API 31+)
> and center the pill on the cutout rect, not on the screen. Below API 28 / no cutout: center on screen,
> top = status-bar inset centre.

## 2. Shape — concentric corners

- Apple-stated: "Use consistent margins and concentric placement." Inner rounded shape radius =
  outer radius − margin, via `ContainerRelativeShape` (HIG-LA "Creating Live Activity layouts").
- Apple-stated (WWDC23-10194): concentric = "rounded shapes nest inside of each other with even margins".
- Optical trick (Apple-stated): blur the element and check its blurred mass is concentric with the border.
- Don't let content "poke into the corners"; push it inward or round its container (WWDC23-10194).
- Separate content blocks with an inset container or a thick line, never drawn to the island edge (HIG-LA).

**Collapsed pill:** height 36.67 with radius 44 → radius clamps to height/2 = **18.33** — it is a full
stadium (Derived). **Expanded:** radius stays **44** while height grows 84→160 (Derived from "corner radius
of 44 points"). So the corner radius animates 18.33 → 44 during bloom; never animate it past `height/2`.

> **Compose translation:**
> ```kotlin
> val outer = min(44.dp * s, height / 2)
> fun inner(margin: Dp) = (outer - margin).coerceAtLeast(0.dp)
> Modifier.clip(RoundedCornerShape(outer))            // island
> Modifier.padding(m).clip(RoundedCornerShape(inner(m))) // album art, buttons, progress track
> ```
> Use `RoundedCornerShape` (circular corners). Apple's hardware cutout is a continuous (squircle) curve;
> for closer match use an `AbsoluteSmoothCornerShape`-style custom `Shape` with ~60 % smoothing (Estimate).

## 3. Margins and fit

| Rule | Value | Label |
|---|---|---|
| Lock Screen standard margin | **14 pt** — "standard layout margin for Live Activities on the Lock Screen is 14 points" (HIG-LA) | Apple-stated |
| Lock Screen rows in a list share 14-pt margins (WWDC23-10194) | 14 pt | Apple-stated |
| Custom content margin example | 8 pt trailing, via `contentMargins(_:_:for:)` (AK-VIEWS) | Apple-stated (example) |
| Island inner margin (expanded) | **14 dp** default, 8 dp min for graphics/buttons | Estimate (borrowed from Lock Screen rule) |
| Compact: content snug to camera | **0** padding toward sensor — "don't add padding between content and the TrueDepth camera" (HIG-LA) | Apple-stated |
| Compact outer padding (leading edge of wing) | ≈ (36.67 − 24)/2 ≈ **6.3 dp** for a 24 dp glyph → concentric | Derived |

- Compact: "Keep content as narrow as possible"; leading and trailing "similarly sized views"; shorten units
  or reduce precision to stay balanced (HIG-LA).
- Expanded: "Wrap content tightly around the TrueDepth camera" (HIG-LA); avoid a "forehead" above content
  that calls attention to the sensor (WWDC23-10194).
- Expanded height: pick a size and "avoid a height right on the edge between" tall and pill-sized (WWDC23).
- Grow height only when there is more information; shrink when there is less (HIG-LA).

> **Compose translation:** compact = `Row { Box(Modifier.width(wingW)) { leading, Alignment.CenterEnd };
> Spacer(Modifier.width(sensorW)); Box(Modifier.width(wingW)) { trailing, Alignment.CenterStart } }` — leading
> aligned **toward** the sensor (`CenterEnd`), trailing toward it (`CenterStart`). Expanded = custom `Layout`
> with 4 slots (`leading`, `trailing`, `center`, `bottom`) replicating Apple's region rules: measure center
> with `maxWidth = W − 2·minSide`, give leading/trailing `(W − centerW)/2`, place leading/trailing at the
> sensor's Y band and wrap below, `bottom` full-width under the tallest. Height = content, clamped 84..160.

## 4. Sensor / cutout relationship

- Island is "a blend of hardware and software"; content must keep the sensor visually disappearing
  (WWDC23-10194).
- The island is always black so the camera hole is invisible (HIG-LA: "black opaque background").
- In landscape (iOS 27) width can't grow → provide a narrow variant (WWDC26-223).
- Apps "shouldn't draw UI that points to the island or interacts with it" (WWDC23-10194).

> **Compose translation:** background `Color.Black` (#000000, alpha 1), never a gradient or blur on the pill
> body itself. Sensor exclusion zone = cutout bounding rect inflated by 4 dp (Estimate); `Layout` must never
> place content inside it in compact or expanded top row. On devices whose cutout is a corner or teardrop,
> fall back to centring and draw a fake 125 dp gap (Estimate).

## 5. Typography

- "Use large, heavier-weight text — a medium weight or higher." (HIG-LA)
- WWDC23-10194: "large, heavier weight, easy-to-read text"; "extra rounded, thicker shapes".
- Timers/scores: numeric content transition (`numericText(countsDown:)`) (WK-ANIM) → digits must be
  fixed-width so the pill does not jitter (Derived).

| Role | Size | Weight | Label |
|---|---|---|---|
| Compact value (timer, score, ETA) | 15–17 sp | SemiBold (600) | Estimate (SF Pro Text 15 semibold is the observed iOS compact style) |
| Expanded title | 15–17 sp | SemiBold | Estimate |
| Expanded secondary | 13 sp | Medium (500) | Estimate — never below Medium (Apple-stated floor) |
| Big expanded number | 28–34 sp | SemiBold/Bold | Estimate |

> **Compose translation:** `TextStyle(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum",
> platformStyle = PlatformTextStyle(includeFontPadding = false), lineHeightStyle =
> LineHeightStyle(Alignment.Center, Trim.Both))`. `"tnum"` = tabular (monospaced) digits; do not use a
> monospace font family. `maxLines = 1`, `overflow = TextOverflow.Clip` in compact (no ellipsis eating width;
> shorten the value instead). Apply `fontScale` cap of 1.3× in compact (Estimate) — the pill has fixed height.

## 6. Colour and keyline

- Island background: black, not customisable for compact/minimal/expanded (HIG-LA).
- Use **bold** brand colour for text/objects to convey identity (HIG-LA).
- Keyline: in dark backgrounds "a key line appears around the Dynamic Island"; tint it to match content via
  `keylineTint(_:)` (HIG-LA, AK-VIEWS). It is "subtle" (AK-VIEWS).
- Lock Screen presentation may have custom background; check contrast in Always-On/reduced luminance.

> **Compose translation:** `Modifier.border(width = 1.dp, color = keyline.copy(alpha = 0.35f), shape)` drawn
> **only when the content behind the pill is dark** (sample wallpaper/app luminance, or `isSystemInDarkTheme()`
> as proxy). Width 1 dp / alpha 0.25–0.4 = Estimate. Keyline colour = the activity's accent (e.g. music
> artwork dominant colour via `androidx.palette`). Text default `Color.White`; accents use the brand colour.

## 7. Multiple activities

- 1 activity → compact. 2+ → **minimal** for two of them: one **attached** (inside the island, leading),
  one **detached** (separate circle/oval to the trailing side) (HIG-LA, AK-DISPLAY).
- Detached is "circular or oval" depending on content size (HIG-LA) → width 36.67–45.
- Which one: "the system chooses"; the app can only rank its own via `relevanceScore` (AK-DISPLAY).
  Apple doesn't publish the cross-app ordering (gap).
- Same app, several sessions → tick (rotate) through them in one activity instead of multiple (WWDC23,
  HIG-LA "single Live Activity that ... rotates through events").
- Tap minimal → open app; touch-and-hold → expanded (HIG-LA).

> **Compose translation (Estimate policy):** `priority = relevance (desc) → isAlerting → mostRecentUpdate`.
> Top = attached; 2nd = detached; others hidden (count badge optional, not Apple). Attached minimal sits on
> the **leading** side of the sensor inside the island; the detached circle sits trailing, separated by a
> gap of **6 dp** (Estimate, from observed iPhone frames). Render both from one `Canvas` path with a
> metaball bridge during split/merge (see animation spec).

## 8. Lifetime and update rules (affect UI state)

- Live Activity active ≤ **8 h**, then removed from island; Lock Screen ≤ 4 h more, max **12 h** (AK-DISPLAY).
- Ended activity: removed from island **immediately** (HIG-LA).
- Payload ≤ **4 KB** (AK-DISPLAY) — irrelevant on Android but keep model small.
- Update only when content changes; alert only for essential updates (HIG-LA).
- `staleDate` → show "outdated" state (AK-DISPLAY).
- Animations ≤ **2 s** (HIG-LA, WK-ANIM); none on Always-On reduced luminance.

> **Compose translation:** `data class IslandActivity(val id, val relevance: Float, val stale: Boolean,
> val startedAt: Long)`; drop to hidden on end with the collapse animation; auto-end after 8 h; cap every
> animation's duration at 2000 ms; skip animations when `PowerManager.isInteractive == false` or AOD.

## 9. Do NOT

| Don't | Source |
|---|---|
| Show ads/promotions | HIG-LA |
| Show sensitive info unredacted (it is visible to onlookers) | HIG-LA |
| Draw UI in your app that points at / reacts to the island | HIG-LA, WWDC23 |
| Pad content away from the camera in compact | HIG-LA |
| Leave a "forehead" above expanded content | WWDC23 |
| Use the full app icon / logo in a container | HIG-LA ("display it without a container") |
| Show only a logo in minimal — show live data (Timer shows remaining time) | HIG-LA |
| Replicate notification layouts on Lock Screen | HIG-LA |
| Overlap animating elements; remove-and-re-add instead of moving | HIG-LA |
| More than one interactive control (prefer a single element) | HIG-LA |
| Push notification + Live Activity for the same update | HIG-LA |
| Animate longer than 2 s | HIG-LA |
| Bounce > ~0.4 for UI | WWDC23-10158 |

## 10. Gaps (not published by Apple)

Exact spring constants of system island morphs; cross-app minimal ordering; detached gap size; keyline width
and alpha; compact font size. Everything for these above is labelled Estimate — tune against
`docs/02-design-reference/evidence/youtube-video/` reference frames.
