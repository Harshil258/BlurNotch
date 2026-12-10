---
title: Plan coverage
summary: Every point of the approved 2026-11-16 plan with status (code / partial / open / skip / device-pending), commits, and later passes.
tags: [parity, plan, coverage, status]
---
# Plan coverage: every point of the approved plan (2026-11-16)

**TL;DR:** No row is PASS without a device frame. Read top-down: conflicts, measurements, rulebook, motion, phases, then later passes; the 2026-11-18 phases are in PHASE_LOG_2026-11-18.md.

Status key:

| Status | Meaning |
|---|---|
| ✅ code | Implemented and unit-tested |
| 🟡 partial | Part of the point is done; the rest is named |
| ❌ open | Not started |
| ⏭ skip | Deliberately not done; the reason is given |
| 📱 | Not yet checked on emulator-5554, so not PASS |

**No row is PASS until a device frame exists.** Only B0 and C1 have device evidence (`PARITY_REGISTER.md`).

**Commits** on `review/reference-parity`:

| Commit | Content |
|---|---|
| `6179249` | Docs |
| `aa98b49` | Morph |
| `ffa806c` | Ringer pill |
| `5a527dc` | Pager, large ringer, charging |
| `c0674c3` | Bud, recording dot, gestures |
| `6c97ee1` | Stopwatch/timer |
| *uncommitted* | Alarm, Face ID, flashlight, sdp-height fix (build running) |

## §0 Conflicts resolved

| Topic | Decision | Status |
|---|---|---|
| Idle tap | C01 Quick Controls | ✅ unchanged. 🟡 Premium expiry can still take the tap (Svc `performIslandInteraction`); see D-gestures |
| Tap on 1 notification | C02 detail in island | 🟡 pager shows the single card. **No Open button.** D11 lifecycle not reviewed |
| Long press idle | Settings (PD-007) | ✅ code 📱 opens the app on the island tab; if the app is already open, it may stay on the current tab |
| Long press activity | Expand | ✅ code 📱 |
| Ringer holds | 2.4 s / 1.5 s | ✅ code (2.95 s incl. choreography; large 1.65 s after confirm) |
| Expanded auto-collapse | Notification PD-003, user-expanded PD-004, activity 1.7 s | 🟡 activity 1.7 s ✅. Notification PD-003/004 not reviewed (D11) |
| Swipe-to-remove | Opt-in, island-only | ❌ `notif_swipe_to_dismiss` still unread |
| Tap/long-press partitions | Opt-in, off by default | ❌ E17 |
| docs/01-product/DECISIONS.md log | Every deviation logged | ❌ **file does not exist yet** |

## §1 Measurements in `AppleIslandSpec`

| State | Target | Status |
|---|---|---|
| Plain island 125×36.7 | idleWidth / pillHeight | ✅ |
| Waist 0.345 | waistWidth 135.5 | ✅ |
| Silent 0.635 / Ring 0.546 | 249.6 / 214.6 | ✅ device-checked (C1) |
| Large Silent/Ring 285/258 × 56 | spec + geometry | ✅ code 📱. Height bug (sdp ×1.3 → 73 dp) fixed in the uncommitted change |
| Charging 0.807 | wideAlertWidth 321 | ✅ (pre-existing) |
| Recording dot minimal 0.453 | 178 | ✅ code 📱 |
| Split: bubble 37 circle, 7 gap, group-centred | splitGap / pillHeight | ✅ code 📱 (music+notification pair only) |
| Stopwatch / timer expanded 377×87 | timerExpanded* | ✅ code 📱 |
| Alarm ~374×90 | shares 377×87 | ✅ code 📱 (3 pt under, accepted) |
| Face ID in-app square 143 | — | ⏭ T11: not observable on Android |
| Face ID unlock ~190 | faceUnlockWidth | ✅ code 📱 |
| Flashlight 232×322, r 50 | flashlight* | ✅ code 📱 |

## §2 Trigger → state rulebook

| # | Trigger | Status | Gap |
|---|---|---|---|
| T1 | Ringer change → normal alert 2.4 s | ✅ device-checked | — |
| T2 | Our Silent toggle → large alert, pending → confirm | ✅ code 📱 | Quick Controls ringer tiles (`ActionSystemController`) still post the normal alert. Should they use the large one? |
| T3 | Short press swell, then back through the waist | ❌ | Pill press is **0.96 shrink**; Apple swells +12% W / +50% H |
| T4 | Charger → 2.4 s | ✅ code (2950 ms) 📱 | — |
| T5 | Second timed activity → split | ❌ | Bubble only for NotificationWithMusic. Needs a multi-activity model in `IslandStateManager` |
| T6 | Tap compact activity → swell → merge → waist → expanded; 1.7 s collapse | 🟡 | Waist ✅, 1.7 s ✅. Press **swell** ❌ (same as T3) |
| T7 | Expanded buttons swap icons in place | ✅ code 📱 | Pause/play, reset/✕ |
| T8 | ✕ → dip below idle → regrow | ✅ via Collapse morph | — |
| T9 | Torch on → card 2.3 s → compact torch while on | ✅ code 📱 | Uses `TorchCallback` + `live_alert_flashlight` pref |
| T10 | Alarm fires → expanded until snooze/✕ | 🟡 code 📱 | Card ✅, excluded from 1.7 s ✅. **Check that the source alarm activity arrives expanded** |
| T11 | In-app Face ID square | ⏭ | Not observable on Android; to be logged in docs/01-product/DECISIONS.md |
| T12 | Secure unlock → green compact ~1 s | ✅ code 📱 | Hold 1.5 s total |
| T13 | Screen recording dot / expanded / "Saved" | 🟡 | Dot ✅, expanded real time ✅. **"Recording Saved" transient ❌** (needs a real stop signal; no fake) |
| T14 | Voice memo | 🟡 | Expanded real time ✅. **Compact shows hard-coded `00:45`** ❌ (fix in progress) |

## §3 Motion grammar

| Rule | Status |
|---|---|
| G1 content leaves first (blur + fade ~120 ms) | ✅ Gate B unit test; device-recorded collapse |
| G2 swap through the waist, spring ≤1.5% | ✅ Gate B |
| G2 large ringer ~18% overshoot | ✅ code (`largeAlertGrow`) 📱 not measured |
| G3 collapse dip 0.84 → regrow | ✅ Gate B + device |
| G4 compact → expanded: swell + waist + grow | 🟡 waist ✅, **swell ❌** |
| G4 expanded → own compact monotonic, bubble buds late | ✅ Direct morph. 🟡 bud timing not synced to the last 40% |
| G5 capsule radius h/2; flashlight 0.22×W | ✅ |
| G6 holds | ✅ ringer 2.4 / 1.5, charging, Face ID 1, glance 1.7, flashlight 2.3 |
| Reduce motion → snap | ✅ app setting. **System animator scale ❌** (P15, Phase F) |

## §3b Small states

| Rule | Status |
|---|---|
| S1 breathing dot | ✅ code 📱 (screen recording) |
| S1 dark-background keyline | ⏭ The overlay cannot read the wallpaper; proposal is a theme-based keyline in docs/01-product/DECISIONS.md |
| S2 bud with metaball neck | ✅ code 📱 |
| S3 group centring | ✅ (Row centred as a group) |
| S3 split main pill shows glyph only | ❌ depends on T5 |
| S4 newest attached, older detached | ❌ depends on T5 |
| S5 tap → bubble absorbed → waist → expanded | 🟡 the neck runs in reverse on merge; no explicit absorb-before-waist sequencing |
| S6 timeout → bud-off late | 🟡 same as G4 |
| S7 one ends → merge → survivor full compact | ❌ depends on T5 |
| `IslandBud` vertical (Mini-Islands) | ❌ D14 |

## §3c Reference app

| Item | Status |
|---|---|
| Tap / long-press partitions (opt-in) | ❌ E17 (prefs exist, unread). Long-press partition label is still wrong |
| Long press + drag = volume ±1/40 px | ❌ E17 (`music_long_press_volume` unread) |
| Multi view: dots, arrows, clear-one, reply, swipe-up | ✅ code 📱 (pager wired) |
| Multi view: clear-all keeps ongoing | 🟡 not re-checked against the pager |
| Multi view: opt-in swipe-to-remove with drag feedback | ❌ |
| Expanded popup 5 s / small 30 s timeouts | ❌ `notif_expanded_disappear_seconds` unread (D11) |
| Ask AI, expiry, StandBy, weather, delivery, sports, quick controls | ❌ E16 audit. Weather card still hard-codes **"Cupertino"** and "H:76° L:58°" |
| Flashlight | ✅ (C10) |
| Face lock | ✅ (C6) |
| Volume alert 3000 → Apple 2400 | ✅ |
| Feature highlight on empty tap | ⏭ C01 wins (Quick Controls); highlight only in the first-run welcome |

## §4 Personas

| Persona | Point | Status |
|---|---|---|
| HIG | Idle stays 125, not 178 | ✅ |
| Motion | One shared sequencer | ✅ `IslandMorphController` |
| Android | Size the overlay window to the max target before a grow | ❌ **not done**. Risk of clipping the 322 dp flashlight card; verify on device |
| Android | Remove composition `Log.d` | ✅ |
| Product | No invented events | 🟡 new code uses real sources. **Remaining placeholders:** "Sarah Jenkins"/"Lunch today?" (compact fallback), "200 m" nav, 0.65 progress fallbacks, weather values, `00:45` |
| QA | Side-by-side + 20 fps motion strip per state | 🟡 only the ringer has a side-by-side |

## §5 Phases

### A: Audit
✅ `BEHAVIOUR_BASELINE.md`, `ACCESS_MATRIX.md`.

### B: Motion foundation
✅ The sequencer and Gate B pass. 🟡 `IslandBud` exists for the horizontal bubble only; vertical is not built.

### C: System alerts and live activities

| Step | Status |
|---|---|
| C1 ringer pill | ✅ device-checked |
| C2 large ringer | ✅ 📱 |
| C3 charging | ✅ 📱 |
| C4 small states | 🟡 (see §3b) |
| C5 stopwatch / timer | ✅ 📱 |
| C6 Face ID | ✅ 📱 (uncommitted) |
| C7 alarm | ✅ 📱 (uncommitted) |
| C8 screen recording | 🟡 "Saved" missing |
| C9 voice memo | 🟡 compact time |
| C10 flashlight | ✅ 📱 (uncommitted) |

### D: Notification system

| Step | Point | Status |
|---|---|---|
| D11 | Preview lifecycle, readable 3.5–6 s, paused by touch | ❌ not reviewed |
| D11 | Back / outside tap collapse visual only | 🟡 outside tap ✅, Back not checked |
| D12 | Pager for 2+, stable selection | ✅ 📱 |
| D12 | No fake Reply; RemoteInput only | ✅ 📱 |
| D12 | Real actions | ✅ 📱 |
| D12 | Swipe-up with 2+ items | ✅ 📱 |
| D12 | **C04 "New" / count indicator on arrival** | ❌ (count symbol exists; no "New") |
| D12 | Opt-in swipe-remove | ❌ |
| D12 | U18 TalkBack previous/next | ✅ (pager semantics) |
| D13 | C08: resurface only when meaningful (not timestamp-only / `inboxLines`) | ❌ |
| D13 | C09: packed / out-for-delivery / failed / canceled milestones | ❌ |
| D13 | A18: OS cancel result checked + failure message | ❌ |
| D13 | Tombstones stored twice | ❌ |
| D14 | C11: Mini-Islands under expanded music | ❌ |
| D14 | Mini-Islands on `IslandBud` vertical | ❌ |
| D15 | Message during compact music shows preview; during expanded music gets child | ❌ |
| D15 | Call preempts and restores; HUDs never queued | ❌ not audited |

### D-gestures

| Point | Status |
|---|---|
| Idle long press → settings | ✅ 📱 |
| Activity long press → expand | ✅ 📱 |
| Horizontal swipe on compact | ✅ 📱 |
| Engine events `OutsideTap`, `TapExpandedBody`, `DoubleTapCompact` sent | ❌ |
| Premium expiry stealing the idle tap (C01) | ❌ |

### E: Reference-only states
- E16 audit: ❌
- E17 partitions, drag volume, label fix: ❌

### F: Hardening

| Point | Status |
|---|---|
| Lock-screen redaction | ❌ |
| IME | ❌ |
| DND | ❌ |
| Reduced motion via system animator scale | ❌ |
| 200% font | ❌ |
| RTL | ❌ |
| Cutout left/right | ❌ |
| Touch pass-through | ❌ |
| Restore with no ghosts | ❌ |
| UX §14 blockers | ❌ |

## Settings with no runtime reader (verified by grep)
- `gesture_partitioning_enabled`
- `gesture_haptic_enabled` (the pill uses its own `hapticEnabled`; this pref is unread)
- `music_long_press_volume`
- `notif_swipe_to_dismiss`
- `notif_expanded_disappear_seconds`
- `weather_enabled`

## §6 Verification debt
- **Device frames needed for:** pager, large ringer, bud, recording dot, gestures, stopwatch/timer, alarm, Face ID, flashlight, charging hold.
- **Parity register:** add rows for C2–C10 once the device frames exist.
- **Motion check:** run `measure_island.py` on Large Silent / Large Ring for the 18% overshoot.
- **Overlay window:** confirm the 322 dp flashlight card is not clipped.

## Update after `1f86bf0`

**Now done:**
- ✅ code 📱 C6, C7, C10.
- ✅ sdp height fix.
- ✅ placeholders removed (D-15).
- ✅ press swell (T3/T6/G4).
- ✅ `docs/01-product/DECISIONS.md` written.
- ✅ settings now read at runtime: gesture haptics, swipe-to-dismiss, expanded popup delay, weather gate.
- ✅ UX-C04 "New" chip.
- ✅ Mini-Islands under user-expanded music and activities (PD-026, acceptance C06).
- ✅ §9 Mini-Island motion: bump, neck, detach, widen, late copy.

**Still open from that pass:**
- ❌ `notif_compact_disappear_seconds` (the 7th unread setting, found later).
- ❌ partitions / long-press volume (E17).

## UX doc contract (`docs/01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md`): open items

| Ref | Requirement | Status |
|---|---|---|
| §1 / C11 | Child Mini-Island under an expanded notification, transient preview, user-expanded music or activity | ✅ code 📱 |
| §4.1 / PD-003 | Preview timer starts when readable, pauses on touch, 3 s grace on release, cap 6 s | 🟡 readable start ✅ (`PreviewReadable`). Touch-pause / grace / cap not verified |
| §4.2 / PD-034 | `Open` affordance when the source has a contentIntent; no fake buttons | ❌ no Open button on the card |
| §6 | Long press on a transient preview turns it into USER_EXPANDED (timer off) | ❌ |
| §6 / PD-011 | Compact swipe down opens detail / pager | ❌ |
| §6 / U16 | Back collapses the user-expanded view | ❌ not wired (overlay has no Back handling) |
| §6 / PD-008 | Double tap: one logical action; target identity guard | 🟡 configured double-tap action exists; target guard not audited |
| §4.6 / C08 / A27 | Resurface only on new content (not timestamp-only, not `inboxLines` alone) | ❌ REG:122-123 |
| §4.6 / C09 | Packed / out-for-delivery / failed / canceled milestones; first Nearby only once per journey | ❌ |
| A18 / A19 | OS-cancel result checked; never claim success | ❌ |
| PD-017 / P12 | Group summaries not double-counted | not audited |
| PD-027 / C02 | Call preempts; restore the selected key if the call lasted under 10 s and the device is unlocked | not audited |
| PD-028 | Timer/alarm completion above passive preview, below call; never steals the IME | not audited |
| PD-029 / C08 | Nav turn-now above routine messages | not audited |
| PD-031 / C12 | HUDs coalesced, never overwrite the selected notification | not audited |
| PD-032 / P01 / P16 | Redaction when locked / recording (children redaction exists) | 🟡 |
| PD-033 | DND / silent channels: no auto-expand | not audited |
| PD-035 | At most 2 primary actions + overflow, 48 dp targets | not audited |
| PD-038 / P15 | System animator scale 0 → reduced motion | ❌ |
| A33 | Children shrink or hide while the keyboard is up | 🟡 hidden while replying ✅; IME height not considered |
| A40 | Burst coalescing: newest visible children + "+N", no animation storm | ✅ engine + LazyColumn |
| §11 | Child windows must not steal touches (separate bounded windows) | ❌ device check |

## UX doc pass 2 (this commit)

| Ref | Status |
|---|---|
| §4.2 / PD-034 Open affordance | ✅ code 📱 — `Open` is added whenever the source has a contentIntent |
| PD-035 two primary actions + More | ✅ code 📱 |
| §6 long press on a preview pins it | ✅ code 📱 (`PinPreview` engine event) |
| §6 / PD-011 compact swipe down opens | ✅ code 📱 (D-19) |
| §6 / U16 Back | ⏭ D-18 |
| C08 / A27 no timestamp-only resurface; inbox lines compared | ✅ tested |
| C09 packed / out-for-delivery / failed / canceled, each once | ✅ tested |
| Chats mentioning "order" are not deliveries | ✅ tested |
| A18 / A19 OS-cancel failure is reported, never claimed | ✅ code 📱 |
| PD-027 restore the expanded page only after a <10 s call on an unlocked device | ✅ code |
| PD-028 a critical alert never takes the surface from an open reply | ✅ code |
| PD-031 / §7.4 a message outranks a HUD | ✅ tested (D-16) |
| PD-033 DND-held / low-importance channels never auto-expand | ✅ code 📱 |
| PD-038 / P15 system animator scale 0 → reduced motion | ✅ code 📱 |
| P12 group summaries | ✅ pre-existing: empty summaries are dropped (listener:356) |
| `notif_compact_disappear_seconds` | ⏭ D-17 |

**Still open after pass 2:**

| Ref | What remains | Status |
|---|---|---|
| PD-003 | Preview touch-pause, 3 s grace and 6 s cap | not verified on device |
| A33 | Child budget ignores IME height | ❌ |
| PD-008 | Double-tap target guard | not audited |
| §11 / P19 | Touch pass-through of the child stack | ❌ device |
| T5 / S3–S7 | Two-activity split | ❌ |
| E16 / E17 | Reference-only states, opt-in gestures | ❌ |
| Phase F | Remainder (lock redaction device test, RTL, 200 % font, cutout left/right) | ❌ |

## Pass 3

| Item | Status |
|---|---|
| PD-003 preview pauses while touched, 3 s grace on release | ✅ code 📱 |
| A33 child budget minus IME height | ✅ code 📱 |
| T5 / S2–S7 two-activity split, bubble swap, survivor | ✅ tested 📱 |
| E17 long-press partition | ✅ code 📱 (D-22) |
| E17 hold-and-slide volume | ✅ code 📱 (D-24) |
| E17 tap partition | ⏭ D-21 |
| E16 reference-only states | ⏭ D-23 (no real producer; nothing fake is shown) |

**Phase F: remaining items that only a device can prove (not PASS):**
- P01/P02/P16 lock and recording redaction on screen (redaction code exists)
- RTL pager direction (U08/P08)
- 200 % font at 320 dp (P07)
- cutout left/right placement (P06)
- overlay touch pass-through incl. the child gap (U02/U03/P19)
- notification-access / overlay revoke (P03/P04)
- listener restart reconcile (P05)

## 2026-11-18 complete-app plan (Phases 1-6 + follow-up)
Moved to [PHASE_LOG_2026-11-18.md](PHASE_LOG_2026-11-18.md) (one copy instead of four).
