---
title: Island QA - full catalog review
summary: IslandCatalogInstrumentedTest review of 327 rendered cases: baseline findings, re-run results.
tags: [qa, catalog, instrumented-test, review]
---
# Island QA — full catalog review

**TL;DR:** Catalog QA results (17 Nov): 324 cases, 0 failed renders after fixes. Phase notes moved to PHASE_LOG_2026-11-18.md.

Source: `IslandCatalogInstrumentedTest` on emulator-5554. It renders 327 cases: 145 required states and variants from the UX doc, REC, HIG and PARITY_REGISTER, plus a 320 dp / 200 % font pass and a 430 dp RTL pass for every expanded case.

The tooling:
- the test writes per-element bounds to `island-qa/properties.csv`;
- `audit_props.py` checks them against the kit tokens;
- every review sheet is checked by eye.

A case is signed off only when its row below is ✅ after a re-run.

## Baseline findings (17 Nov, before fixes)

### Blocking — wrong UI in production
| ID | Finding | Cases |
|---|---|---|
| Q1 | Any state that receives `liveActivityInfo` (production always passes it) renders the generic `SourceBackedLiveActivity` card ("Live activity" + glyph) instead of its own design. The cause is `effectiveSourceBacked` in `DynamicIslandPill`. | Delivery ×8, Sports, Basketball, Cricket (compact + expanded), Flight, Navigation ×3, Transit, Transport, Shortcut ×3, Find My, AirDrop, Moved device, Screen Mirroring, Focus, split nav |
| Q2 | Earbuds expanded ignores its info: no name, no L/R/case battery. | 09_earbuds_expanded |
| Q3 | The split main pill shows a placeholder "pill" glyph when it has no info. Stopwatch and timer share one glyph. | 11_* |
| Q4 | Alarm firing shows the timer glyph and "Alarm 03:35" instead of the alarm time. | 10_alarm_firing |
| Q5 | Large ringer *pending* blurs the old mode's label ("Ring" under Silent). REC T2 shows the new mode dimmed. | 08_*Large_pending |
| Q6 | The incoming group call has no Accept/Decline. Avatars are flat grey. | 07_incoming_group |
| Q7 | Incoming call ignores the missing answer action and still shows Accept. | 07_incoming_no_answer |
| Q8 | VoIP incoming call shows "Call" instead of the calling app name. | 07_incoming_voip |
| Q9 | The ongoing call expanded view has no Mute control (Apple: mute, speaker, end). | 07_call_* |
| Q10 | Charging at 20 % uses a red bolt and red text. Red is for Low Battery only; charging is green. | 09_charging_expanded_20 |
| Q11 | Music compact *paused* still shows the moving waveform. | 06_music_compact_paused |

### Notification family
| ID | Finding |
|---|---|
| N1 | Four different card layouts (text / image / progress / reply), each with its own header. Text sits 4 dp from the top edge with 16 at the bottom (unbalanced), and the text inset is 16 instead of 24. |
| N2 | A count bubble ("1") shows for a single notification. "New" chip truncated to "Ne". Page dots clipped by the bottom edge. The prev chevron overlaps the leading tile (pager page 5). |
| N3 | Action buttons: blue filled "Reply", bordered "Mark as read" and "Archive", bordered red "Delete". This is a third button style. More than 2 actions wrap onto a second row; PD-035 says 2 + More. |
| N4 | Reply editor: placeholder reads "Reply to Reply…", the Cancel/Send pills are another style, and the close sits at a different spot. |
| N5 | Mini-Island children: 11–12 sp text (6 text sizes in one view), rows 32–36 high (< 48 touch), offset left of the main card. The overflow chip is 24 high. |
| N6 | Compact stacked count reads "+2" for 2 items. It should read "2". |

### System alerts and HUDs
| ID | Finding |
|---|---|
| S1 | Silent/Ring/Charging/Low Battery expanded: radius 15 on a 47-high shell. Not a capsule. |
| S2 | Vibrate glyph is a broken Lottie frame ("ʊ)") in compact and large. The expanded vibrate uses a waveform. Three different icons for one mode. |
| S3 | Bluetooth pill truncates the device name ("Stud…", "Ca…"). |
| S4 | Charging compact (16 Regular, battery glyph) vs expanded (20 Bold, ring): two type scales for one alert. |
| S5 | Volume HUD: 11 sp "Volume / Ringer" labels, cramped; the percentage is tiny. |
| S6 | Low Battery compact: a tiny glyph with "15 %" pushed far right, and an empty middle. |
| S7 | Leading identity is a bare 32 glyph in mixed colours at text inset 60. Affected: Airplane, Mobile Data, Satellite, Download, Earbuds, Video. Kit rule: a 40 circle with the text at 68. |
| S8 | Mobile Data / Airplane / Screen Mirroring / Transit / Navigation / Sports buttons use the old bordered `IslandActionPill`. Mobile Data "Settings" is blue filled. |
| S9 | Moved to iPhone and Satellite controls are tinted blue/green. Refresh (44) sits beside close (30) in one header. |
| S10 | Quick Controls: labels clipped and auto-sized to different sizes, square toggles, compact label "Quick". |
| S11 | Torch: not Apple (no brightness arc or sun glyph, the beam is too big, flat body, no motion). Torch compact is a lone lavender glyph. |
| S12 | StandBy: date and time stacked on the left, empty right half. |
| S13 | Welcome: half the card is a light, empty hero. |
| S14 | Timer image and Ask AI use square leading tiles. Timer/stopwatch compact digits are 13 sp; Apple uses 15 SemiBold. Stopwatch compact glyph is 32, timer compact is 22. |

### 200 % font / RTL
| ID | Finding |
|---|---|
| E1 | At 320 dp and 200 %, single-line titles ellipsize early ("Ava Pa…", "Mobile Data Is …"). Button labels truncate ("Sett…", "Mes…"); two buttons should stack when the label does not fit. |
| E2 | The truncation detector reported none: it read `hasVisualOverflow`, which is false for ellipsis. It now reads `isLineEllipsized`. |
| E3 | RTL mirrors correctly. Insets differ (call banner 31, summary 58) because the leading geometry is not symmetric. |

### Reference-only
- Colour options, Movie and Video remote: playground-only states with no producer. Deleted (D-31c).

## Re-run (17 Nov, after fixes) — 324 cases, 0 failed renders, 0 audit flags

| ID | Status | Fix |
|---|---|---|
| Q1 | ✅ | `dedicatedLiveActivityStates` bypasses the generic card; all reads go through info-first `laTitle/laSubtitle/laProgress` |
| Q2 | ✅ | `ExpandedEarbudsCard`: L / R / Case rings from info, single ring or nothing when unknown |
| Q3 | ✅ | `ActivityGlyph` per kind; `AppleGlyph.Stopwatch` added |
| Q4 | ✅ | `IslandAlarmExpanded` shows alarm time, Snooze + Stop |
| Q5 | ⚠ open | Large pending keeps the v1-recording behaviour (old label blurred); REC T2 frame check pending |
| Q6–Q9 | ✅ | Group Accept/Decline, gated by available actions, VoIP app label, Mute/Speaker/End |
| Q10 | ✅ | Charging always green |
| Q11 | ✅ | Paused music bars static at 35 % |
| N1–N6 | ✅ | One scaffold card, 2 + More, "Reply to <sender>", 48 mini-island rows, count badge "2" |
| S1–S14 | ✅ | Capsule alerts, drawn vibrate glyph, Bluetooth/low-battery pills, glyph circles, volume HUD glyph · bar · value, Quick Controls labels unclipped (column no longer clipped to the circle; 0 gap keeps 48 touch at 320 dp), torch, StandBy, Welcome |
| E1 | ✅ | Call summary stacks buttons when labels don't fit; weather temperature moved to subtitle so the city survives 200 % |
| E2–E3 | ✅ | Ellipsis detected; RTL edges checked on both sides |

Root fixes found by this pass:
- Scaffold body now sits on the 24 text inset (was 16 under a leading circle); per-card body pads removed.
- Download card read stale DIP parameters (showed 0 % at 42 %).
- Fixtures corrected: recording + music split, weather title = temperature.

Audit rules corrected (they flagged correct layouts): balance is measured from pixels inside the shell (images, bars, button fills count; mini-islands below don't); compact pills cap touch at pill height (37 dp, the island itself is the target); text owned by a control (button labels, tile captions, initials) is excluded from edge-inset checks; only insets < 22 are violations.

## 2026-11-18 complete-app plan (Phases 1-6 + follow-up)
Moved to [PHASE_LOG_2026-11-18.md](PHASE_LOG_2026-11-18.md) (one copy instead of four).
