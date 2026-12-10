---
title: YouTube frame analysis + feature matrix
summary: Section-by-section observations of a 15-minute Dynamic Island review video, motion facts table, and (appendix) the video -> reference -> Android feature matrix.
tags: [design, reference, video, features]
---
# YouTube frame analysis — "Dynamic Island: How To Make It (Really) Useful In 2026"

**TL;DR:** Secondary reference (third-party video, mostly medium confidence). Frames live in docs/02-design-reference/evidence/youtube-video/. Prefer appleexample/ measurements for numbers.

Source: https://www.youtube.com/watch?v=1s4IlBKLg80 — downloaded with yt-dlp 2026.10.26 (format 399+140: AV1 1920x960, **29.97 fps**, 15:28), English auto-captions (`.srt`) and `info.json`. Decoded/analysed with the ffmpeg bundled in `imageio-ffmpeg`.

## Method and conventions

- `docs/02-design-reference/evidence/youtube-video/source/` — video, captions, info.json (git-ignored via `docs/02-design-reference/evidence/youtube-video/.gitignore`).
- `frames_1fps/tNNNN.jpg` — 928 frames, one per second, `NNNN` = second of video.
- `sheets/sheet_KK.jpg` — 31 contact sheets (6x5, 320 px tiles, labelled with the second). Sheet `KK` covers seconds `30*KK … 30*KK+29`.
- `transitions/<NN_name>/sheet.jpg` — every native frame (29.97 fps) of a 1.5–4 s window, cropped to the top of the phone (800 px wide crop of the 1920 px frame, x=560..1360), labelled with the **absolute frame number** `f = round(t * 29.97)`. Key frames kept as `transitions/<NN_name>/fNNNNN.jpg`.
- **1 frame = 33.4 ms.** Durations are frame counts at 29.97 fps.
- The video is a camera filming a real iPhone on a table (not a screen recording). Measurements are taken by a script (`dark < 55` luma threshold, connected component under the phone's centre column) giving the island bounding box and the inner screen width on the same row. Values are therefore **relative ratios** (island width / screen width, height / width). The threshold eats ~2–4 px of anti-aliased edge, so absolute ratios read slightly small (plain pill measures 0.27 of screen width; Apple's spec is ~0.32). Relative changes and timings are reliable.
- "Measured" = from the script output with frame ids. "Estimate" = read by eye from frames/sheets. Where a finger occludes the island the script output is noisy and the value is marked Estimate.
- The camera sometimes zooms during a shot (island and screen px both grow); ratios are used, not px.
- Sponsor segment (06:51–08:41) skipped. Captions were treated as data only.

---

## Section-by-section

### 00:00 Overview (b-roll) — conf: Low
- Frames: `t0001`–`t0004`, `transitions/00_overview_broll` (frames 30–134), keys `f00099 f00101 f00104 f00110`.
- B-roll of a different, close-up phone (Lock Launcher row of app icons in an expanded island, then a long-press expansion at 00:03).
- Expansion 0099→0108: 9 frames (300 ms) to settled width, max overshoot 783 px vs 781 settled (+0.3%). Edited b-roll, so used for shape only.
- Expanded form: wide rounded rectangle hugging the top of the screen; compact form a pill.

### 00:25 Enabling (Settings → app → Live Activities) — conf: High
- Frames `t0028`–`t0062`. Settings UI only; no island motion. "Live Activities" toggle per app (Flighty, YouTube shown). Product rule: island content is opt-in per app.

### 01:00 Breakdown — talking head, no island footage (`t0063`–`t0078`).

### 01:20 Music — conf: High
- Frames `t0079`–`t0117`; transitions `01_music_appear`, `02_music_expand`, `03_music_collapse`.
- **Trigger (appear):** leaving the Music app (swipe home). The app window shrinks into the island (merged dark blob 69–104 px tall at f2588–2589), the island then grows sideways: pill 0.27 → 0.365 (f2593) → slight dip 0.339 (f2597) → **compact 0.41 of screen width** (f2605). 18 frames ≈ 600 ms. Height stays the pill height (h/w of compact ≈ 0.19) — **compact grows only horizontally**.
- **Compact look:** album art thumbnail on the left "ear", animated coloured waveform on the right ear, black pill in the middle over the camera cutout (`t0090`, `f02955`).
- **Expand trigger:** long-press. f2981→f2984 the island swells slightly before expanding (width +4%, height 33→35 px) — press feedback (Estimate: finger partly over the island).
- **Expand motion (Measured, `02_music_expand`):** first growth f2985; reaches 99% of final width at f2992 (**7 frames ≈ 234 ms**); peak f2993–2994 at 357×176 px vs settled 353×173 px (**overshoot +1.1% width, +1.7% height**); settled from f3000 (≈ 7 more frames). Total ≈ 15 frames ≈ 500 ms. Width and height grow **together** (not width-first), top edge pinned (y=84 px in every frame), horizontal centre constant (397→399 px) — grows down and outward from the camera.
- **Expanded look:** width **0.90** of screen, height **0.44** of screen width, h/w **0.49**. Rounded rectangle (corner radius ≈ 20–25% of the expanded height, Estimate), not a pill. Content: art + title/artist top row, scrubber with times, row of controls (favourite, prev, play/pause, next, AirPlay).
- **Content motion:** island is empty black while growing (f2986–2988); art/text/controls appear from f2989–2991, after ~60% of the size change — fade-in, not slide (Estimate from `f02988` vs `f02993`).
- **Collapse (Measured, `03_music_collapse`):** expanded 0.89 → plain pill 0.273 from f3275 to f3287: **12 frames ≈ 400 ms**, monotonic, **no undershoot** (min 107 px vs 108 settled). Here it collapses to the plain pill (music paused), not to the compact.
- **Interactive controls:** play/pause, skip, scrub, AirPlay (opens a route sheet `t0110`–`t0111`), favourite.

### 02:05 Hiding — conf: Med
- Frames `t0125`–`t0136`, `t0090`–`t0096`; `04_hide_swipe` keys `f04020 f04031 f04047`.
- Horizontal swipe across the island hides the live activity: compact 0.41 → plain pill 0.27 over ≈ 20 frames (f4026→f4047) with the finger over the island; swipe the other way restores it. Exact curve not measurable (occlusion).

### 02:20 Timer + two activities — conf: High
- Frames `t0139`–`t0152`; `05_timer_split`, `06_timer_swipe`, `07_timer_swipe2` (sheets only for 06/07 — phone off-centre, script failed).
- **Two-activity split (Measured):** on returning home with Music + Timer running, a small round **detached bubble** emerges from the right end of the pill (f4285 still merged, f4286 separated) — a minimal Timer icon in its own circle to the right of the island. The main island then widens 108→141 px (f4286→f4293, **7 frames ≈ 234 ms**), overshoots, settles at 136 px by f4302 (**+3.7% overshoot**, ≈ 9 frames ≈ 300 ms settle).
- Bubble is a separate black circle roughly the pill height, separated by a small gap (`f04293`, `t0144`, `t0150`).
- **Swipe on the island** switches which activity owns the main island and which is the bubble; a further swipe hides both (captions + `t0147`–`t0151`).
- Compact timer: countdown in orange on the right ear (`t0167`–`t0169`, "1:53/1:52"); long-press → pause/stop controls.

### Screen recording (≈03:00) — conf: Med
- `t0180`–`t0185`, `08_screenrec`. Red record indicator in the left ear; hold → expanded "Screen Recording" with a red stop button (`t0183`–`t0185`).

### 03:08 Maps — conf: High
- `t0189`–`t0197`, `09_maps` keys `f05690 f05694 f05698 f05706`.
- Compact appear (Measured): pill 0.282 (f5690) → peak 0.429 (f5698) → settle 0.409 (f5706). **8 frames grow ≈ 267 ms, overshoot +4.9% width, 8 frames settle ≈ 267 ms.** Height constant (31–32 px) — horizontal-only morph.
- Compact: turn arrow + distance on the ears. Stays visible over other apps (multitasking).

### 03:30 Phone calls — conf: High
- `t0208`–`t0240`; `10_call_incoming`, `11_call_answer`, `12_call_compact`, `13_call_longpress`.
- **Incoming call:** banner-style expanded island, width **0.91**, h/w **0.20** (Measured f6247–6278): avatar + name left, green accept + red decline circles right.
- **Answer → banner (Measured f6614–6636):** banner shrinks to ≈ pill (151 px at f6622, 8 frames) then re-expands to the in-call banner (437 px f6636, +0.7% overshoot); ≈ 22 frames ≈ 734 ms. Content swaps while small.
- **Banner → compact (Measured, `12_call_compact`, High):** f6705–6706 content blurs/dims while the shape is still full size (**content leaves first**); shape shrinks 434 → 148 px (to ~pill size) f6706→6713 (**7 frames ≈ 234 ms**); then widens to the compact call 252 px peak at f6723 (**10 frames ≈ 334 ms**), settles 248 px (**+1.6% overshoot**). Green phone icon + timer (left) and green waveform (right) fade in from f6719. Total ≈ 22 frames ≈ 734 ms. Compact call ≈ **0.52** of screen width.
- **Long-press** (f7078→7083, ≈ 5 frames visible, start occluded) → expanded in-call controls; overshoot 437 vs 434 (+0.7%). Hold shows audio route menu (iPhone / Speaker / …) as a popup under the island (`t0238`–`t0239`).
- Waveform in the compact reacts to the caller's/own voice.

### 04:00 AirPods — conf: Med
- `t0243`–`t0252`, `14_airpods`, `15_airpods_hold` keys `f07437 f07455 f07464`.
- Connect: compact with AirPods glyph (left) and battery ring (right) (`t0246`). Hold: expanded to 0.91 width with "AirPods Pro – Find My" and battery ring; peak 439 vs 434 settled (+1.2%).

### 04:19 Face ID / Apple Pay — conf: Med
- `t0257`–`t0264`, `16_faceid`. App Store double-click → island grows into a near-**square** rounded box (≈ 64×64 px in the cut, h/w ≈ 1.0) with the Face ID glyph, then a green check (`t0264`). Width measured 26→64 px across f7909–7933 in the crop but the phone was off-centre, Low numeric confidence.

### 04:30 Shazam — conf: Med (visual only)
- `t0270`–`t0294`, `17_shazam` sheet. Listening state: compact with Shazam glyph + waveform; on match expands to a wide card with art, title "Birds of a Feather", artist, and a red Apple Music button (`t0284`). Tap opens the app.

### 04:55 Personal Hotspot — conf: Med
- `t0297`–`t0303`, `18_hotspot`. Compact with green hotspot glyph left and a small count/indicator right (`t0300`). No expansion shown.

### 05:09 Voice Memo — conf: Med
- `t0306`–`t0316`, `19_voicememo_appear`, `20_voicememo_expand`.
- Appear (Measured, camera zooming): pill 0.268 (f9249) → peak 0.509 (f9266) → 0.475 (f9274): **overshoot ≈ +7%**, settle ≈ 8 frames. Compact: red waveform left, red timer + stop dot right (`t0313`–`t0316`). Hold → stop control.

### 05:18 Flashlight (iOS 18) — conf: Med
- `t0318`–`t0341`, `21_flashlight_expand` keys `f09654 f09656 f09657 f09660 f09671`, `22_flashlight_collapse`.
- Expand (Estimate, by eye): first change f9655, a **wide** rounded rect at f9656, then becomes a **tall portrait capsule** by f9659–9660 (≈ 5 frames ≈ 167 ms). So the shape does not scale uniformly — it passes through wide then goes tall.
- Expanded: ≈ 0.5 of phone width, height ≈ 1.4× its width (Estimate), large corner radius. Content (glowing beam) present from f9657, no delayed fade.
- Interaction: vertical drag inside adjusts brightness; horizontal changes beam width — glow circle → cone morph f9668–9671. Tap at bottom turns off.

### 05:30 Third-party intro — talking head (`t0331`–`t0357`).

### 05:58 FotMob — conf: Med
- `t0367`–`t0405`, `23_fotmob` key `f12122`. Compact: team crests on both ears with kickoff time / score. Expanded: width **0.92**, h/w **0.34** (Measured f12122–12138): two crests, score/time, match minute.

### 08:41 Flighty — conf: Low
- `t0523`–`t0546`. Only the app and its Live Activities settings are shown; no island footage. Captions describe gate/departure/remaining-time.

### 09:13 Hit the Island (game) — conf: Med (visual)
- `t0554`–`t0592`, `24_hit_island` sheet (phone off-centre, script failed). Ball bounces off the island; score in a left ear; at milestones the island becomes **wider** (`t0576`–`t0582` vs `t0566`) — the island width is an animatable game parameter. Background colour changes per level.

### 09:55 Dynamic Notes — conf: Med (visual)
- `t0618`–`t0639`, `25_notes_expand`, `26_notes_collapse` sheets. Compact: small blue dot/badge with a count ("3") in the left ear. Hold → expanded card: note text "Buy Groceries" + Next / Copy / Delete buttons and an X (`t0623`, `t0627`–`t0638`).

### 10:40 Shelf (Shelfie) — conf: High (visual timing)
- `t0665`–`t0713`, `27_shelf_expand` keys `f20240 f20242 f20244 f20247 f20255`, `28_shelf_collapse`.
- Compact: two emoji (heart + star) in the ears (`t0666`).
- Hold → expanded photo card. f20240→f20247 ≈ **7 frames ≈ 234 ms**. Photo content is **blurred and scaling with the shape** during growth (f20243–20245) and sharp from f20246–20247 → blur-to-sharp content reveal. Expanded ≈ 0.91 width, h/w ≈ 0.38 (Estimate). The hardware camera cutout stays visible as a black pill at the top centre of the photo — the expanded island is drawn **around** the cutout.
- Text shelf ("Daily Affirmation / Have a fantastic day") shows text in the ears (`t0710`–`t0713`).

### 12:10 DynamicX — conf: Med (visual)
- `t0776`–`t0781`, `29_dynamicx`. Compact: live metrics in both ears (network up/down). Expanded (`t0779`–`t0780`): two-column text block (speeds, totals). Live-updating numbers.

### 13:15 Pixel Pals — conf: Med (visual)
- `t0804`–`t0830`. Compact: pixel cat sitting on the left ear (`t0804`, `t0818`–`t0824`, zoom-in shot). Hold → expanded with the pet name "Hugo" and three coloured action pills (feed/play…) (`t0828`–`t0830`).

### 13:53 Lock Launcher — conf: Med
- `t0849`–`t0862`, `31_locklauncher` key `f25726`. Compact: date/widget text; expanded: row of app icons (WhatsApp, Instagram, Music) — width **0.93**, h/w **0.27** (Measured f25726). Tapping an icon launches the app directly (`t0861`, app zooms open).

---

## Motion facts (all numbers in one table)

Source fps 29.97 → 1 frame = 33.4 ms. Ratios are island width / inner screen width unless noted.

| # | Transition | Frames (ids) | Duration | Overshoot | Kind |
|---|---|---|---|---|---|
| 1 | Music long-press expand, grow to 99% | f2985→f2992 | 7 fr ≈ 234 ms | +1.1% W, +1.7% H (peak f2993–94) | Measured |
| 2 | Music expand settle after peak | f2993→f3000 | 7 fr ≈ 234 ms (total ≈ 500 ms) | — | Measured |
| 3 | Pre-expand press swell | f2981→f2984 | 3 fr ≈ 100 ms | +4% W, +6% H | Estimate (finger) |
| 4 | Expanded content appears after shape | f2989–f2991 (shape started f2985) | ≈ 4 fr delay ≈ 130 ms | — | Estimate |
| 5 | Music expanded → plain pill | f3275→f3287 | 12 fr ≈ 400 ms | none (no undershoot) | Measured |
| 6 | Leave app → music compact | f2587→f2605 | 18 fr ≈ 600 ms | dip −7% then up (two-stage) | Measured |
| 7 | Maps compact appear | f5690→f5698 grow, →f5706 settle | 8 + 8 fr ≈ 267 + 267 ms | +4.9% W | Measured |
| 8 | Timer bubble split + main widen | f4285 split, f4286→f4293 grow, →f4302 settle | 7 + 9 fr ≈ 234 + 300 ms | +3.7% W | Measured |
| 9 | Call banner → compact: content out | f6705→f6706 | 2 fr ≈ 67 ms (before shape moves) | — | Measured/visual |
| 10 | Call banner → pill (shrink) | f6706→f6713 | 7 fr ≈ 234 ms | — | Measured |
| 11 | Pill → call compact (grow) | f6713→f6723, settle ≈ f6728 | 10 fr ≈ 334 ms (+5 fr settle) | +1.6% W | Measured |
| 12 | Call answer: banner → pill → banner | f6614→f6622→f6636 | 8 + 14 fr ≈ 734 ms | +0.7% W | Measured |
| 13 | Call long-press expand | f7078→f7083 | ≥ 5 fr ≈ 167 ms (start occluded) | +0.7% W | Measured (partial) |
| 14 | AirPods hold expand | f7437→f7455 (occluded between) | — | +1.2% W | Measured (end only) |
| 15 | Voice Memo compact appear | f9249→f9266 peak →f9274 | ≈ 8 fr settle | ≈ +7% W | Measured (camera zoom, Med) |
| 16 | Flashlight expand (wide → tall) | f9655→f9660 | ≈ 5 fr ≈ 167 ms | not measurable | Estimate |
| 17 | Shelf photo expand, blur→sharp | f20240→f20247 | ≈ 7 fr ≈ 234 ms | not measurable | Estimate |
| 18 | Swipe-hide compact → pill | f4026→f4047 | ≈ 20 fr ≈ 700 ms | n/a | Estimate (finger) |
| 19 | b-roll expand | f0099→f0108 | 9 fr ≈ 300 ms | +0.3% W | Measured (edited b-roll) |

Size facts (Measured unless noted):

| State | Width / screen | Height / width | Frames |
|---|---|---|---|
| Plain pill (idle) | 0.27 (spec ≈ 0.32; threshold shrinks edges) | 0.30 (≈ 3.4:1) | f3287–3296 |
| Compact music / maps | 0.41 | 0.19 | f2955, f2605, f5706 |
| Compact voice memo | ≈ 0.48 | ≈ 0.16 | f9274 |
| Compact call | ≈ 0.52 | ≈ 0.16 | f6731 |
| Expanded music | 0.90 | 0.49 (height 0.44 of screen width) | f3000–3026 |
| Expanded call banner | 0.91 | 0.20–0.21 | f6247, f6673 |
| Expanded FotMob | 0.92 | 0.34 | f12122 |
| Expanded Lock Launcher | 0.93 | 0.27 | f25726 |
| Expanded Shelf photo | ≈ 0.91 | ≈ 0.38 | f20255 (Estimate) |
| Flashlight | ≈ 0.5 | ≈ 1.4 (portrait) | f9660 (Estimate) |
| Face ID | small square | ≈ 1.0 | t0264 (Low) |

Geometry facts: top edge pinned in every measured morph (music y=84 px constant over 75 frames); horizontal centre constant (±1.5 px); compact ↔ pill morphs change width only (height constant ±1 px); expanded grows width and height together.

## Appendix — Video → reference → Android feature matrix (merged from VIDEO_TO_REFERENCE_FEATURE_MATRIX.md)

Video: https://www.youtube.com/watch?v=1s4IlBKLg80. Frame refs are relative to `docs/02-design-reference/evidence/youtube-video/` (`tNNNN` = 1 fps frame at second NNNN, `fNNNNN` = native 29.97 fps frame in `transitions/<dir>/`). Details and measurements: `YOUTUBE_VIDEO_FRAME_ANALYSIS.md`. Reference / Android columns are filled by a later pass.

| Video ts | Feature | Observation summary | Frame refs | Reference impl | Android status |
|---|---|---|---|---|---|
| 00:00 | Overview b-roll | Pill → wide rounded-rect expansion, 9 fr ≈ 300 ms | t0001–t0004, 00_overview_broll f00099–f00110 | TBD | TBD |
| 00:25 | Per-app enable | Live Activities toggle per app gates island content | t0042–t0062 | TBD | TBD |
| 01:20 | Music compact | Art left ear, animated waveform right ear; 0.41 screen width, pill height | t0090, f02955 | TBD | TBD |
| 01:20 | App → island on leave | App window shrinks into island, then two-stage widen to compact, ≈ 600 ms | 01_music_appear f02587–f02605 | TBD | TBD |
| 01:20 | Long-press expand | Press swell, then W+H grow together, 234 ms to 99%, +1.1% overshoot, settled ≈ 500 ms; top pinned | 02_music_expand f02984–f03000 | TBD | TBD |
| 01:20 | Expanded music | 0.90 W, h/w 0.49, rounded rect; art/title, scrubber, prev/play/next, AirPlay, favourite; content fades in after shape | f02993, f03000, t0100–t0117 | TBD | TBD |
| 01:20 | Collapse | Expanded → pill in 400 ms, monotonic, no undershoot | 03_music_collapse f03275–f03287 | TBD | TBD |
| 01:20 | AirPlay route sheet | Control in expanded opens system route sheet | t0110–t0111 | TBD | TBD |
| 02:05 | Swipe to hide | Horizontal swipe hides activity (compact → pill); reverse restores | 04_hide_swipe f04020–f04047, t0126–t0136 | TBD | TBD |
| 02:20 | Two activities (minimal bubble) | Detached round bubble splits off right end; main widens 234 ms, +3.7% overshoot | 05_timer_split f04284–f04302, t0143–t0150 | TBD | TBD |
| 02:20 | Swipe to switch activities | Swipe swaps main/bubble; another swipe hides both | 06_timer_swipe, 07_timer_swipe2, t0147–t0151 | TBD | TBD |
| 02:20 | Timer compact/expanded | Orange countdown right ear; hold → pause/stop | t0167–t0169 | TBD | TBD |
| ~03:00 | Screen recording | Red indicator; hold → stop | t0180–t0185, 08_screenrec | TBD | TBD |
| 03:08 | Maps compact | Turn arrow + distance; appear +4.9% overshoot, 267 + 267 ms; persists over other apps | 09_maps f05690–f05706, t0189 | TBD | TBD |
| 03:30 | Incoming call banner | 0.91 W, h/w 0.20; accept/decline buttons | 10_call_incoming, t0208–t0215 | TBD | TBD |
| 03:30 | Banner → compact | Content blurs out first, shape shrinks to pill (234 ms) then widens to compact (334 ms, +1.6%) | 12_call_compact f06704–f06731 | TBD | TBD |
| 03:30 | In-call compact | Green phone+timer left, live voice waveform right; ≈ 0.52 W | f06731, t0224–t0234 | TBD | TBD |
| 03:30 | In-call expanded + route menu | Hold → speaker/mute/end; audio route popup below island | 13_call_longpress f07078–f07099, t0238–t0239 | TBD | TBD |
| 04:00 | AirPods | Glyph + battery ring; hold → expanded card, +1.2% overshoot | 15_airpods_hold f07437–f07464, t0246–t0252 | TBD | TBD |
| 04:19 | Face ID / Pay | Island becomes small square with Face ID glyph → check | t0257–t0264, 16_faceid | TBD | TBD |
| 04:30 | Shazam | Listening waveform → match card (art, title, Apple Music button) | t0283–t0284, 17_shazam | TBD | TBD |
| 04:55 | Personal Hotspot | Compact green glyph + indicator | t0300–t0303, 18_hotspot | TBD | TBD |
| 05:09 | Voice Memo | Red waveform + timer compact; ≈ +7% overshoot on appear; hold → stop | 19_voicememo_appear f09249–f09274, t0313–t0316 | TBD | TBD |
| 05:18 | Flashlight | Expands wide then tall portrait capsule (~167 ms); drag adjusts brightness/beam; tap off | 21_flashlight_expand f09654–f09671, t0322–t0340 | TBD | TBD |
| 05:58 | FotMob | Crests + score compact; expanded 0.92 W, h/w 0.34 | 23_fotmob f12122, t0404–t0405 | TBD | TBD |
| 08:41 | Flighty | Not shown on island (settings only) | t0523–t0546 | TBD | TBD |
| 09:13 | Hit the Island | Ball game; island width grows at milestones | t0554–t0592, 24_hit_island | TBD | TBD |
| 09:55 | Dynamic Notes | Badge count compact; expanded note + Next/Copy/Delete/X | t0618–t0639, 25/26_notes | TBD | TBD |
| 10:40 | Shelf | Emoji ears; hold → photo card, blur→sharp in 234 ms, cutout kept visible | 27_shelf_expand f20240–f20255, t0666–t0713 | TBD | TBD |
| 12:10 | DynamicX | Live metrics in ears; expanded two-column stats | t0776–t0781, 29_dynamicx | TBD | TBD |
| 13:15 | Pixel Pals | Animated pet on left ear; expanded name + action pills | t0818–t0830, 30_pixelpals | TBD | TBD |
| 13:53 | Lock Launcher | Expanded icon row 0.93 W, h/w 0.27; tap launches app | 31_locklauncher f25726, t0857–t0861 | TBD | TBD |
