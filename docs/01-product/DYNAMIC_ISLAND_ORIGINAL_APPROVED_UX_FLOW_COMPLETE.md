---
title: Product spec - approved UX flow
summary: Owner-approved interaction decisions UX-C01..C15, architect defaults PD-001..038, lifecycle, mini-islands, priorities, worked examples, plus the verbatim Nov-8 spec and 90-scenario acceptance matrix.
tags: [product, ux, behaviour, owner-decisions, spec]
---
# Android Dynamic Island — Complete Historical UX Decision & Interaction Flow

**TL;DR:** Binding behaviour contract. Section 1 = which island opens when; section 2 = UX-C01..C15; section 7.4 = priority; section 8 timers are provisional (D-32 idle-out supersedes A05). Visual authority moved to the iPhone recordings / reference app; behaviour here still wins unless a D-xx in docs/01-product/DECISIONS.md overrides it.

**Recovered conversation decisions, behavior flow, and full original specifications**  
**Original approval period:** 7–8 November 2026  
**Export generated:** 16 November 2026  
**Purpose:** Preserve what we decided during the question-by-question design process so Qoder / Gemini / Antigravity can implement and verify it without guessing.

> **READ FIRST — HISTORICAL PRODUCT CONTRACT.** This file records original approved user interactions and the architect defaults that followed. It is **not** proof that all behaviors exist in current source code. The later reference-app-first decision changed **visual/UI authority**: the Dynamic Island's appearance (including black resting surface, actual dimensions/icons/motion) should follow the new `referenceapp` when a prior old spec conflicts. Do not silently replace user-approved non-destructive notification behavior, privacy, or layered-island features when adapting the reference. If a behavior conflicts, document the conflict and resolve it explicitly. The old November 8 specs are preserved verbatim in appendices for auditability.

## 0. Approval legend: what was actually decided

- **OWNER-APPROVED (UX-C01–C10, UX-C12–C15):** Answers selected in our question-by-question UX discussion. These are the original interaction decisions.
- **OWNER-STATED DIRECTION (UX-C11):** The owner explicitly requested new arrivals as separate Mini-Islands under the expanded main; no multiple-choice letter is recorded.
- **ARCHITECT-SELECTED DEFAULTS (PD-001–PD-038, including later-labeled UX-C16):** Designed to fill in missing implementation details. These are **not** independently approved answers; they can be refined with device evidence.
- **LATER DESIGN AUTHORITY (Nov 14–15):** The user selected the complete reference Android app for exact Dynamic Island UI, assets, sizing, black default surface, animations and state coverage, while retaining an independently designed app-settings UI. This supersedes earlier experimental red Minimal visual rules; it does not automatically cancel the approved behavioral flows.
- **Evidence labels:** `Product target` ≠ `implemented` ≠ `device verified`.

## 1. The one-page answer: WHICH Island opens WHEN?

| Current condition | Trigger | Island to show / next state | Keep / protect |
|---|---|---|---|
| No queued notifications, no active activity; Idle Compact | **Single tap** | **Quick Controls — Expanded** (`UX-C01`) | No fake notification needed *Superseded by D-85: tap runs the user's custom Gestures tap action (default Quick Controls); long press opens Quick Controls.* |
| Exactly 1 eligible notification; Compact | **Single tap** | **Expanded details of that notification INSIDE Island**, with real permitted actions (`UX-C02`) | Do **not** automatically launch its app *Superseded by D-85: tap opens the source app (content intent); long press / swipe down expands the card in the island.* |
| 2+ eligible notifications (the original question used ~12); Compact | **Single tap** | **Expanded HORIZONTAL notification pager, newest first** (`UX-C03`) | Stable notification-key selection, no duplicate cards |
| Ordinary notification arrives while idle / not user-reading | Android notification posted | **Temporary expanded preview** (if eligible), then smoothly back to Compact | Item remains in Island queue and Android shade |
| Ordinary new notification arrives while user reads Expanded pager | Android notification posted | **Current Main remains selected**; subtle New/count plus Mini-Island below (`UX-C04`, `UX-C11`) | No auto page jump |
| Another ordinary notification arrives while main transient preview is visible | Android notification posted | Main preview remains; new arrival can become child Mini-Island (PD-005) | Existing transient ownership and queue |
| User taps an animated child Mini-Island | **Single tap on child** | Child **promotes to Main Expanded** (`UX-C12`) | Old main retained in pager/queue |
| Source app removes selected notification | Notification removed by source | Select next item at same position; if selected was last, previous; stay expanded (`UX-C05`) | Other items/selection stable |
| User taps `×` on a notification | Close action | **Island-only remove by default** (`UX-C06`) | OS shade notification untouched; optional explicit OS removal setting |
| Last Island notification removed and no active activity | Source or user removal | **Idle Compact** (`UX-C07`); next tap -> Quick Controls | No invisible/ghost card |
| Previously Island-dismissed notification has cosmetic update | Update | **Do not re-preview/re-add** (`UX-C08`) | Suppression stays |
| Previously dismissed notification gains meaningful new message or status | Significant update | **Eligible to resurface** (`UX-C08`) | Same-key significance policy |
| Dismissed delivery progresses tiny amount / one stop | Minor update | **No repeated preview** (`UX-C09`) | Queue policy unchanged |
| Delivery reaches first meaningful Nearby alert / major milestone | Meaningful update | **Resurface**; if compact with 12 queued, temporary preview then compact, now 13 queued (`UX-C09/10`) | Android shade untouched by default |
| Compact media, not in active user control | New ordinary message | Temporary message preview -> restore Media Compact + notif indicator (PD-026) | Playing audio continues *Superseded by D-85: no preview swap; the message emerges as a child mini-island under compact music and leaves a badge.* |
| USER-Expanded media controls | New ordinary message | **Keep media controls open**; child Mini-Island below (PD-026) | No control hijacking |
| Real incoming call while notification pager/preview open | Verified call signal | **Call presentation temporarily preempts** ordinary notification (PD-027) | Restore prior context safely afterward |
| Timer complete / critical navigation turn | Domain milestone | Appropriate critical alert/turn HUD, subject to call/reply safety priority | No fake privilege or call action |
| Charging / volume / ringer / Bluetooth transient | System state change | Short low-disruption status HUD or Compact variant | Do not add as unread message or overwrite user reading |
| Screen locked / privacy mode / insecure overlay situation | Platform event | Redact/hide unsafe content, disable unsafe touches | Never show OTP/bank message bodies insecurely |

### Immediate flowchart (product behavior, not an implementation diagram)

```mermaid
flowchart TD
    A[Island receives user tap or Android event] --> B{Safe to show content?}
    B -- No --> S[Hide or redact; no unsafe overlay]
    B -- Yes --> C{Event or tap?}
    C -- Tap --> D{Current presentation?}
    D -- Idle --> QC[Open Quick Controls]
    D -- Compact with 1 item --> ONE[Expand 1 notification inside Island]
    D -- Compact with many --> PAGER[Open newest-first horizontal pager]
    D -- Compact active activity --> ACT[Expand supported activity details or controls]
    D -- Child Mini-Island --> PROMOTE[Promote child to Main; keep old main queued]
    C -- Android event --> E{Important event?}
    E -- Real incoming call --> CALL[Call preempts; preserve/restorable context]
    E -- Ordinary while user expanded --> CHILD[Keep selected Main; add newest child Mini-Island]
    E -- Ordinary while idle/compact --> PEEK[Transient preview; then compact]
    E -- Minor suppressed update --> INPLACE[Ignore re-alert or update in place]
    PAGER --> READ[User reads selected key]
    READ --> CHILD
    READ --> REM{Selected source item removed?}
    REM -- Yes --> ADJ[Select next, otherwise previous; remain expanded]
    REM -- No --> READ
    ONE --> UP[Swipe up, outside tap, or Back]
    PAGER --> UP
    UP --> COMPACT[Collapse visual only; keep queue and OS shade]
```

## 2. Exact question-by-question OWNER approvals

Original option labels are included **only where recoverable from prior conversation context**. Missing labels are not reconstructed by guessing.

| ID | Question / situation we discussed | Original selected option (when known) | Original agreed outcome |
|---|---|---|---|
| **UX-C01** | Idle, zero notifications/activities; single tap? | **A** | Open Quick Controls *Superseded by D-85: tap runs the user's custom tap action, default Quick Controls.* |
| **UX-C02** | One notification is compact; tap? | **A** | Open its detailed card **inside the Island**, not source app *Superseded by D-85: tap opens the source app; long press / swipe down expands in the island.* |
| **UX-C03** | ~12 pending notification items; compact tap? | **A** | Open newest-first **horizontal** pager |
| **UX-C04** | Reading one pager page; normal new item arrives? | **A** | Stay on current page; show New indicator/count |
| **UX-C05** | Source app removes currently selected pager item? | **A** | Select next at same position, otherwise previous; stay expanded |
| **UX-C06** | Press `×` to dismiss notification? | **D** | Configurable; **default Island-only**, OS shade unaffected |
| **UX-C07** | Last Island item removed, no activity? | **A** | Return Idle Compact; next tap opens Quick Controls |
| **UX-C08** | Already Island-dismissed key updates? | **C** | Resurface only meaningful/new-message changes; not minor metadata |
| **UX-C09** | Dismissed delivery progress changes? | **B** | Major milestones + first meaningful Nearby alert; not every stop/percent |
| **UX-C10** | 12 queued + meaningful delivery update of dismissed item? | Not reliably recovered | Temporary expanded milestone preview, then compact with item queued (13 total) |
| **UX-C11** | New alerts while currently reading expanded Main? | Owner proposed concept, **no option letter** | Separate animated Mini-Islands **under main**, not page takeover |
| **UX-C12** | Tap a Mini-Island? | Not reliably recovered | Promote to Main Expanded; old main remains queued |
| **UX-C13** | How many Mini-Islands visible? | Not reliably recovered | Small screen 1–2, large up to 3, plus +N overflow |
| **UX-C14** | Animation/order when more arrive? | Not reliably recovered | Newest child directly below main, older ones shift down |
| **UX-C15** | What happens to an idle child? | Not reliably recovered | Adaptive timeout; touching pauses it; visually merges, no queue deletion |

**UX-C16 / PD-001 — independent mini-island timers:** This subsequently appeared in the design rules and implementation contract: each child has its own timeout; arrival of a new child never restarts older child timers; stale timer callbacks are ignored. **Historical source marks it as architect-selected, not separately owner-approved.**

## 3. Canonical presentation states and ownership

The original contract treats rendering as a combination of independent axes, not a different hardcoded engine for every screenshot:

| Axis | Examples |
|---|---|
| Domain | None, notification, music, call, timer, delivery, navigation, recorder, system HUD, concurrent activities |
| Presentation | Hidden; Idle Compact; Activity Compact; Transient Expanded; User Expanded; Pager; Reply Editor; Mini-Children |
| Interaction owner | System transient, user reading/controlling, child touch, call interruption, reply editor |
| Selection | A **stable notification key**, not just index 0/1/2 |
| Safety/environment | Lockscreen, OTP/financial sensitivity, permissions, OEM cutout bounds, IME, DND, background recovery |

**Core rule:** a new ordinary notification may update the queue, but must not steal a user-selected notification card. The *renderer* represents the state; the canonical notification queue and pure behavior policy own it.

## 4. Detailed notification lifecycle

### 4.1 Idle → first message → temporary preview → compact

```text
Idle compact (queue = 0)
  -> eligible message posted by Android
  -> queue = [message A]
  -> temporary expanded preview of A appears
  -> content becomes readable; adaptive preview timer begins
  -> timer finishes (unless user takes ownership / touches)
  -> smoothly collapse to notification compact (queue still [A])
  -> user taps compact
  -> detailed expanded A, actions only if source-backed
```

A transient preview is **not** a user-expansion session. It auto-collapses after a readable period; a user-expansion stays open until user/system changes it. Closing visuals must not cancel Android's notification.

### 4.2 One notification → tap (UX-C02)

- If the compact Island represents exactly one eligible message and no competing activity, **single tap expands the message in Island**.
- Show title, sender/body/image/progress as available and genuine notification actions. Do not automatically open the corresponding Android application.
- The user may explicitly activate an `Open` affordance if the source has a valid `contentIntent`; inline `Reply` exists only with actual `RemoteInput`.
- A swipe up or safe outside tap/Back collapses to compact and **retains** message in queue and shade.

### 4.3 Many notifications → tap (UX-C03)

```text
Compact (eligible queued keys A...L)
  -> single tap
  -> Expanded HORIZONTAL pager
  -> first page is newest eligible item on fresh entry
  -> user swipes horizontally to another page
  -> active selection stored by stable key
  -> more ordinary notifications may arrive but do not auto-switch page
```

- The pager count represents **Island-eligible items**, not total speculative unread messages; group summary + children must not be double-counted.
- Each page should adapt to real content and valid actions. The page must settle fully, without half-swiped/interrupted selection.
- Pager identity is a platform notification key; reorder, artwork update, timestamp update and insertions must not unexpectedly hijack the selection.
- The original design/acceptance target covered up to **50 eligible queued notifications**; this is a design-policy target, not a historical user answer to a separate multiple-choice question.

### 4.4 New arrivals while already reading a pager (UX-C04/C11)

```text
Main Expanded: selected = notification E
  -> new ordinary notification N arrives
  -> Main remains E (content unchanged)
  -> queue includes N, count increments
  -> subtle New indicator appears
  -> child Mini-Island N appears UNDER Main
  -> user may ignore it, continue reading E, or tap N
```

On child tap, promote N into Main and keep E available in pager. New messages must not arbitrarily change `selectedKey` or restart unrelated timers.

### 4.5 Item removal: source versus user close (UX-C05–C07)

**A. Original/source removes selected key:**

```text
Pager selected B of [A,B,C,D]
  -> Android source removes B
  -> queue [A,C,D]
  -> selection = C (next at same slot)
  -> pager remains expanded
```

If B was last, select previous; if the last eligible queue item disappears and no other domain owns Island, go to Idle Compact.

**B. User taps `×`:**

- Default: remove the selected item from **Island queue only**; **do not** cancel it from Android notification shade.
- Optional setting: allow OS-shade removal only where platform permission exists and source says item is clearable.
- For unsupported OS cancellation, do not claim success or delete unrelated notifications.
- After close, adjacent selection follows same next/previous rule. After final Island-only removal (no other activity), go Idle Compact; OS shade still has that notification by default.

### 4.6 Suppression / reappearance (UX-C08–C10)

- Island-only dismissal suppresses same stable key and insignificant content hash/status changes.
- Major **new message**, meaningful status, or first genuine delivery-nearby alert may resurface it.
- Delivery examples: `Packed`, `Out for delivery`, first `2 stops away` / Nearby, `Arriving now`, `Delivered`, `Failed`, `Canceled` — only if actual source semantics justify them. Avoid a new alert for every 60→70% or 2→1 stop change.
- **Original C10 example:** 12 Island notifications are compact. A previously dismissed delivery item receives a meaningful update → temporary expanded preview → auto-collapse → item is eligible and queue becomes 13, **OS shade unchanged** unless separate user request.
- Once the source removes the notification, remove its associated suppression record.

## 5. Layered Mini-Islands — original owner-requested Android-exclusive feature

### 5.1 Structure and ordering

```text
       [ MAIN EXPANDED — selected stable key E ]
              [ Child N3 — newest ]
                [ Child N2 ]
                  [ Child N1 ]
                      [+N]   (only if overflow exists)
```

- Children appear **below**, not above/in place of, currently user-expanded Main.
- Most recent child occupies the position immediately under Main; older ones glide downward.
- Show roughly **1–2 children on small screens** and **up to 3 on larger screens**, based on available height and keyboard; overflow `+N` counts pending child notices beyond visible children.
- A child is a separate presentation of a canonical queued item, **not a duplicate notification stored in another queue**.

### 5.2 Tap to promote (UX-C12)

```text
Main = WhatsApp A; child = Telegram B
  -> tap B
  -> B morphs / becomes Main Expanded
  -> A still exists in queue/pager
  -> selected stable key becomes B
```

### 5.3 Child expiry (UX-C15, with PD-001 independent timers)

- Every child has a visual lifetime (trial defaults: ~5s ordinary, ~7s milestone), beginning on settled entry, not while unreadable during enter animation.
- Touch pauses that child's clock; release grants grace; another new child **does not restart older timers**.
- Expiry **merges visual child into Main**; it does not delete its underlying Android notification or Island queue entry and does not change Main selection.
- If a source removes a child during animation, cancel its animation/touch target; prevent ghosts and stale callbacks.

### 5.4 Arrival bursts

On 3/10/25 arrivals in a short burst: retain all eligible notifications (subject to queue bound); do not show a dozen simultaneously expanding surfaces. Animate newest visible children and update +N, preserve reader's Main, no animation storm.

## 6. Gestures and taps — what happens, what must NEVER happen

| State | Single tap | Long press | Double tap | Swipe up | Horizontal swipe | Outside tap / Back |
|---|---|---|---|---|---|---|
| Idle compact | Quick Controls | Open Island customization/settings (architect default) | No extra action | Non-destructive no-op | No-op | Not applicable *Superseded by D-85: tap = custom Gestures action (default Quick Controls); long press = Quick Controls.* |
| Compact, exactly 1 message | Expand detail in Island | Expand detail | One logical action | Do not delete | No pager | Not applicable *Superseded by D-85: tap opens the source app; long press / swipe down expand; no double tap.* |
| Compact, 2+ messages | Open horizontal pager | Open pager | One logical action | Do not delete | Pager not active until expanded | Not applicable *Superseded by D-85: tap still opens the pager; double tap removed.* |
| Compact active music/call/timer/nav | Expand the corresponding supported activity | Open its detail/controls | No destructive shortcut | No terminating ongoing activity | Companion only on its actual hit area | N/A *Superseded by D-85: tap opens the source app / activity open action; long press / swipe down expand.* |
| User-expanded message/pager | Explicit content action only | Useful context menu if supported | No unintended × | Collapse to compact | **Navigate notification pages** | **Collapse** (where safely supported) |
| Auto transient preview | Content/action targets only | Take user ownership / pin expansion | No accidental action | Collapse | Can page after user ownership established | Collapse |
| Child Mini-Island | **Promote child to Main** | Optional expand/promote | No duplicate | Never cancel item | No hidden parent pager capture | N/A *Superseded by D-85: under an activity/call a tap opens the app; swipe down promotes to main; swipe up hides from the island only.* |
| Inline reply editor | Text/Send/Cancel controls | Text selection | No double Send | Protect draft / collapse safely | Lock pager while typing | Close IME, safe collapse, short-lived draft memory |
| Real incoming call | Verified Accept/Decline only | N/A | Never duplicate call action | May minimize visual but **not decline** | N/A | Preserve OS call affordances |

**Gesture arbitration:** horizontal page swipes and vertical collapse/scroll gestures cannot both fire from one pointer. Respect native touch slop, diagonal drags and existing hit regions. A rapid second tap must not land on a newly appeared `×` or End Call button after morphing. Outside-tap pass-through must be confirmed on the actual Android overlay window; a huge transparent touchable layer can still steal underlying app touches.

**Preference vs approval:** swipe, long-press, draft grace, motion timings and advanced tap details above were selected as implementation defaults where no direct owner-choice answer is recorded. The binding owner decisions are C01–C15.

## 7. Concurrent domains — main versus companion / interruption

> **Superseded in part by D-85 (2026-12-10, [DECISIONS](DECISIONS.md#d-85-scenario-playbook)):** a message under compact music, an ongoing call or a compact live activity now emerges as a child mini-island and leaves an unread badge on the parent instead of a preview swap (7.1 bullet 2); during a call only person messages and critical alerts spawn children (7.2); multi-activity order is call > navigation > timer/stopwatch > recording > music > download; fullscreen video/game hides the island except incoming call, alarm and finished timer.

### 7.1 Music

- Playing media keeps a persistent Compact presence and real MediaSession-backed controls.
- Compact media + new ordinary message, while user is not busy: temporary message preview, then restore media compact with notification count/companion (PD-026).
- User-expanded music controls + ordinary arrival: preserve main media controls and spawn a child (do not swap into messages).
- Multiple activities may use main + a detached companion when a genuine second activity exists; do not fabricate a meaningless waveform for every state.

### 7.2 Calls

```text
Real incoming call (ringing) -> eligible Call Presentation
  -> Answer (if supported) -> Connecting -> Active Compact / Expanded
  -> Call ends -> Call Summary / restore prior safe context
or
  -> Decline (if supported) -> restore previous safe context
```

- A legitimate ringing call can temporarily preempt a notification pager, preview or media display. Source must supply valid call signal/action or supported Android capability; no fake answer/mute/video controls.
- If a user was reading a pager, the *architect default* is to restore prior selected notification after a **short interruption (<10s)** when still valid and device unlocked; otherwise restore safe compact context.
- Do not cancel the notification queue or drop unsent reply drafts simply because a call was shown.
- Ongoing call timer must represent a real active call; post-call summary must not look like ringing or a live connected timer.

### 7.3 Timer, alarm, navigation, recording

- Timer/alarm completion can take priority above ordinary passive preview but below real ringing call; do not steal a text editor/keyboard.
- Turn-now navigation alerts can outrank routine ordinary mail while ongoing navigation is preserved compact/companion; do not invent unavailable Maps action APIs.
- Recording indicators persist while actual detection says recording active; a swipe collapse must not stop recording.
- Charging, volume, ringer, Bluetooth are short coalesced status HUDs, **not entries in unread notification pager**, unless an actual eligible posted notification separately exists.

### 7.4 Presentation priority (architect default hierarchy)

1. System safety/privacy suppression (redaction, permission, secure window).
2. Active user ownership (reply editor and touched controls guarded).
3. Real ringing call (supported notification/call capability).
4. Critical alarm/timer or immediate navigation instruction.
5. User-expanded notification or activity.
6. Ongoing navigation/media/call/recording/delivery indicators.
7. Ordinary transient notification preview.
8. Coalesced status HUD (charging, ringer, volume, Bluetooth).
9. Idle.

## 8. Timer / lifetime rules — architecture defaults, not original owner answers

> **Owner decision 2026-11-18 (D-32, supersedes A05 / D-17):** after the preview the compact notification pill idles out after 5 s back to idle; the queue is kept (tap or next arrival reopens it); ongoing/live items are exempt.

| Event / timer | Historical trial default | Must preserve |
|---|---|---|
| Ordinary auto-preview | ~3.5s short, ~5s longer; cap ~6s | Start only after content readable, pause on touch |
| Mini child visual lifetime | ~5s ordinary, ~7s priority milestone | Each child independent |
| Child touch release | Remaining time plus ~2s grace | Never delete queue item |
| Reply draft after outside collapse | Up to ~60s if unlocked | No accidental send; memory-only, clear secrets appropriately |
| Short call restoration threshold | <10s while unlocked and key exists | Restore selected key only when safe |
| Manually user-expanded view | No ordinary 3s auto-collapse | User ownership until explicit collapse/valid system event |
| Tap/drag gesture lock | Native slop + target-identity guard | No double activation/destructive leakage |

These timings and thresholds **must be treated as historical provisional defaults** and tuned against real device evidence and the reference application's actual behavior where explicitly replacing earlier visual/motion decisions.

## 9. State data and service rules

- Android notification identity should derive from `StatusBarNotification.key` and user/profile, not mutable list position.
- In-place title/body/progress/artwork updates should preserve stable key and selected page; async image callbacks cannot resurrect removed item.
- Canonical queue mirrors eligible active notifications; original acceptance target is **up to 50**, with stable selected key protected during caps.
- One source notification = one canonical item; don't double-count Android group summary with individual children.
- `×` in Island, removing source entry, visual collapse, child timeout, and ending a call are **five different events**; do not conflate them.
- `PendingIntent` action only if source supports it. `RemoteInput` only if provided. Inline reply: preserve unsent draft when safely possible; no fake actions in demo/prod.
- Sensitive OTP, financial and confidential previews are redacted on lock screen and appropriately during recording/secure apps; do not log raw bodies.
- Respect DND/notification channels, overlay permission, OEM restrictions, cutout safe bounds and IME layout. No invisible full-width touch theft.
- Process restart: reconcile from actual active notifications, clear stale children/timers/reply secrets; never emit ghost items.
- Playground and actual overlay must share behavior policy and renderer. A Playground test is **not** proof of real-device overlay touch behavior.

## 10. Worked end-to-end examples

### E01 — No notification, single tap

`Idle` → tap → `Quick Controls Expanded` → user chooses a real control / closes → `Idle`.

### E02 — One WhatsApp message arrives

`Idle` → `Transient WhatsApp Preview` → timer completes → `WhatsApp Compact` → tap → `WhatsApp Expanded` → swipe-up → `WhatsApp Compact`. The WhatsApp notification remains in Android shade throughout.

### E03 — Twelve pending messages

`12 queued, Compact` → tap → `Horizontal Pager (newest first)` → swipe to page five → 13th normal message arrives → **keep page five** + `New`/count + child → tap child → child is Main; original page five still remains queued.

### E04 — Source removes selected notification

`Pager selected index 4 (key N4)` → source removes N4 → select surviving item at same slot if one exists; otherwise previous → pager stays expanded. If that was the final item and no activity → Idle.

### E05 — Island-only dismiss and delivery milestone

`Delivery D` → user taps `×` → Island suppresses D, Android shade retains D → `75%` update ignored → first `2 stops away` milestone → D eligible to resurface with brief preview → later `1 stop away` update does not generate another unnecessary preview → `Arriving now` may resurface as real milestone.

### E06 — Busy Mini-Island stack

`Main WhatsApp A` → Telegram B arrives (`child B`) → Instagram C arrives (`child C` above B) → Email D arrives (`child D` above C) → overflow +N if needed; tap C → C becomes Main, A stays queued; B and D follow independent visual timers without queue deletion.

### E07 — Music + notifications

`Music Compact Playing` → normal message arrives → transient preview → music compact + notification companion restored. If `Music User-Expanded`, the same arrival appears as child and does not hide playback controls.

### E08 — Call preemption while reading

`Expanded pager selected N4` → valid incoming call → Call UI → short call declined/ended → if unlocked and N4 still present and safe, restore N4 (historical architect preference), else return to compact. Never drop N4 or send/cancel draft automatically.

### E09 — Reply safety

`Expanded message` → actual RemoteInput Reply → `Reply Editor` → new ordinary message arrives → keep keyboard and selected editor; indicate new child/badge → outside tap closes safely and preserves short-lived draft if permitted. No accidental Android-shade cancellation.

### E10 — Last item dismissed

`Expanded pager, one remaining` → user taps `×` (Island-only default) → `Idle Compact` → next tap `Quick Controls`. Android shade notification still exists, suppressed from Island until meaningful change.

## 11. Implementation / exam checklist (high-priority)

| Check | Expected behavior | Authority |
|---|---|---|
| Idle tap | Quick Controls | Owner C01 |
| Compact one item tap | Expanded detail in Island | Owner C02 |
| Compact many tap | Horizontal newest-first pager | Owner C03 |
| New ordinary arrival during user reading | Selected page preserved + child + New count | Owner C04/C11 |
| Selected source removal | Next else previous, remain expanded | Owner C05 |
| Close × default | Island-only; OS shade preserved | Owner C06 |
| Last item removed | Idle | Owner C07 |
| Significant update after Island-dismissal | Resurface only meaningful status/new message | Owner C08/C09/C10 |
| Mini child tap | Promote, no deletion of prior main | Owner C12 |
| Children count/order | Small 1–2, large up to 3, newest top +N | Owner C13/C14 |
| Child expiry | Visual merge, queue untouched, touch pause | Owner C15 |
| Each child timer independent | Arrival doesn't reset old timer | Architect PD-001 / later UX-C16 label |
| Expanded swipe-up / outside / Back | Safe visual collapse; source queue intact | Architect gesture default |
| Rapid taps/diagonal swipes | No destructive leakage or dual gesture | Safety invariant |
| User-expanded media + notification | Media stays main, new child | Architect PD-026 |
| Call preemption | Only verified source/action, safe context restore | Architect PD-027 |
| Lock/privacy and real actions | Redaction + real PendingIntent/RemoteInput only | Safety invariant |
| Reference-app visual parity | Follow reference XML/assets/programmatic logic, not old red Minimal | Later user direction |

## 12. Historical changes and source precedence

- **November 7–8 initial interaction design:** C01–C15 (C11 owner-specified direction) and PD-001–PD-038. Black cutout/island design ethos, but some older source/UI assets also specified an experimental red translucent `Minimal` state. Keep that archival visual detail only for traceability.
- **November 14–15 later explicit direction:** Adopt the user's `referenceapp` as visual authority for **every Island** including Idle/Minimal; use its black default, icons, radius, spacing, dimensions, compact/expanded states and motion. The main settings/application UI is to stay original, not copied wholesale.
- **Later engineering requests:** Expand coverage beyond the old 60 demo states and support arbitrary real Android notifications; one layout family at a time with XML **and** Java/Kotlin programmatic modification audit, same production renderer in Playground, screenshot side-by-side verification.
- **Priority when using this file today:** (1) privacy, non-destructive behaviors and explicit user flows; (2) current user's reference-app-first visual requirements; (3) source-proven reference implementation; (4) architect provisional defaults; (5) archived experimental geometry and styling. For conflicts affecting product behavior, document and resolve rather than silently assume a later screenshot canceled older owner decisions.

## 13. Archival source index

The following two appendices are copied from the previously saved source documents so this export is fully self-contained:

- **Appendix A:** `DYNAMIC_ISLAND_PRODUCT_BEHAVIOR_SPEC_V1.md` (original historical full product contract dated 8 November 2026; includes all **38 PD defaults**, domain precedence, gesture contract, window safety, and architecture).
- **Appendix B:** `DYNAMIC_ISLAND_ACCEPTANCE_TEST_MATRIX.md` (original full multi-directional acceptance suite, **90 scenario IDs**: A01–A40, U01–U18, C01–C12, P01–P20; expected results, evidence requirements, device matrix). They are **test targets, not past test results**.

---

## Appendix A — Full original product behavior specification (verbatim archive)

# Dynamic Island for Android — Master Product Behavior & Motion Specification

**Version:** 1.0 — 8 November 2026  
**Owner-approved decisions:** UX-C01–UX-C10, UX-C12–UX-C15; UX-C11 is treated as the owner's stated layered-islands direction (not a selected letter).  
**Design decisions completed by product architect:** PD-001–PD-038 below.  
**Status:** Authoritative PRODUCT TARGET; **not a statement that source code currently implements it**. Platform-dependent capabilities require proof on real devices.

## 1. Product philosophy: what the user's answers imply

1. **Protect attention:** Never replace a notification someone is currently reading merely because a normal new message arrives.
2. **Non-destructive by default:** Closing a visual surface is not the same as removing an island item, dismissing an Android notification, or ending a call/timer.
3. **Useful at every density:** Idle single tap = Quick Controls; one notification = one detailed card; many = horizontal pager; persistent activities get their own controls.
4. **Beautiful but restrained:** iOS-quality black cutout-anchored geometry, tactile continuous morphing, readable data, adaptive mini-island stack; do not cover the rest of the screen with 12 banners.
5. **Restore context:** Preserve the selected notification by *stable key*, including after insertions, updates, short interruptions, and collapsed/reopened sessions.
6. **Android-native honesty:** Overlay, notification data, call controls, inline replies, background execution and lock-screen access are conditional. Prefer safe fallback over pretending to offer unavailable system privilege.
7. **Power without extra questions:** Sensible configurable defaults. Require owner input only for irreversible or fundamental commercial/product tradeoffs, not routine physics/timer parameters.

## 2. Human-behavior models and safeguards

| Persona | Intent / behavior | Main risk | System response |
|---|---|---|---|
| Fast glance | Briefly reads a banner, then resumes work | Interruptions linger | Transient preview, smooth automatic collapse, no system notification cancellation |
| Deep reader | Keeps an expanded card/pager open | New alert steals context | Pin selected key, push ordinary arrivals into animated mini-islands beneath |
| High-volume communicator | 10–50 notifications, several apps/conversations | Cognitive overload and index-jumps | Newest-first virtualized pager, clear count, stable selection, overflow, grouping when trustworthy |
| Multitasker | Music + Maps + timer + incoming call | Wrong content priority, lost activity | Deterministic arbitration, small companion affordance, suspend/restore focus |
| One-handed user | Touches near status bar while walking | Accidental dismiss, inaccessible controls | Generous safe hit areas, forgiving gestures, no destructive swipe, accessible alternatives |
| Privacy-conscious user | Locked screen, OTP, bank, confidential messages | Content leakage over other apps | Redaction by default, opt-in content detail, no raw payload persistence, explicit permission checks |

## 3. Grounding and Apple comparison

- Apple officially specifies Live Activity **compact, minimal and expanded** presentations; compact/minimal tap can launch the associated app, and touch-and-hold expands; brief expansion can occur during Live Activity updates. Android notification previews and the vertical *child-mini-island stack* in this specification are **OUR CUSTOM FEATURES**, not asserted official iOS notification behavior.
- Use Apple geometry/spacing/motion principles as **references**, not iOS point values copied blindly into Android dp. Use real Android cutout/insets and visual tests on target hardware.
- Primary references: https://developer.apple.com/design/human-interface-guidelines/live-activities ; https://developer.apple.com/documentation/activitykit/displaying-live-data-with-live-activities ; https://developer.android.com/reference/android/view/WindowManager.LayoutParams ; https://developer.android.com/reference/android/service/notification/NotificationListenerService ; https://developer.android.com/develop/ui/compose/layouts/pager ; https://developer.android.com/develop/ui/compose/animation/quick-guide .

## 4. Formal model — DO NOT proliferate monolithic `IslandState` subclasses

Maintain existing `IslandState` and production data path as far as practical. Introduce *orthogonal derived presentation policy* rather than a wholesale untested rewrite:

```
Canonical notification reducer (single source of truth; framework SBN key)
  + current media/call/timer/navigation/system activity signals
  + user preferences/privacy + platform capability flags
  + immutable interaction/session state (selectedKey, ownership, replyDraft)
  + scheduled transient events (with cancellable tokens)
        -> pure BehaviorDecision(state, effects, presentation, reason)
        -> production state manager + SAME playground policy engine
        -> one real shared renderer and one platform-window adapter
```

**State axes:** (a) active domain/activities; (b) presentation {HIDDEN, IDLE, COMPACT, TRANSIENT_EXPANDED, USER_EXPANDED, REPLY}; (c) owner {SYSTEM_EVENT, USER, INTERRUPTION}; (d) current selected notification **key**, never only page index; (e) mini-island list with per-item animation/timer state; (f) touch/gesture ownership; (g) device privacy/window capability. The stack is a *presentation surface*, not a second notification database.

**Event types:** NotificationPosted, NotificationUpdated, NotificationRemoved, NotificationRankingChanged, Tap, LongPress, SwipeUp, SwipeDown, SwipeLeft/Right, OutsideTouch, Back, MiniTapped, ActionTriggered, ReplyStarted/Sent/Cancelled, TimerElapsed, ActivityStarted/Updated/Ended, ScreenLocked/Unlocked, OverlayPermissionChanged, Focus/DndChanged, ConfigurationChanged, ProcessRestored.

**Reducer invariants:** deterministic + idempotent; versioned scheduled jobs invalidated on state change; no loss of `selectedKey` due to insertion; stale image/action callbacks cannot resurrect removed items; suppress duplicate show events; no actions sent during playground simulation; presentation completion cannot cancel an OS notification.

## 5. Authoritative owner decisions — preserved unchanged

| ID | Scenario | Approved behavior |
|---|---|---|
| UX-C01 | Idle + no notifications/activities + compact single tap | **Open Quick Controls** |
| UX-C02 | Exactly one eligible notification, no other activity + compact single tap | Expand detailed notification in island |
| UX-C03 | Twelve pending notifications, no other activity + compact single tap | Expand horizontal notification pager, newest first |
| UX-C04 | User reading a pager page + new ordinary notification arrives | Keep selected page, show subtle New indication, update count |
| UX-C05 | Source app removes the *selected* notification from expanded pager | Select next; if last select previous; keep pager expanded, update count |
| UX-C06 | User taps × on expanded notification | Behavior configurable; **default remove from Island queue only**, leave Android shade untouched |
| UX-C07 | User removes final island notification, no other activity | Immediately return to Idle Compact; single tap uses UX-C01 |
| UX-C08 | Island-dismissed notification with same identity updates | Resurface for meaningful content/status/new message, not minor progress/metadata |
| UX-C09 | Delivery resurface classification | Major milestones plus first Nearby alert; not every stop/percentage change |
| UX-C10 | Compact with 12 notifications + previously dismissed delivery receives major milestone | Temporarily expand milestone, then collapse, reinsert/retain queue item (13 total) |
| UX-C11 | New ordinary notification while main content expanded | **Owner-requested direction:** separate, child mini-island emerges below main rather than replacing current content. Exact subrules below are architect defaults. |
| UX-C12 | Single tap a child mini-island | Seamlessly promote it into Main Expanded; old main remains in queue/pager |
| UX-C13 | Several arriving child notifications | Adaptive: small screen 1–2 visible, larger up to 3; +N overflow; do not obstruct main |
| UX-C14 | New child arrives | Newest mini-island immediately below main, previous children slide down |
| UX-C15 | Child idle | Smart Adaptive Timeout then visual merge; pause while child is touched; keep queue and main selection |

## 6. Architect-selected defaults, not separately owner-approved

| ID | Rule / condition | Selected default and rationale |
|---|---|---|
| PD-001 | Mini-island timers (previous pending UX-C16) | **Independent per child.** New arrivals do not restart older countdowns; touch pause, release 2s grace. Prevents endless stack on busy devices. |
| PD-002 | Mini visible lifetime | 5s normal; 7s important milestone; start when entry settles; user touch pauses; once resumed allow remaining time + 2s grace; configurable after usability tests. |
| PD-003 | Auto preview lifetime | 3.5s for short ordinary preview; 5s for longer readable content; cap 6s; start when content becomes readable; touch pauses, release allows 3s grace. These are trial defaults, not Apple's timings. |
| PD-004 | User-invoked expansion | Remains expanded until explicit collapse/outside tap/back or device state change; no forced 3s timer while reading or typing. |
| PD-005 | Incoming alert while **transient** expanded | Keep existing main preview; show next eligible ordinary notification as mini-child; main auto timer continues; when main collapses, children merge visually and stay in queue. |
| PD-006 | Tap the current main while user-expanded | Tap actual content/link may invoke **explicit Open App** affordance; empty background is no-op; never accidentally dismiss. |
| PD-007 | Idle long press | Open app island customization/settings, preserving UX-C01 single-tap Quick Controls. |
| PD-008 | Double tap | No standalone destructive shortcut; treat as one semantic action until product data supports a distinct benefit. Defend against second tap hitting newly appeared controls by stable gesture-target identity, not global 300ms blackout. |
| PD-009 | Compact swipe up | Do not destroy or clear notifications. By default no-op/subtle squeeze for idle and queued notifications; active activities remain in place. |
| PD-010 | Expanded swipe up | Collapse to previous compact arrangement, preserve queue and ongoing activity; exception user is editing reply: first protect/exit reply safely. |
| PD-011 | Compact swipe down | User opens associated detail/pager where gesture recognizer has priority and it does not compete with system shade; feature can be disabled per OEM test. Tap remains primary. |
| PD-012 | Expanded horizontal swipe | Pages eligible notifications only; preserve stable selected key. On normal activity cards, do not invent horizontal actions. |
| PD-013 | Expanded swipe down | No destructive action. Let scrollable child content and system gestures behave normally; do not fake system shade programmatic control. |
| PD-014 | Tap outside expanded island | Collapse and pass touch to underlying app **only when safely verified on that window/OS**; for reply, close IME and collapse while keeping in-memory unsent draft for up to 60s if unlocked. |
| PD-015 | New ordinary arrival while USER pager open | Add to canonical queue, persistent selection key, latest child mini-island and subtle indicator. Never page-snap. |
| PD-016 | Pagination on first open | Newest eligible notification first; manual page navigation thereafter pins selection; across brief re-expansion restore last key if still valid in same session, otherwise newest. |
| PD-017 | Pager count | Count **Island-eligible queued items**, not all Android shade entries and not inferred unread totals. Group summaries are not double-counted. |
| PD-018 | Source removes selected | UX-C05 next-else-previous; if 0 items and no activities -> UX-C07 idle; if others active -> restore active primary. |
| PD-019 | User removes selected via × | UX-C06 default Island-only, same next-else-previous selection; keep suppression entry keyed by original notification; optional OS cancellation only on explicit user setting and `isClearable` + valid permission. |
| PD-020 | Reappearance after Island-only removal | Suppress same-key insignificant changes; significant text/new-message or semantic milestone may resurrect; no fabricated semantic certainty. |
| PD-021 | Grouped messaging | Use Android group/conversation keys when reliable. One card per actual notification, optional thread grouping; no synthetic suppression of distinct messages. |
| PD-022 | Notifications posted in bursts | One initial transient primary preview; subsequent ordinary arrivals within preview become mini-items, rate-limit entry animations; queue all eligible unique items. |
| PD-023 | Child mini stack overflow | Visible 1–3 by available safe vertical space. +N counts other new, unmerged child notices; tapping overflow opens/preserves pager rather than extra full-height list. |
| PD-024 | Mini child removal/update | Change text in place for same key; remove animated child on source removal; if child expires, merge visually without removing queue; no duplicate child on minor updates. |
| PD-025 | Main promoted via mini tap | Child morphs into main; prior main returns to queue and its selected key can be restored by pager; do not mark read automatically. |
| PD-026 | Ordinary notification vs active music | Auto-preview is allowed if user is not interacting with media; after timeout restore music compact with notification companion/count. If music expanded by user, ordinary new message appears as child and does not replace controls. |
| PD-027 | Calls | Ringing call preempts ordinary notifications and passive previews only when legitimate Android call signal/actions exist; never interrupt carrier/phone system UI or fake answer/decline capability. End/reject restores safe compact activity, or previous pager if interruption <10s and user was reading it, unlocked. |
| PD-028 | Timer/alarm completion | Prominent but not equivalent to call; show critical event over passive preview; if reply editor active, avoid stealing keyboard, show obvious alert affordance with accessible fallback. |
| PD-029 | Navigation | Keep ongoing navigation compact primary or companion depending live priorities. Next-turn/turn-now updates are promoted above routine messages, but not above ringing calls. Do not claim Maps exposes full route actions unless available. |
| PD-030 | Recording/screen recording | Persistent clearly visible indicator whenever detectable; never stop recording on collapse; no unsupported device-private controls. |
| PD-031 | Charging/volume/ringer/Bluetooth | Short low-interruption transient HUD, coalesced rather than queued as unread messages. Never occupy notification pager unless meaningful actual posted notification. |
| PD-032 | Privacy | Hide sensitive message bodies by default when locked, mirroring/recording when needed, and for OTP/financial previews where classification is reasonably reliable; allow user privacy preferences. |
| PD-033 | DND, silent channels, focus | Respect system priorities and user choices. Silent/ongoing low-priority noise defaults to no auto-expand; may remain accessible in pager only if configured and eligible. |
| PD-034 | Notifications actions | Only display actions genuinely provided by source notification (`PendingIntent`, `RemoteInput`) and allowed by platform; otherwise show Open app, not fake buttons. |
| PD-035 | Action touch geometry | At least 48dp effective target where practical with safe spacing; max two primary actions per card + real overflow if more available. |
| PD-036 | OEM/cutout and game/video | Auto-position within safe insets, hide/minimize by game/full-screen choice, no unauthorized status bar replacement, no invisible full-width interception. |
| PD-037 | Process/permission failure | Restore from live active notification set on listener reconnection, clear obsolete ephemeral state and secrets, show actionable permission indicator only within own UI; no crash/ghost island. |
| PD-038 | Reduced motion and high font scale | Maintain logical transitions but replace morphs with rapid fades/geometry-safe changes when reduced motion requested; 200% font, RTL, talkback and landscape must remain functional. |

## 7. Precedence / Arbitration Contract

Order of precedence for *presentation* (not destructive removal):

1. **System and privacy suppression** — locked/secure/permission-revoked/notch unavailable: no sensitive overlay, no unsafe touch regions.
2. **Explicit user interaction ownership** — active reply editor and touched controls are protected against ordinary notification preemption; critical system events may request attention without silently sending/canceling reply.
3. **Ringing real call** — highest ordinary interrupt level; show only supported controls, yield to OS in-call UI where required.
4. **Safety/urgent timer or next navigation instruction** — high salience, bounded. Avoid hiding system safety interfaces.
5. **Manually expanded selected notification or Live Activity** — pinned from ordinary new events.
6. **Ongoing navigation, media, call duration, recording, delivery** — retain compact indicators and stable main/companion layout.
7. **Ordinary notification preview** — transient only when allowed, queued and clustered on bursts.
8. **Low priority transients (volume, charging, Bluetooth)** — brief HUD, coalesced; never overwrite active reply/user focus.
9. **Idle** — compact black cutout anchor; single tap Quick Controls.

Do not equate notification channel importance with full emergency authority; use a typed, explainable policy. If the system supplies only incomplete signals, do not invent high-priority classification.

### Priority examples

| Active context | New event | Default outcome |
|---|---|---|
| Idle | Ordinary message | Temporary expanded preview -> compact with queue item |
| Compact 12 messages | Major delivery milestone | UX-C10 temporary preview -> compact + 13 queue entries |
| User-expanded pager on page 5 | Ordinary message | UX-C04 pin selected page + newest-first child mini + queue increment |
| Transient delivery preview | New WhatsApp | Main delivery stays + child WhatsApp mini; independent timers |
| Main expanded with children | New Instagram | UX-C14 add top child; older shift down; UX-C13 clipping/overflow |
| Main expanded with mini Telegram | Tap Telegram mini | UX-C12 promote with morph; original main remains in pager |
| User-expanded main or reply | Incoming phone call | Call preempts if valid signal; suspend focus/draft; safe restoration |
| Compact music | New normal message | Temporary message preview, then music restored + badge/companion |
| Expanded music controls | New normal message | Do not steal media controls; show child notification |
| Idle | Charging connected | Short transient battery HUD -> idle, no notification queue pollution |
| Expanded pager selected item | Source removes selected | UX-C05 next / previous; keep expanded |
| Expanded pager last item | User removes Island-only | UX-C07 idle, source OS notification remains |
| Expired child mini | Any main expanded content | Visual merge only; pager queue unchanged |

## 8. Gesture and action contract

| Context | Single tap | Long press | Double tap | Swipe up | Horizontal swipe | Outside tap / Back |
|---|---|---|---|---|---|---|
| Idle, 0 notifications/activities | **Quick Controls (UX-C01)** | Customization/settings | No special action | No destructive action | No-op | N/A *Superseded by D-85: tap = custom Gestures action (default Quick Controls); long press = Quick Controls.* |
| Compact 1 notification, no activities | **Expand card (UX-C02)** | Expand same card (redundant but intuitive) | One logical tap, safe no double dispatch | No deletion | No pager action | N/A *Superseded by D-85: tap opens the source app; long press / swipe down expand.* |
| Compact >=2 notifications, no activities | **Open pager, newest first (UX-C03)** | Same pager | One logical tap | No deletion | Disabled until expanded | N/A |
| Compact Music/Call/Timer/Nav | Expand *that* activity's controls/details if supported | Expand/full details | No special action | Minimize only if safe, never end | Companion selected by its own target | N/A *Superseded by D-85: tap opens the source app; long press / swipe down expand.* |
| Main user-expanded message/pager | Explicit content-open or action | Context menu only if useful | Safe, no inadvertent × | **Collapse, preserve queue** | **Pager** | **Collapse, preserve queue** |
| Main temporary preview | Action/content targets | Convert to USER_EXPANDED, timer off | Safe | Collapse | If >1, page only after user takes ownership | Collapse |
| Child mini-island | **Promote to main (UX-C12)** | Optional preview/details promotion | One logical tap | Not destructive | No hidden pager capture | N/A |
| Inline reply | Text/action controls | Text selection | No destructive action | Protect draft and collapse safely | Pager locked while editing | Close IME and collapse; keep ephemeral draft |
| Incoming call | Answer/decline only if real supported action | N/A | Never send duplicate | Minimize/hide *visual* where safe, not decline call | N/A | Preserve OS call affordances, do not auto-reject |

**Routing:** Gesture recognizers must claim touch ownership after appropriate platform touch slop; Compose pager must not fight parent upward-collapse detection. A pointer cannot dispatch both paging and collapse. A tap is associated with the target *at pointer-down*, so a second rapid tap never activates a newly formed destructive button. Do not block all legitimate touches for 300ms.

## 9. Animated child islands and motion language

- **Visual structure:** black, near-black child surfaces emerging from main island's lower edge; compact but legible. Rounded shapes/corners consistent within family, restrained shadow/edge light, color accent only in app icon/live indicator, no generic neon glass everywhere.
- **New child:** start as shallow attached dark bump just beneath main surface -> detach vertically by a small gap -> expand to measured final chip/card dimensions -> icon/title fade in late. Use interruptible spring; initial trial movement 220–340ms (not an official Apple requirement).
- **Arrival while 2/3 visible:** new child enters immediately below main; older child positions interpolate down. Lowest displaced past cap visually merges while remaining queued. Never draw beyond safe screen budget.
- **Child tap:** child's position/shape transforms into main bounds without temporary duplicate card; previous main content crossfades into pager queue representation; stable key swap at a deterministic commit point.
- **Child expiry:** reverse visual movement and fade under main, no notification removal or user selection change.
- **Burst:** coalesce many arrivals in one frame, animate newest visible child and compact '+N' increase; no dozen individual animations; no persistent relayout churn.
- **No abrupt snapping** on keyboard appearance, rotation, sudden child expiry, system UI changes or 200% font. Animate only when safe; support reduced motion and accessibility motion scaling.
- **Trial layout targets:** compact height near 37dp where device safe; expanded width = min(available width - safe margins, 408dp); main expanded grows to content but bounded by available height; mini vertical budget <= min(3 visible, available safe viewport) and should not cover status/system controls or occupied keyboard. Exact pixel tokens require screenshots/device testing.
- **Performance:** prefer draw/transform animations (`graphicsLayer`, `Animatable`) over remeasuring entire overlay each frame where feasible; instrument jank on low-end phone; never promise constant 60 fps from a setting alone.

## 10. Notification data, suppression, and classification

**Identity:** Use real platform `StatusBarNotification.key` for identity; retain user/profile segregation. Treat `postTime`, text and action changes as *updates to an existing key* rather than a new identity. Stable pager keys must not shift on in-place updates.

**Item fields (derived or normalized):** stable key, package/user identity, category/channel importance, event timestamp, text/title/subtext, conversation/group key, remote-input/action capabilities, attachment/artwork reference, progress/chronometer, clearable/ongoing, privacy classification, semantic milestone if reliable, content hash, last acknowledged content fingerprint, island-only suppression state, queue eligibility and mutation sequence.

**Source removal** always clears queue item and suppression entry. **User Island-only dismissal** creates a suppression record for same key/fingerprint, without canceling Android shade. **Significant update** may revive only when reliable change detected. For delivery: first nearby alert (for that journey/key), arriving, delivered, failed, canceled or comparable clear milestone; percentage, one-stop decrement, ETA jitter and artwork-only changes do not revive. If semantic classification uncertain, prefer not to re-alert repeatedly; show updated content only when manually opened. For messaging, actual new message content/message timestamp when available can revive; ignore timestamp-only repaint.

**Group eligibility:** ignore empty summaries that double-count children, respect notification channel importance, do not put ongoing system service noise in pager by default. Preserve accessibility label/identity. Count refers only to retained *eligible* queue items, not speculative unread state or hidden sensitive notifications.

**Lifetime:** Queue mirrors active eligible notification records, subject to explicit Island-only suppression. Do not permanently store raw message text; persistent preferences can store policy not content. Clean up suppression for source removal, app reinstall, user switch or listener reconnection as appropriate.

## 11. Platform windows, security, and action safety

`TYPE_APPLICATION_OVERLAY` is not a privileged iOS Dynamic Island. `FLAG_NOT_TOUCH_MODAL` sends touches OUTSIDE the **actual window bounds** behind it; transparency inside a large full-width window does not automatically create pass-through touch holes. `FLAG_WATCH_OUTSIDE_TOUCH` yields a special outside event, not a full gesture stream. Prototype bounds for primary and child islands and consider separately bounded touchable windows, or an explicitly non-touchable animation-only layer whose pass-through is verified; respect Android 12+ untrusted-overlay rules. If safe outside-tap detection fails on OEM, prefer safe alternate collapse (up swipe, Back, close control) over trapping touches.

Do not overlay sensitive/system permission dialogs, secure authentication entry, lockscreen content or call/emergency UIs in an unsafe way. Notification access must be explicit and revocable. `PendingIntent` can be absent/canceled; `RemoteInput` works only if source offers it; phone actions vary by dialer and role; media controls depend on active session. All user actions must be idempotent where possible and provide failure feedback.

## 12. Accessibility, preferences, and metrics

**Defaults exposed in settings:** notification preview on/off and duration, category filters, × behavior (Island only / Android too when clearable), privacy previews, idle capsule visibility in full-screen/games, animation intensity/motion, mini duration/visible count (advanced), compact positioning/calibration. Keep settings manageable: Basic vs Advanced; no hundreds of toggles.

**Accessibility:** semantic announcements for new mini count without reading sensitive body, explicit next/previous pager actions for TalkBack, RTL ordering test, controls at useful touch sizes, contrast in bright sunlight, 200% text scalable without clipping, prefer reduced motion where system requests. No reliance only on color, velocity or horizontal gesture.

**Telemetry (opt-in/local first):** rates of inadvertent dismiss, failed tap-through, missed mini taps, animation jank, stale queue keys; no message body logs. Build debug-only event timeline with timestamps, selectedKey, event type and state, never raw protected content by default.

## 13. Cross-axes test coverage matrix methodology

Exhaustiveness is **combinatorial**, not a single linear story:

- Notification density: 0, 1, 2, 3–4, 5–12, 13–50, grouped, many updates to same key.
- Domain: none, normal message, sensitive/OTP, group message, progress/delivery, music, call, timer, navigation, recording, system HUD, dual activity.
- UI: hidden, idle, compact, transient expanded, user expanded, horizontal paging, mini-child stack, reply IME, transitional animation.
- Events: new, update minor, update material, source remove, user Island-only remove, optional OS cancel, TTL expire, action success/fail, call start/end, lock, permission revoke, window resize.
- Gestures: tap, double, hold, up/down, horizontal, drag diagonal, action, child tap, outside, Back, TalkBack alternatives.
- Environment: small/large/punch-hole/left/right/foldable, font 1x/2x, LTR/RTL, DND, battery saver, screen recording, Android 12+, OEM-specific.

The companion `DYNAMIC_ISLAND_ACCEPTANCE_TEST_MATRIX.md` enumerates representative pairwise and risk-targeted scenarios. The team must expand coverage automatically from these axes; **a row marked Implemented does not mean Verified until there is test evidence**.

## 14. Phased implementation strategy and handoff

**Phase 0:** Read completed Gemini 02B corrected audit and UX-C11 research; reconcile this owner-authoritative target with reality; tests and current behavior baseline. Do not blindly adopt Gemini's unverified 'verified' claims.

**Phase 1:** Create/use canonical pure interaction-policy/reducer with stable key, safe collapse semantics, auto preview owner state, event trace, unit tests. Wire to production AND playground without changing overlay layout yet. *Next assignment: Task 03.*

**Phase 2:** One/many notification pager; stable-key selection, update/removal behavior, classification/suppression and realistic debug fixtures. Device gesture tests.

**Phase 3:** Layered animated mini-islands in debug renderer + overlay touch-prototype; adaptive stacking +N, timers, tap-to-promote and reflow; verify tap-through before prod flag.

**Phase 4:** Activity arbitration: media/calls/timers/navigation/recording/HUD/dual activity, true action dispatch/capability fallbacks, interruption restoration.

**Phase 5:** Visual polish: camera cutout geometry, motion tokens, animation previews, accessibility, type scaling, low-end performance, screenshots.

**Phase 6:** OEM/Android version matrix, privacy, lock, DND, IME, battery saver, production instrumentation, release isolation and rollout gating.

**Release blockers:** no ghost notifications after remove; no accidental shade cancellation; no click theft on underlying apps; no leaked lock-screen content; no unverified 'always works' actions; no regression of C01–C15; no user-ownership page jumps; no source-app actions in debug mock mode; no unverified giant transparent overlay touch surface.

## 15. Product governance

- **Owner approved:** C01–C10 and C12–C15, plus the intent in C11.
- **Architect defaults chosen:** PD-001–PD-038; revise from usability evidence, not from repetitive owner questionnaires.
- **When to ask the owner:** irreversible payment or privacy policy, a tradeoff that significantly affects user safety, or a brand-level interaction that cannot be resolved with observed user intent. Otherwise **choose a default, document it, implement and test**.
- **Gemini role:** implement only one bounded phase at a time, with source diff, tests, physical screenshots and evidence; ChatGPT acts as examiner and approves progression.
- **Verification reality:** Uploaded Task 02A files were reviewed. The user says Task 02B and the UX-C11 research addendum are complete, but those newer report contents and the actual source repository are not available in this response, so no implementation or verification is asserted here.

## 16. Family-by-family coverage (source-audit 50-variant catalog)

The prior audit claims a 50-row variant matrix across 16 core domain types and 19 Live Activity kinds. Those counts are an inventory claim, not 50 demonstrated independent integrations. Every listed family must be mapped into a consistent presentation policy and receive a capability label before release:

| Family (including audited variants) | Compact/idle/default | Expanded behavior / controls | Important exception / device proof |
|---|---|---|---|
| Hidden + Idle/Minimal | Hide if explicitly disabled or privacy/security demands; otherwise ambient capsule | Idle single tap Quick Controls; idle long press settings | Cutout/hide-on-fullscreen; no invisible touch surface |
| One notification, multiple stacked, progress/download, inline reply | App glyph/counter; auto-preview for eligible posts | One detail card or horizontal pager; real actions only; progress updates in place; IME reply | Never cancel OS shade on collapse; pager selected key stable |
| Music compact/expanded | Real media session artwork and playback icon | Play/pause, seek/skip only if supported | Paused/external session changes; maintain notification indicator |
| Ongoing / incoming call / call summary | Persistent call timer and clear incoming call signal | Only verified call actions; summary time-bounded | Not all VoIP/carrier dialers expose action intents; do not promise call interception |
| Charging normal/low battery | Non-persistent HUD or alert; low battery higher salience | Details optional, no fake recharge control | Battery state and threshold debouncing; app cannot replace OEM UI |
| Ringer silent/vibrate/normal + volume HUDs | Brief mode and level transition, coalesced | Only real accessible controls | Respect device settings/permission/DND; avoid repetitive animation |
| Bluetooth connecting/connected | Brief trusted-device indicator | Device detail only when API/permission supplies it | Avoid spoofed pairing flow |
| Quick Controls | Only in response to UX-C01 or explicit user action | Available controls; disabled states explained | Permissions: flashlight etc. may be unsupported/in use |
| Pro/access expiry | User-relevant status only | Explicit non-deceptive entitlement action | Never interrupt active call/reply or masquerade as urgent system UI |
| Timer | Persistent countdown with compact text | Start/pause/reset only for app-owned or explicitly supported timer | Do not claim control of unrelated Clock app timer without valid action |
| Delivery | Compact time/status when reliable | Status detail, track action only when provided | UX-C08–C10 meaningful milestones, first Nearby alert, dedupe |
| Flight | Status/gate/time if notification provides reliable data | Relevant detail or Open App | No live flight data if source doesn't provide it |
| Sports | Team icons/score if reliable update source exists | Match detail/Open App | No invented scores or unofficial feeds |
| Navigation / Transit route | Persistent upcoming instruction if source shares it | Turn/ETA/destination details when available | Avoid pretending to replace Maps turn navigation with inaccessible data |
| Voice memo / screen recording | Accurate persistent indicator | Real app-owned controls only | Never start/stop another app's recording via fake controls |
| Shortcuts runner | Run/progress/success/fail | Open owning app or permitted shortcut action | No unauthorized automation/background action |
| Focus mode | Brief status indicator, may suppress normal previews | Explain state and settings access | Respect Android DND access; no fake control over other apps |
| AirDrop / AirPods / Moved-to-iPhone | Apple-brand-specific notions are **not assumed Android platform capabilities** | Prefer meaningful Android equivalent (Quick Share, Bluetooth earbuds, migration app) when integration actually exists | No fabricated Apple proprietary protocol or service capability |
| Satellite / Find My | Show only actual Android service/status information if publicly available | Safe deep-link to supported service | Never simulate an SOS or emergency request as though performed |
| Video remote / screen mirroring | Status of actual connected session | Supported controls only | Google Cast or OEM capabilities vary |
| Airplane / mobile data alerts | Short status transition | Supported app settings destination, not silent toggle when restricted | Network access may be role/permission dependent |

**Shared action abstraction:** Every card surfaces a `CapabilitySet`: `canOpenApp`, `canReply`, `canDismissOS`, `canMediaControl`, `canCallControl`, `canPauseTimer`, `canShowSensitiveContent`. Renderer and policy must omit—not silently fake—unsupported action affordances. New hardware integrations require their own short verification task and should not block core notification features.

## 17. UI/animation quality bar — Apple-inspired, not stock imitation

### Layout anatomy

**Compact:** Camera-safe matte-black surface, one leading app/activity identity, one trailing actionable status/count, visually continuous with camera cutout. No dense tiny text. Main and companion bubble must be clearly distinguishable by function, not arbitrary decoration.

**Transient preview:** A single fluid morph from compact capsule into a bounded readable card. Header is source app + sender/time, body has one to three useful lines, bottom has zero to two *real* actions. Avoid nested close buttons entering exactly where the user just tapped. Return to the same logical compact activity after timeout.

**User expanded pager:** Stable top anchor/cutout with one card in the main surface; title and app identity fixed in predictable place, page `k of n` clear; subtle page dots when count small and numeric count for 12+. Page changes move content horizontally but do **not** move the camera anchor or reframe entire window needlessly. Expand height only enough to fit content within safe viewport.

**Mini-island stack:** Visually emerge beneath the main, with tight staggered spacing; newest first; smaller than main and progressively less prominent. Child typography and iconography meaningful; avoid chat-like 3-line banners if they would crowd foreground app. Overflow `+N` is a visible count, not a hidden offscreen endless stack.

**Multiple activities:** Prefer one main active activity plus a compact secondary indicator when feasible; do not render 12 equally-important islands. An active ongoing recording/call must not disappear silently because a WhatsApp message arrives.

### Motion design contract

| Transition | Meaning | Motion recommendation (trial, tunable) | Failure mode to test |
|---|---|---|---|
| Idle -> compact data | Establish event identity | 180–280ms size/opacity spring | No tiny badge or lost icon |
| Compact -> transient expanded | Invite glance | 260–420ms continuous geometry/content stagger | New Close button never catches second tap |
| Compact -> user expanded | User owns attention | Interruptible spring with stable hit targets | No gesture dispatch mid-layout change |
| Expanded -> compact | Return focus to underlying app | Reverse trajectory 220–380ms | Original notification still present |
| Main -> mini child emerge | New secondary arrival | Attached bump -> detach -> widen, 220–340ms | No covered button/touch theft |
| Mini insertion reorder | Show newest-first | Older children translate down with spring | No jumping/overlapping card |
| Mini expiry merge | Notification remains but child closes | Reverse translation, fade to main boundary | No queue deletion |
| Mini promotion -> main | Deliberate context switch | Geometry morph/identity handoff; page selection commits once | No duplicated buttons, wrong action recipient |
| Pager horizontal | Browse at controlled speed | Native fling with bounded snapping and overscroll | No accidental vertical collapse |
| Phone critical preemption | Attention only when urgent | Faster controlled morph; suppress cosmetic bounce | Cannot deny call action/source UI |
| Progress/timer update | Information refresh | Numeric/color transitions, no full capsule resize | No battery/jank storm |
| Reduced motion | Equivalence without motion | Short fade and instant stable bounds | Identical actions/accessibility |

**Animation implementation principles:** Motion has *continuity* (same object appears to move), *purpose* (draws attention proportionally), *interruptibility*, *no layout/hitbox races*, *frame-budget awareness*, and *quietness under bursts*. Use spring-based Compose animations where appropriate; native pager must drive gesture animation while content transitions cooperate rather than compete.

### Visual review gates

Capture and compare **real device screenshots** of idle, one message compact, auto preview, expanded 1 message, 12-card pager, main+1 mini, main+3 minis/+N, child promotion, music+notification, active call, inline reply+IME, navigation, 320dp/200% text, 430dp/RTL, left/right cutout, and reduced motion. Geometry must be measured against safe insets, not judged from static mocked mockups alone.


---

## Appendix B — Full original acceptance test matrix (verbatim archive)

# Dynamic Island — Multi-Directional Acceptance Scenarios

**Status:** Product acceptance targets, NOT test execution results. **Key**: A = automatic normal event, U = user action, C = critical event, P = platform/lifecycle. Each test must run through the canonical production policy in the Playground; platform-only interactions additionally need an actual overlay / device test. Confirm notification identity, selectedKey, screen bounds, queue count, action dispatch, and final UI state.

| ID | Context / event sequence | Expected observable result | Test priority |
|---|---|---|---|
| A01 | Idle, zero active items -> tap | Quick Controls open (C01) | P0 |
| A02 | Compact one ordinary message -> tap | Expanded message details, OS notification untouched (C02) | P0 |
| A03 | Compact 12 eligible notification keys -> tap | Horizontal pager opens, newest at first (C03) | P0 |
| A04 | Compact 50 mixed messages -> tap | Pager handles all eligible keys without duplicates or blank cards | P0 |
| A05 | Compact 1 message -> auto preview completes | Compact badge still represents notification; no OS cancellation | P0 |
| A06 | Transient preview reading; normal second arrives | Main preview stays; child emerges below; counts update | P0 |
| A07 | Transient preview -> timeout while child exists | Main and child merge/collapse visually; both queue keys retained | P0 |
| A08 | User-expanded pager page five -> new normal message | Selected key/page remains; New indicator and child emerge (C04) | P0 |
| A09 | User-expanded pager page five -> 3 notifications in 100ms | Main unchanged; children newest-first with safe overflow | P0 |
| A10 | User-expanded pager page five -> ranking reorder | Selected stable key unchanged | P0 |
| A11 | User-expanded pager page five -> same-key minor update | Card content updates in place; no new page, no new child | P0 |
| A12 | User-expanded pager page five -> new attachment/artwork | Key unchanged, async artwork cannot overwrite newer record | P1 |
| A13 | Source removes currently selected middle pager item | Next surviving key selected; remains expanded (C05) | P0 |
| A14 | Source removes currently selected final pager item | Previous surviving key selected (C05) | P0 |
| A15 | Source removes non-selected item | Current selected key unchanged; count decrements | P0 |
| A16 | Source removes final eligible item, no activity | Idle compact; tap Quick Controls | P0 |
| A17 | User clicks ×, default setting | Removes Island entry only; OS shade notification remains (C06) | P0 |
| A18 | User clicks ×, optional OS-dismiss, clearable & permitted | Cancel original Android notification exactly once; if unsupported explain failure | P0 |
| A19 | User clicks ×, OS-dismiss chosen but non-clearable | Never claim success; preserve source item or Island-only fallback per explicit safety policy | P0 |
| A20 | User × removes last island entry, 0 activities | Directly idle compact (C07) | P0 |
| A21 | User Island-dismisses same key -> progress 60->70 | Suppressed, no expansion or new child (C08/C09) | P0 |
| A22 | User Island-dismisses delivery -> first '2 stops away' | Meaningful resurrection once, with preview if compact (C09/C10) | P0 |
| A23 | Same delivery -> 2 stops -> 1 stop | Do not repeatedly resurrect (C09) | P0 |
| A24 | Same delivery -> arriving now | Meaningful resurfacing; maintain unique queue key | P0 |
| A25 | Same delivery -> delivered | Meaningful milestone; display with non-misleading completed state | P0 |
| A26 | Same delivery -> ETA +/- 1 min | Suppressed unless real threshold/event justifies status change | P1 |
| A27 | Same-key messaging reply adds new message timestamp/body | Resurface only on genuinely new content, not timestamp-only repaints | P0 |
| A28 | Source removes key; later reposts genuinely new key | Treat as new notification; suppression for removed key cleared | P0 |
| A29 | Expand main; second new child arrives | Child appears directly below main with emerging motion (C11/C14) | P0 |
| A30 | Two existing children; third arrives | Third becomes top, old children move down smoothly | P0 |
| A31 | Small screen stack 4 arrivals | Adaptive 1–2 visible children; other new items +N | P0 |
| A32 | Large screen stack 5 arrivals | At most 3 visible children; overflow +N | P0 |
| A33 | Four children while keyboard visible | Stack safely shrinks/suppresses; does not cover reply UI | P0 |
| A34 | Tap Telegram child during WhatsApp main | Telegram morphs into main; WhatsApp stays in pager (C12) | P0 |
| A35 | Child expires untouched | Visually merges into main, queue unchanged (C15) | P0 |
| A36 | New child enters while old child near timeout | Old independent timer not restarted (architect C16) | P0 |
| A37 | Finger held on child past timeout | Child remains visible while touch active | P0 |
| A38 | Release touched child | Smart grace then visual merge, no queue deletion | P0 |
| A39 | Source removes child midway through entry animation | Cancel animation; no ghost child/touch target | P0 |
| A40 | Burst of 25 notifications | Queue bounded by actual active items; compact +N indicator, no animation storm | P0 |
| U01 | Swipe up expanded notification | Collapse only; OS shade and queue unchanged | P0 |
| U02 | Tap outside user-expanded pager on supported device | Collapse without stealing underlying button touch | P0-device |
| U03 | Tap outside while full-width transparent animation layer exists | Underlying target remains clickable, or safe explicitly documented fallback | P0-device |
| U04 | Compact notification rapidly double tapped | Only intended single action; new × never accidentally triggered | P0-device |
| U05 | Long press with small finger drift | Recognized within native touch slop; no unintended swipe | P0-device |
| U06 | Diagonal swipe inside pager | Exactly one intent: horizontal page OR vertical collapse, never both | P0-device |
| U07 | Pager fast fling right, reverse mid-gesture | Stable key settles to one valid page without snapping out | P1-device |
| U08 | Swipe with RTL layout | Correct logical direction and accurate indicator | P1-device |
| U09 | Tap × while card is animating | Only intended stable target is actionable; no neighbor hit | P0-device |
| U10 | Main expanded empty background tapped | No destructive action or accidental app switch | P0 |
| U11 | Tap explicit notification Open action | Uses available content intent, handles failure without dropping item | P1-device |
| U12 | Reply action supports RemoteInput -> send | Sent once, no duplicate dispatch; UI updates on actual result | P0-device |
| U13 | Reply button not offered by source | No fake Reply UI; honest fallback | P0 |
| U14 | Typing reply -> new normal notification | Keyboard/focus and selected key stay; silent child/badge only | P0-device |
| U15 | Typing reply -> outside tap | IME closes and island collapses safely; ephemeral draft rule honored | P1-device |
| U16 | Explicit Back while user-expanded | Collapse to compact; no OS shade cancel | P0-device |
| U17 | Press and hold idle | Opens customization/settings; idle single tap remains Quick Controls | P1 |
| U18 | TalkBack pager next action | Moves to next valid key without requiring a swipe | P0-device |
| C01 | Main normal preview -> real incoming call | Call surface preempts; current notification preserved | P0-device |
| C02 | User pager open -> short declined call | Returns to prior selected key if still active, unlocked | P0 |
| C03 | Long call ends | Restore compact with active activities, not stale expanded overlay | P1 |
| C04 | Call source lacks answer PendingIntent | Hide/disable unsupported answer action; safe app/system handoff | P0-device |
| C05 | Ongoing music + normal message | Brief message preview then music primary + notification affordance | P0 |
| C06 | User-expanded media + new message | Controls remain visible; message is child mini | P0 |
| C07 | Music + timer completes | Timer completion visible with priority, music remains active | P0 |
| C08 | Navigation turn-now + low-priority email | Nav stays visible; email queued, no attention hijack | P0 |
| C09 | Screen recording active + new message | Recording indicator persists; sensitive content policy applied | P1 |
| C10 | Incoming call during reply | Don't send draft; suspend safely; show system-capable call controls | P0-device |
| C11 | Flight/sports/delivery live update | Update in place without duplicating keys or forcing unrelated main navigation | P1 |
| C12 | Battery low/charging/volume HUD while pager open | Coalesce transient HUD, don't overwrite selected notification | P1 |
| P01 | Lock screen activated during expanded sensitive message | Hide/redact content immediately, no stale touch overlay | P0-device |
| P02 | Unlock while queue still active | Safely restore compact, never expose stale sensitive text automatically | P0-device |
| P03 | Notification Access revoked | No crashes/ghost notifications; user-friendly settings guidance in own app | P0-device |
| P04 | Overlay permission revoked | Remove window immediately and report capability disabled safely | P0-device |
| P05 | Listener restarts with active notifications | Reconcile state using actual keys, no phantom duplicates or re-alert storm | P0-device |
| P06 | Phone rotates / cutout offset changes | Main and children reposition into safe bounds, no overlap with status icons | P0-device |
| P07 | 320dp screen @200% text | No clipped title/actions; adaptive child budget | P0-device |
| P08 | 430dp screen + RTL | Correct bounds, ordering, text, pager gestures | P0-device |
| P09 | Full screen game/video + user preference minimize | No persistent visual blockage; system gestures work | P1-device |
| P10 | Android 12+ touch security/protected application | No untrusted-touch workaround; safe fallback when taps blocked | P0-device |
| P11 | Battery saver/background process kill | Gracefully restore after permitted restart, no illegal foreground launch | P1-device |
| P12 | Android notification group summary and children | Correct eligible count, no duplicate visible messages | P0 |
| P13 | Notification from alternate Android user/profile | No key collision or private-data crossover | P1-device |
| P14 | Paired wearable/media device connects and disconnects | Accurate hardware HUD only if permission and data available | P1-device |
| P15 | Reduced-motion setting or 0x animator scale | Content remains functional; no inaccessible motion-dependent state | P0-device |
| P16 | Screen recording, privacy mode enabled | Sensitive mini child text redacted; icons/counters remain useful | P0-device |
| P17 | Source notification's PendingIntent canceled before click | No crash, no false success, queue unchanged as appropriate | P0-device |
| P18 | 50 notifications, pager middle, process rotation | Stable selection restores by key when lifecycle permits | P1-device |
| P19 | Child touch on split-window transparent gap | Underlying app gesture passes through, child's actions still respond | P0-device |
| P20 | Stress 100 rapid post/update/remove events | Final reducer snapshot deterministic; all timers canceled for removed keys | P0 |

## Evidence required for each test

- Stable ID / test name and source file.
- Precondition, actual events, exact expected and actual state.
- Automated JUnit/Compose assertion or reproducible on-device gesture with device/build/version.
- Screenshots for visual layouts and short frame recording or timestamps for motion (redacted fixtures only).
- Clear PASS / FAIL / BLOCKED / NOT RUN; claims about APIs must not be confused with device proof.
- Must assert **Android shade notification intact** where test expects Island-only behavior.

## Device matrix minimum

Realme 8 Android 13 (from earlier reports, claimed but not independently verified), plus at least one Android 12+ alternate OEM device and a different cutout/screen geometry; CI emulators across 320/393/430dp, 1x/2x font, RTL, 0.5x/1x/2x animation scales. Device-specific tests are BLOCKED, not PASSED, if hardware unavailable.

