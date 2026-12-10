---
title: Island reference layout specs (measured)
summary: Pixel-measured element sizes from appleexample/ vs ours, and the parity Results table (PASS/FAIL per state, folded/unfolded).
tags: [design, layout, measurements, parity, geometry]
---
# Island reference layout specs

> D-53 uses the 411 dp Pixel 9 design calibration as a ceiling. Smaller displays use a reduced shell and content scale. Available width still bounds the final shell. Historical reference measurements retain their original units and capture conditions.


**TL;DR:** Authoritative measurements. The Results-after-the-parity-pass table is current; the first two tables show the pre-fix Ours column (e.g. timer height 100, since fixed to 86). Voice memo compact now uses its own 220.5 token (re-measure pending).

Measured from the reference videos/photos in `appleexample/` by direct pixel bounding boxes (384 px = 393 pt for the videos). Size logs (`M_*.txt`) read heights ~10 % high and are not used here.
Ours: emulator-5556 (Pixel 10 Pro Fold) folded, 2.4375 px/dp x 1.094 scale. Colour boxes read 1-2 pt small on both sides (anti-aliasing): compare columns.

## Timer expanded (ref = running stopwatch 00:11.37 at 12.62 s; ours = Clock timer 14:xx)

| Element | Ref | Ours | Our source |
|---|---|---|---|
| Island W×H | 373.6 × **86.0** | 376.8 × **100.1** | `IslandFamilyGeometry.kt:46` timerExpandedHeight 100 (I changed it from 87; the 100 came from the M_*.txt size log, which reads heights high: idle pill shows 41.3 there vs 37 real), `:45` width 377 |
| Island top | 10.2 | 9.7 | shared top offset |
| Pause button (filled) Ø, x, y | 49–50, x 17.4, y 18.4 (vertically centred) | 40, x 16.9, y 30.0 | `IslandLayout.kt:23` roundControl 44 dp, `AppleTimerExpanded.kt:48` start pad = controlInset 16 |
| Second button Ø, x | 50, x 77.8 (gap 11.3) | 40, x 67.9 (gap ~11) | same; gap = `IslandLayout.kt:18` rowGap 8 + glyph inset |
| Pause glyph (orange) | 14.3 × 19.4 at x 34.8 | 13.5 × 18.0 at x 29.6 | IslandRoundControl glyph size |
| Time digits box | h 22.5 (cap), right pad 29.7, w 129 for "00:11.37" | h 23.2, right pad 24.0, w 62.6 for "14:5x" | `IslandLayout.kt:51` hero 34 sp SemiBold; `AppleTimerExpanded.kt:48` end pad = textInset 24 |
| Digit weight/colour | regular/medium, orange #FF9F0A-ish, tabular | SemiBold, IslandAccent.orange, tabular | `IslandLayout.kt:51` |

## Timer compact / split (ref frames at 9.0 s and 11.0 s)

| Element | Ref | Ours | Our source |
|---|---|---|---|
| Split main pill W×H | 156.6 × 37.9 (log); pixel 203.7 × 38.9 incl. bubble | 156 × 37 (+ bubble 36, gap 9–10) | `IslandFamilyGeometry.kt` splitMainWidth 156, splitGap 9 |
| Single compact W×H | 218 (log) | 217.5 × 36.7 | `IslandFamilyGeometry.kt:21` liveCompactWidth 218 |
| Leading glyph size, x | 20.5–22.5, x 8.2–10.2 | ~15, x ~24 (from frame, approximate) | `IslandLayout.kt:32` compactGlyph 22 dp, `IslandReferenceTokens.kt:97` CompactHorizontalPadding 12 |
| Trailing digits | not isolated in ref frame (split shows glyph only) | ~38 w, right pad ~22 | `IslandLayout.kt:49` compactValue 15 sp SemiBold |


## Results after the parity pass (2026-11-18, pt, ±1.5 accepted on soft edges)

| State | Element | Ref (pixels) | Ours folded | Ours unfolded | Result |
|---|---|---|---|---|---|
| Timer split | main / gap / bubble | 160.7 / 7.2 / 35.8 | 160.1 / 7.1 / 36.7 | — | PASS |
| Timer split | glyph size / x | ~21 / 9.2 | 21 / 9.0 | — | PASS |
| Timer compact | width / glyph x | 215.8-218 / 7-10 | 217.8 / ~9 | not measured | PASS (folded) |
| Timer expanded | W x H | 373.6 x 86.0 | 373.8 x 85.9 | not measured | PASS (folded) |
| Timer expanded | buttons diameter / x / gap | 50 / 17.4 / 11.3 | 49.7 / 18.4 / 10.6 | — | PASS |
| Timer expanded | digits cap / right pad | 23.5 / 29.7 | 23.2 / 30.7 | — | PASS |
| Charging | W x H | 313.2 x 37.9 | 313 (after 313 token) | 313.1 x 36.7 | PASS |
| Charging | text / battery inset | 13.3 / 11.7 | 13.3 / 10 | — | PASS |
| Ring | W x H | 210.8 x 37.9 | 211.1 x 36.7 | 211.1 x 36.7 | PASS |
| Face ID | W x H | 145 x 148 | 145.2 x 148.2 (gallery) | — | PASS |
| Flashlight | W x H / corner | 241 x 348 / R73 | 240.6 x 347.6 / fit 0.26 pt | 241 x 348 | PASS |
| Recording dot | width | 171.2-171.9 | 172.1 | — | PASS |
| Voice memo compact | width | 220.5 | 217.9 | — | FAIL (2.6; shares live-compact 218 with timer) |
| Expanded banners (voice memo, recording, saved) | W x H | 369 x 83.3-83.9 | 369 (token) x 84.4 | — | PASS |
| Alarm expanded | W x H | 373.6 x 86 | 374 x 86 (timer geometry) | — | PASS |
| Silent alert, large ringer, notification banner | — | no clean reference frame | — | — | not compared |
| Alarm / firing timer card | W x H / glyph / buttons | 373.6 x 86 / 32 pt clock at x 22 / Zzz + x 44 pt, 18 pt from right, #EE8133 | 373.8 x 85.9 / 32 pt drawn clock / 44 pt, #EE8133 | — | PASS (ref 465525 f0340) |
| Alarm compact | glyph / time | orange glyph leading, orange time trailing | 20 pt glyph at 8, 15 pt time 10 from right | — | visual match |

Compact inset rule (2026-11-18): a pill whose composable owns its padding is either in the zero-shell-inset list (timer, ringer, recording, flashlight, Face ID) or uses `Wings(inset = 2.dp)` on top of the ~11 pt shell inset (charging, call, AirPods), so content sits ~13 pt from the edge. Silent / large ringer were already zero-inset; no clean reference frame to tune further.

### Compact download and notification (D-44)

The owner crops show capsule widths of 122 px (download) and 201 px (notification). The shared layout uses a 189 dp base width with 7 dp leading and 9 dp trailing insets. The debug capture had 145 posted and 43 removed records, including 142 posted records with a positive progress maximum. All 142 records matched the mapper’s ongoing-progress and download-context checks in a static payload comparison. They belonged to a single notification key with repeated updates and no matching removal in the capture. End-to-end routing and removal still require a device run. Device parity is pending on emulator-5556.

Chrome follow-up (D-45). The device capture contained 205 active posts with progressMax 100 and Pause/Cancel, one active post with progressMax 0 and Pause/Cancel, three non-ongoing posts with progressMax 0 and Resume/Cancel, and two non-ongoing posts with no actions. The card uses the current notification actions and keeps the last known fraction when paused. Verify on-device that pausing, resuming, canceling, and completing change the same activity without reopening it as a generic progress card.

### Outgoing call spacing (D-46)

The outgoing call used both the 12 dp shell inset and 12 dp renderer inset. Call content now owns its insets. Dialing uses the notification family’s 7 dp visual leading inset, 9 dp trailing inset, and 22 dp circular visual. The connected call retains its previous 14 dp total inset in the renderer. The red dialing control is centered inside its leading touch slot and dispatches End Call.

The spacing code review traced dedicated and source-backed compact renderers, split layouts, and expanded shell padding. Album art and waveform, Voice Memos, Quick Controls, and generic compact content now share slot placement while retaining their existing insets. The generic row gives the trailing content the space left by the leading slot, avoiding overlap. Expanded cards take their insets from their content layout. Measured and specialized surfaces keep their documented profiles. This source review does not establish frame parity. Capture the outgoing call before and after connection, then sample each compact and expanded family on emulator-5556.

### Runtime and preview routing (D-47)

The ColorOS stopwatch capture used stopwatch_notification_channel with no ongoing flag, custom view, or chronometer extras. Elapsed time appeared in text such as 00:25 Paused. Running and paused notifications carried Lap/Pause and Reset/Resume respectively. The overlay and preview now select the same compact or expanded stopwatch renderer. The overlay renders the elapsed value from Clock and dispatches only the available source actions.

For renderer routing, compare the live-activity mapper with the exhaustive state renderer. The former notification-backed override is removed. Clock timer, stopwatch, and alarm content use one entry point, with alarm and firing-timer controls preserved. Download, Voice Memo, and Screen Recording previews now point at the same compact states as their runtime activities. Device checks are pending for ColorOS stopwatch running, lap, pause, resume, reset, and removal, plus timer/stopwatch transitions and the corrected previews.
