# Android Dynamic Island — Complete Historical UX Decision & Interaction Flow

**Recovered conversation decisions, behavior flow, and full original specifications**  
**Original approval period:** 7–8 November 2026  
**Export generated:** 16 November 2026  
**Current design expansion:** 22 November 2026 — Sections 14–20 add the UX-master scenario plan; Sections 21–26 add explicit resting-state restoration and a full transition contract. Historical sections and verbatim appendices remain preserved.  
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
| No queued notifications, no active activity; Idle Compact | **Single tap** | **Quick Controls — Expanded** (`UX-C01`) | No fake notification needed |
| Exactly 1 eligible notification; Compact | **Single tap** | **Expanded details of that notification INSIDE Island**, with real permitted actions (`UX-C02`) | Do **not** automatically launch its app |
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
| Compact media, not in active user control | New ordinary message | Temporary message preview -> restore Media Compact + notif indicator (PD-026) | Playing audio continues |
| USER-Expanded media controls | New ordinary message | **Keep media controls open**; child Mini-Island below (PD-026) | No control hijacking |
| Real incoming call while notification pager/preview open | Verified call signal | **Call presentation temporarily preempts** ordinary notification (PD-027) | Restore prior context safely afterward |
| Timer complete / critical navigation turn | Domain milestone | Appropriate critical alert/turn HUD, subject to call/reply safety priority | No fake privilege or call action |
| Charging / volume / ringer / Bluetooth transient | System state change | Short low-disruption status HUD or Compact variant | Do not add as unread message or overwrite user reading |
| Screen locked / privacy mode / insecure overlay situation | Platform event | Redact/hide unsafe content, disable unsafe touches | Never show OTP/bank message bodies insecurely |

**Expanded decision catalog:** Section 15 contains **176 additional real-world scenario rows** (`MX-A01`–`MX-J16` across ten categories), Section 16 records proactive UX design choices, and Sections 21–26 define exact state-to-state transition destinations and restoration invariants. The quick table above remains the short lookup; use both catalogs for engineering, review and tests.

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
| **UX-C01** | Idle, zero notifications/activities; single tap? | **A** | Open Quick Controls |
| **UX-C02** | One notification is compact; tap? | **A** | Open its detailed card **inside the Island**, not source app |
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
| Idle compact | Quick Controls | Open Island customization/settings (architect default) | No extra action | Non-destructive no-op | No-op | Not applicable |
| Compact, exactly 1 message | Expand detail in Island | Expand detail | One logical action | Do not delete | No pager | Not applicable |
| Compact, 2+ messages | Open horizontal pager | Open pager | One logical action | Do not delete | Pager not active until expanded | Not applicable |
| Compact active music/call/timer/nav | Expand the corresponding supported activity | Open its detail/controls | No destructive shortcut | No terminating ongoing activity | Companion only on its actual hit area | N/A |
| User-expanded message/pager | Explicit content action only | Useful context menu if supported | No unintended × | Collapse to compact | **Navigate notification pages** | **Collapse** (where safely supported) |
| Auto transient preview | Content/action targets only | Take user ownership / pin expansion | No accidental action | Collapse | Can page after user ownership established | Collapse |
| Child Mini-Island | **Promote child to Main** | Optional expand/promote | No duplicate | Never cancel item | No hidden parent pager capture | N/A |
| Inline reply editor | Text/Send/Cancel controls | Text selection | No double Send | Protect draft / collapse safely | Lock pager while typing | Close IME, safe collapse, short-lived draft memory |
| Real incoming call | Verified Accept/Decline only | N/A | Never duplicate call action | May minimize visual but **not decline** | N/A | Preserve OS call affordances |

**Gesture arbitration:** horizontal page swipes and vertical collapse/scroll gestures cannot both fire from one pointer. Respect native touch slop, diagonal drags and existing hit regions. A rapid second tap must not land on a newly appeared `×` or End Call button after morphing. Outside-tap pass-through must be confirmed on the actual Android overlay window; a huge transparent touchable layer can still steal underlying app touches.

**Preference vs approval:** swipe, long-press, draft grace, motion timings and advanced tap details above were selected as implementation defaults where no direct owner-choice answer is recorded. The binding owner decisions are C01–C15.

## 7. Concurrent domains — main versus companion / interruption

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

## 14. UX MASTER EXPANSION — 22 November 2026

**Directive:** The product architect owns the remaining ordinary UX decisions. The owner should not have to invent scenarios or choose between dozens of narrow options. Think from the perspective of someone reading a private message, a delivery rider checking progress, a driver following navigation, a person typing, a parent receiving calls, a high-volume notification user, a TalkBack user, and someone using a budget Android phone. These use cases are simultaneous, not mutually exclusive.

**Status of this expansion:** Sections 14–20 are a **recommended product contract** ready for engineering examination, not evidence of working code, verified animation, or a fresh owner vote. Earlier UX-C01–C15 remain binding owner decisions; UX-C11 is specifically the owner's instruction for animated children **below an expanded main island**. The new `MX-*` scenarios and `NPD-*` choices are architect-designed extensions. Conflicts are decided in this order: physical safety/privacy → explicit owner decisions → user's later `referenceapp` visual authority → current evidence-backed platform limitations → architect defaults. Never interpret an animation mockup as permission to fake platform capabilities.

### 14.1 North-star interaction model

The user must always know three things: **what is currently open**, **what arrived without interrupting**, and **what will happen if I touch or dismiss something**.

| Layer / owner | Its job | What it must never do |
|---|---|---|
| **Main Island** | Primary focused card (notification, pager page, media, timer, navigation, call, Quick Controls). Once user-expanded, it is *owned by the user*. | Ordinary arrivals must never replace it, scroll it to the top, reset it, or close it. |
| **Mini-Island stack underneath** | Temporary compact signals for eligible *new* arrivals while Main is expanded or under an eligible transient preview. Newest immediately below Main, older shift down. | Never become unrelated floating heads-up banners; never delete canonical items when expiring. |
| **Horizontal notification pager** | Durable, newest-first collection of eligible active items; identity is stable across insertions, updates, and removals. | Never index-hop to a newly inserted item while the user reads. |
| **Compact Island** | Low-attention glance surface and quick entry point into the correct current activity or queue. | Never pretend a swipe dismisses an OS notification or ends a call. |
| **Android/source layer** | Truth about messages, actions, media, calls, delivery milestones and permission. | Island UX never manufactures an action, source state, user read receipt, or new Android notification. |

**Primary layered experience:** Main WhatsApp message A stays expanded. Telegram B arrives → B buds out directly **below** A. Instagram C arrives → C buds under A and B shifts lower. Email D arrives → D becomes top child; old children shift or are represented by `+N`. Tapping C intentionally promotes C to Main and retains A in the pager. Children time out by **visual merge only**; A remains untouched. A true phone call can interrupt only under the safety/arbitration contract. When the user deliberately collapses Main, children retire into the compact notification presence without deleting their source items.

**Meaning of states:** `Main selected` is not `most recent`; `Mini shown` is not `queue item created`; `Mini expired` is not `read`, `dismissed`, or `removed`; `Island ×` is not `Android cancellation`; `Activity minimized` is not `activity stopped`; `New badge` is not an inferred unread count.

### 14.2 Premium UX rules — ordered by importance

1. **Attention is expensive.** A user's explicit focus wins over ordinary notifications. No content or hit-target jumping while reading or typing.
2. **An arrival is informative, not coercive.** New children are recognizable but short-lived; no audio/haptic on every passive entry and no full-page hijack.
3. **Destructive actions require semantic certainty.** Collapse, Island-only removal, OS cancellation, ending a call, and sending a reply are five distinct decisions.
4. **The layer under Main is a real feature.** Animated child surfaces are separate visual/touch targets *under* expanded Main, not stacked inside it or substituted with generic Toasts.
5. **Motion explains relationship.** Birth, shifting, promotion, and merge must convey where an item came from and where it went. Motion is never allowed to alter event truth.
6. **Keep one source of truth.** Queue and identity are normalized once; children and page positions are projections, not cloned notifications.
7. **Priority is contextual.** A ringing call, navigation turn or timer finish differs from a marketing push; channel importance alone is insufficient evidence of an emergency.
8. **A small screen is not an invitation to block content.** Preserve Main readability; reduce child count, use `+N`, or defer children if geometry is unsafe.
9. **Privacy by default.** Lock, authentication, sensitive message, work profile and capture conditions cannot expose private details through the overlay.
10. **No phantom controls.** If the real source exposes no reply, call, mark-read, seek or stop action, do not draw one as though it works.
11. **Settings are deliberate.** A useful default is preferable to dozens of user-configured rules. Expose a small Basic page; isolate optional power controls in Advanced.
12. **Reference-fidelity is visual; user behavior is authoritative.** Copy correct black silhouette, spacing, assets, interactions and motion from the owner-selected `referenceapp` where permitted, but preserve the custom horizontal pager and emerging children.

### 14.3 Arbitration: who is allowed to change Main?

| Current Main owner | Incoming event | Main response | Side / restoration behavior |
|---|---|---|---|
| **User reading notification/pager** | Ordinary item from another source | **Keep exact selected key, visible scroll anchor and current hit targets** | Create/update newest child below, count grows if canonical new key |
| **User-expanded media/Live Activity** | Ordinary item | Keep activity controls | Child below Main; do not pause music |
| **User editing reply** | Ordinary item | Keep reply, cursor, keyboard and draft | Quiet child/badge only if safe above keyboard; otherwise defer visual child |
| **Transient preview (no user ownership)** | Ordinary item | Keep first preview until its own timer or direct user action | Subsequent arrivals as children; collapse merges all children into compact queue |
| **User-owned Main** | Same stable key content update | Preserve read position and selection; refresh safely in place | If unread content would shift text, show unobtrusive “Updated/New messages” affordance until user chooses or reaches end |
| **Any non-system Main** | Valid ringing call | Supported call presentation may temporarily preempt | Suspend previous context; restore if still relevant, unlocked, and not unsafe |
| **Reply editor** | Real call / alarm | Never silently send, discard or expose draft | Preserve draft privately; allow OS call/safety UI; resume safely if possible |
| **Any Main** | Privacy, authentication, keyguard, permission loss | Redact/minimize/hide as appropriate immediately | No confidential text in window, debug trace or notifications |
| **Pager Main** | Its source notification removed | Choose next at same position, else previous | Remain expanded unless queue now empty; protect other children |
| **Any Main** | User explicitly taps a child | Promote that child to Main | Prior Main remains in queue/history, without synthetic read or dismiss |

### 14.4 Time and motion defaults for usability testing

These are **proposed starting points**, not platform promises or claims of Apple's exact timings.

| Interaction | Recommended trial rule | Evidence gate |
|---|---|---|
| Child appears | Bud from lower edge, separate and reveal identity; 220–340 ms interruptible motion | Video capture at normal and slowed playback; icon/text readable before timer starts |
| New child shifts old children | Position animation, no snapping or bouncing into Main's hit targets | 3 rapid arrivals, drag during shift, frame timing |
| Child lifetime | 5s ordinary, 7s real milestone; independent monotonic clocks | Touch pause, arrival burst and stale-callback tests |
| Child release | Resume with remaining time and ~2s grace; dragging or TalkBack focus pauses | Release/promotion races; accessibility |
| Ordinary passive preview | Roughly 3.5–5s reading time, cap ~6s for normal content; selected user-expansion removes timer | Short/long content on actual devices |
| Main entered intentionally | **No passive auto-collapse** | Read a long notification for 30s without losing Main |
| Entry bursts | Coalesce multiple arrivals in same frame/window; one principal birth animation, count change | 3, 10, 25 arrivals without animation storm |
| Reduce Motion | Short opacity/geometry-safe transition, no budding travel or excessive scaling | System setting on + TalkBack |
| Haptics | Subtle single tick for intentional child promotion or pager page settle, if enabled; no haptic storm on incoming alerts | Battery/performance/user preference review |

## 15. EXPANDED REAL-WORLD SCENARIO DECISION MATRIX

All `MX-*` rows are **desired behavior/test scenarios**, not implementation claims. Every row inherits the privacy, real-action, owner-approved and safe-window rules above. Each row describes an observable outcome, not a screenshot-only layout. `P0` = release safety/approved behavior, `P1` = premium primary path, `P2` = advanced polish. The matrix expands the original quick table and the original 90 acceptance scenarios; those archived test IDs remain unchanged.

### A — Idle, compact entry and everyday discovery (12)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-A01 | Fresh launch, zero notifications and activities → single tap idle pill | Open genuinely useful Quick Controls; no placeholder message | P0 |
| MX-A02 | Idle pill → user long-presses | Open Island customization/settings, not Quick Controls; back restores idle | P1 |
| MX-A03 | Idle pill → fast double tap | Only one Quick Controls opening; second tap cannot hit a newly appeared switch | P0 |
| MX-A04 | Exactly one eligible notification → tap compact | Expand that notification **inside** Main; do not launch app | P0 |
| MX-A05 | 2, 12 or 50 eligible notifications → tap compact | Open horizontal pager newest-first, show accurate eligible count | P0 |
| MX-A06 | Music playing, unread notification waiting → tap music compact | Expand music controls; notification available as explicit companion/indicator | P1 |
| MX-A07 | No item, media stops → compact activity removed | Return to idle compact, still tappable for Quick Controls | P1 |
| MX-A08 | One eligible item disappears while compact | Resolve to idle or another active domain without flashing an empty card | P0 |
| MX-A09 | Compact is shown over full-screen game → user wants quiet | Apply quiet/game policy: suppress disruptive auto-preview, retain accessible queue | P1 |
| MX-A10 | Compact pill is partially covered by camera cutout | Anchor to actual inset/cutout; shrink content safely, not touch target invisibly | P0 |
| MX-A11 | User has never granted notification access | Explain benefit and permission in own settings; Quick Controls remain honest about available functions | P0 |
| MX-A12 | User returns after many hours with large queue | First intentional tap opens newest-first pager without autoplaying 50 previews | P1 |

### B — Incoming items and transient previews (14)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-B01 | Idle → first ordinary message arrives | Readable transient preview, then compact with item retained | P0 |
| MX-B02 | Transient preview → user taps empty background | Take user ownership of same item where hit area makes intent clear; no accidental app launch | P1 |
| MX-B03 | Transient preview → another ordinary item arrives | Keep current Main until timer; spawn child underneath, add canonical key | P0 |
| MX-B04 | Preview showing → ten items arrive in 300ms | Coalesce birth animations and `+N`; no sequence of ten full-card takeovers | P1 |
| MX-B05 | Same key receives timestamp/icon repaint | Refresh only meaningful visible field; do not replay birth animation or increment queue | P0 |
| MX-B06 | Same conversation gets new actual message | Update existing keyed card/thread and show new content indicator; no duplicated identity | P1 |
| MX-B07 | Notification has no text | Use app/source identity and truthful available summary; never invent a body | P0 |
| MX-B08 | Very long message posted | Show bounded preview with clear affordance to expand/read; timer begins after readable layout settles | P1 |
| MX-B09 | Two items share posting timestamp | Deterministic tie-breaker; no pager or child order flicker | P1 |
| MX-B10 | Silent channel or DND-muted content arrives | Queue if eligible but no unsolicited expanded preview; honor channel/user choice | P0 |
| MX-B11 | Ongoing sync/progress updates every second | In-place status if eligible, not one notification or mini per update | P1 |
| MX-B12 | Previously Island-dismissed delivery updates 64%→66% | Remain suppressed; no renewed preview | P0 |
| MX-B13 | Dismissed delivery reaches first nearby milestone | One truthful milestone preview when compact; retain updated item in queue and Android shade | P0 |
| MX-B14 | Original transient preview removed before timeout | Cancel its timer safely; select appropriate surviving compact/preview, no ghost image | P0 |

### C — User-expanded Main and horizontal pager (18)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-C01 | User opens pager containing 12 alerts | Page 1 is newest at fresh entry; horizontal swipes change by one selected stable key | P0 |
| MX-C02 | User has swiped to page 5 → a new alert arrives | **Keep page 5**; show New/count and child below, no content jump | P0 |
| MX-C03 | Pager on page 5 → two older items update | Stay on same key; update relevant fields without resetting scroll | P0 |
| MX-C04 | Pager currently selected notification removed by source | Next at same position, else previous; remain expanded | P0 |
| MX-C05 | User taps Island `×` while on pager page | Island-only suppress selected by default; OS notification remains; next/previous logic | P0 |
| MX-C06 | User dismisses last Island item, no other active domain | Smooth transition to idle compact, next tap Quick Controls | P0 |
| MX-C07 | User removes one item while a child for another key is visible | Remove only intended key; unaffected child and Main preserve identity | P0 |
| MX-C08 | User reads long paragraph at scrolled position → same key updates | Preserve reading anchor; stage appended messages or provide New indicator instead of jumping | P1 |
| MX-C09 | User reaches bottom of a conversation card with pending new messages | Reveal newest content with low-disruption update; clear per-card New marker | P1 |
| MX-C10 | User swipes pager quickly across several cards | Settle exactly one selected key, skip accidental intermediate action dispatch | P0 |
| MX-C11 | User starts horizontal swipe but reverses direction | Return or settle based on threshold; never change stable key twice | P1 |
| MX-C12 | Pager has 1 item after many removals | Stay expanded on single card while user owns it; remove pager indicators without closing | P1 |
| MX-C13 | Pager has 50 active entries; 51st arrives | Apply bounded, documented eviction only to oldest non-selected eligible entry; never evict currently selected | P1 |
| MX-C14 | User collapses pager then reopens shortly | Restore selected key if still valid in same session; otherwise newest-first | P1 |
| MX-C15 | User reopens after many hours/new session | Start at newest; no stale pagination cursor | P1 |
| MX-C16 | Group summary and individual Android notifications both active | Do not count summary plus children twice; preserve genuine distinct messages | P0 |
| MX-C17 | App updates notification ranking or ordering while user reads | Store selection by stable key; visual order can update without jumping current card | P0 |
| MX-C18 | User explicitly taps Open on a card | Dispatch only valid source contentIntent; collapse/restore per result, not on mere card background tap | P0 |

### D — Animated Mini-Islands emerging UNDER expanded Main (30)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-D01 | WhatsApp A user-expanded → Telegram B posted | **Keep A as Main; B buds out below A**; selected key and scroll untouched | P0 |
| MX-D02 | A + child B → Instagram C posted | C appears immediately below A; B shifts downward smoothly | P0 |
| MX-D03 | A + B + C → Email D posted | D takes top child position, C/B shift; obey adaptive cap and `+N` | P0 |
| MX-D04 | Small phone with little free vertical space | Show only one safe child or badge; never cover essential Main or underlying controls | P0 |
| MX-D05 | Medium phone with sufficient space | Up to two child cards, newest immediately under Main | P1 |
| MX-D06 | Large phone with sufficient space | Up to three children, still subordinate to Main | P1 |
| MX-D07 | Three visible plus five waiting | Show meaningful `+5` overflow for pending child notices, not total pager count | P0 |
| MX-D08 | User taps B child while A is Main | B promotes/morphs into Main; A remains queued for pager | P0 |
| MX-D09 | User taps an older visible child while newer child above | Promote precisely the tapped key; no promotion of topmost by mistake | P0 |
| MX-D10 | User taps overflow `+N` | Explicitly enter new-arrivals pager context, keep previous selected key in navigation history | P1 |
| MX-D11 | Child B expires without touch | B visually merges into Main/compact representation; remains in canonical queue/shade | P0 |
| MX-D12 | Child B touched near timeout | Pause B's timer immediately, then resume with grace after release | P0 |
| MX-D13 | Child C arrives while B timer running | B timer continues independently; no blanket TTL restart | P0 |
| MX-D14 | Child B expires during A→C promotion animation | Ignore stale end callback if generation changed; never remove or re-promote phantom B | P0 |
| MX-D15 | Source app cancels child B during entry | Cancel child animation/touch target and queue item; do not flash stale B | P0 |
| MX-D16 | Source app updates child B body | Update that same child identity in place without resetting its age for cosmetic updates | P1 |
| MX-D17 | Two posts from same Android notification key in burst | One child with latest safe content; no duplicate chip or count | P0 |
| MX-D18 | Two distinct conversations from same app arrive | Two canonical keys; individual children if source identifies them separately | P1 |
| MX-D19 | Child is on screen → user swipes main pager horizontally | Main pager changes only by deliberate main gesture; children remain independent | P0 |
| MX-D20 | User begins touch on moving child during reflow | Lock hit-target to key at pointer-down; never select child occupying final coordinate | P0 |
| MX-D21 | User drags from child into Main | Cancel/promote according to clear threshold; never trigger both pager and child action | P0 |
| MX-D22 | User manually collapses Main with 2 children visible | Children gracefully retire with compact transition; queue survives intact | P0 |
| MX-D23 | Main auto-transient preview reaches TTL with children | Collapse together into appropriate compact presence, child queue items retained | P1 |
| MX-D24 | Main selected key source-removed while children exist | Select next/previous main key or activity; keep surviving child keys, remeasure stack | P0 |
| MX-D25 | Child B promoted while reply draft exists in A | Protect draft; block unsafe focus transfer or explicitly preserve/recover draft before promotion | P0 |
| MX-D26 | Child B receives important update after already merging | Update queue; new child only for a new meaningful event eligible under suppression/rate policy | P1 |
| MX-D27 | New child arrives while keyboard occupies lower half | Preserve editor and keyboard; shrink visible stack or defer visual children, count safely | P0 |
| MX-D28 | Twenty-five unique notifications arrive within seconds | Queue/dedupe all eligible; animate bounded newest subset and `+N`; avoid layout thrash | P1 |
| MX-D29 | A notification arrives while user has pinned expanded media | Keep media controls as Main; display new alert underneath in child form | P0 |
| MX-D30 | Reduced motion/TalkBack focus active on child | Preserve semantics/order and tap-to-promote; use short fade or quiet update, pause focused child's TTL | P0 |

### E — Taps, swipes, mistaken touches and motor behavior (16)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-E01 | Expanded notification → upward swipe | Collapse visual to compact; do not delete Android or Island queue item | P0 |
| MX-E02 | Expanded Main → safe outside tap | Collapse without consuming unrelated app tap **only if device-proven**; otherwise provide explicit close/Back | P0 |
| MX-E03 | User presses Back while expanded | Close nearest owned transient/editor layer first, then Main, without OS notification cancellation | P0 |
| MX-E04 | User presses Back while inline reply keyboard open | Hide keyboard first with draft preserved; second Back may collapse | P0 |
| MX-E05 | Diagonal drag starts in pager | Claim one axis after touch slop; cannot page and collapse on same gesture | P0 |
| MX-E06 | Horizontal swipe starts on a real horizontal slider/media scrubber | Slider owns gesture; do not change pager | P0 |
| MX-E07 | Swipe up starts inside scrollable long message body | Scroll content until boundary; explicit collapse gesture only in appropriate parent region | P1 |
| MX-E08 | Second tap lands while compact morphs into expanded action row | Bind to original pointer-down target/generation; cannot trigger newly placed `×`/End Call | P0 |
| MX-E09 | User presses and holds child B | Preserve child / pause TTL; optional context menu only if useful, no fake actions | P1 |
| MX-E10 | User starts action tap but notification disappears before pointer-up | Cancel action and show unobtrusive expired/unavailable feedback | P0 |
| MX-E11 | User performs two-finger touch during morph | Do not dispatch duplicate actions, cancel ambiguous gesture safely | P1 |
| MX-E12 | Tiny compact icon looks like button but has no action | Do not make misleading independent hitbox; accessible entire pill as primary action | P1 |
| MX-E13 | User tries compact upward swipe | Safe no-op/subtle feedback, never dismiss all | P0 |
| MX-E14 | User swipes down from status bar over Island | Do not hijack system notification shade gesture; disable competing gesture where OEM collision exists | P0 |
| MX-E15 | One-handed user taps near rounded edge | Generous but bounded target; no invisible region over unrelated app controls | P1 |
| MX-E16 | Touch moves outside overlay after child press | Correct cancel/release behavior; expiry resumes; no phantom promotion or tap-through | P0 |

### F — Notification content, actions and inline reply (16)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-F01 | Notification includes real `RemoteInput` reply | Show Reply; open proper composer; submit once through source PendingIntent | P0 |
| MX-F02 | Notification has no reply capability | Do not fabricate Reply; offer Open only if source contentIntent exists | P0 |
| MX-F03 | User types multiline reply; new messages arrive | Keep editor focus and cursor; quiet new child/badge if spatially safe | P0 |
| MX-F04 | User taps Send twice rapidly | One semantic send execution, feedback pending/result; no duplicate dispatch | P0 |
| MX-F05 | Reply PendingIntent canceled while typing | Keep draft long enough to copy/recover locally; show error, do not say Sent | P0 |
| MX-F06 | User dismisses reply editor with unfinished draft | Confirm only when valuable; keep short-lived unlocked in-memory draft, never send automatically | P1 |
| MX-F07 | Source removes notification while composing | Disable Send, show source gone; give safe local copy if text is still present, then clean secret memory | P0 |
| MX-F08 | User taps source-backed Mark as read | Dispatch actual source action once; only show success if acknowledged/observable | P0 |
| MX-F09 | Notification includes image/large media thumbnail | Stable aspect/crop and loading skeleton; image must not resize Main unexpectedly on async completion | P1 |
| MX-F10 | Notification contains links and action buttons | Make targets distinct with meaningful labels; arbitrary body tap never automatically opens links | P1 |
| MX-F11 | Source offers three or more actions | Surface max two high-value real actions with real overflow; preserve availability of others | P1 |
| MX-F12 | Source action requires unlock/authentication | Defer to Android security flow; never bypass or draw fake successful state | P0 |
| MX-F13 | User taps destructive source action | Make semantics explicit; if irreversible, confirm where appropriate; do not confuse with Island-only `×` | P0 |
| MX-F14 | Action fails due to app removal, revoked PendingIntent or stale key | Show brief failure and leave recoverable Main state; do not silently consume item | P0 |
| MX-F15 | Message contains mixed languages, emoji, RTL numbers or line breaks | Preserve meaningful readable text without invalid glyphs/RTL mirroring of numeric values | P1 |
| MX-F16 | A text message says “OTP”, bank balance or confidential content | Apply conservative privacy presentation; do not echo sensitive body in animation thumbnail/debug traces | P0 |

### G — Calls, music, navigation, timers, system statuses and competing activities (22)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-G01 | User reads pager → verified ringing call arrives | Call may preempt Main; suspend selected key and children; preserve restore context | P0 |
| MX-G02 | Caller declines/ends quick call and device remains unlocked | Restore prior user-owned page if key still active and restoration safe; else compact | P1 |
| MX-G03 | Incoming call has no supported answer/decline PendingIntent/role | Show truthful status/OS route only; no decorative fake answer buttons | P0 |
| MX-G04 | User swipes call presentation upward | Minimize Island visual only; never decline/terminate call | P0 |
| MX-G05 | Second caller/waiting call while first active | Follow source/Telecom truth; never invent conference capability or merge OS calls | P0 |
| MX-G06 | Call connects as user is replying | Suspend edit without sending; safely resume draft if still relevant | P0 |
| MX-G07 | Media compact playing → normal message arrives | Temporary preview if allowed, then restore media compact plus notification indication | P1 |
| MX-G08 | User-expanded media controls → message arrives | Keep music Main; produce mini below, no media pause | P0 |
| MX-G09 | Headset pause/play pressed while a child animates | Update media state without repositioning unrelated child or losing Main owner | P1 |
| MX-G10 | Media session disappears while user expands music | Transition to next valid domain/compact; never leave ghost play/pause controls | P0 |
| MX-G11 | Two independent ongoing activities (music + navigation) | Select contextually relevant primary and truthful compact companion; no fabricated empty bubble | P1 |
| MX-G12 | Navigation next turn imminent while ordinary preview shown | Promote reliable next-turn instruction within bounded context; ordinary message remains queued | P1 |
| MX-G13 | User is actively typing when navigation update arrives | Do not erase draft/IME; show safe compact urgency indicator or defer until focus is released | P0 |
| MX-G14 | Navigation ETA changes by seconds | Update status in place, not a new urgent banner each time | P1 |
| MX-G15 | Timer is close to ending and media controls are open | Preserve primary ownership until genuine timer completion, then bounded urgent alert | P1 |
| MX-G16 | Timer/alarm actually completes | High-salience but truthful event; no auto-stop and no fake system alarm action | P0 |
| MX-G17 | Actual recording/screen recording ongoing | Persistent trustworthy indicator when available; collapsing Island must not stop recording | P0 |
| MX-G18 | User changes volume five times in quick succession | One coalesced status HUD with latest value; never five queued alerts | P1 |
| MX-G19 | Bluetooth connects/disconnects repeatedly | Deduplicate short status changes; no repeated popup storm | P1 |
| MX-G20 | Phone starts charging/low battery while user reads Main | Brief compact status or subtle companion, not takeover of Main | P1 |
| MX-G21 | Critical OS permission/call/emergency surface appears | Yield/retreat and avoid unsafe overlay of OS-critical UI | P0 |
| MX-G22 | Delivery update while user-expanded navigation is active | Ordinary progress stays child/queue; verified urgent arrival milestone may receive bounded prominence | P1 |

### H — Privacy, security, policy and consent (16)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-H01 | Screen locks while private Main is open | Redact/hide body immediately; close unsafe actions and sensitive drafts | P0 |
| MX-H02 | User unlocks after lock-screen redaction | Reconcile active source keys, restore only safe context; no stale secret flash | P0 |
| MX-H03 | OTP/bank message arrives while locked | Generic app/category indicator or no preview, not OTP digits or amount | P0 |
| MX-H04 | Work-profile notification arrives on personal side | Respect profile identity and lock state; never merge profile content in another user's queue | P0 |
| MX-H05 | Work profile is paused/locked mid-preview | Remove/redact visible work content immediately; preserve allowed personal queue | P0 |
| MX-H06 | Screen sharing/recording is known and sensitive preview is active | Redact per policy/capability; avoid exposing body; never pretend detection is universal | P0 |
| MX-H07 | User enters authentication/payment app | Use conservative overlay policy when reliable signals/OS window rules require it; do not fake secure-window detection | P0 |
| MX-H08 | Notification-listener permission revoked while Main open | Stop using stale content, clear ephemeral data, guide to reconnect in own UI | P0 |
| MX-H09 | Overlay permission revoked while active | Tear down overlays safely; leave no invisible interception window or retry loop | P0 |
| MX-H10 | User enables DND/Focus while many mini children active | Respect suppression going forward; merge/minimize low-priority children without queue destruction | P0 |
| MX-H11 | App-specific Island mute rule enabled | Keep OS notification untouched and honor Island-only filter; don't claim it was read | P1 |
| MX-H12 | User selects optional × “also clear Android shade” | Confirm semantics once in settings; execute only if clearable/permitted, never for ongoing unsafe notification | P0 |
| MX-H13 | OS source notification is non-clearable | `×` defaults Island-only, OS cancellation affordance disabled/accurately explained | P0 |
| MX-H14 | User switches Android user or managed profile | Flush old profile's transient state/selection/drafts before showing new profile data | P0 |
| MX-H15 | Developer opens debug event trace | Show hashed key/event/state/reason, not message content/OTP/reply text | P0 |
| MX-H16 | Unknown source classification might be urgent or private | Prefer truthful conservative behavior and user-configurable override to speculative AI-like priority certainty | P0 |

### I — Layout, one-handed use, accessibility and visual consistency (16)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-I01 | 320dp-wide Android phone shows long contact name | Measure real content, ellipsize only secondary text, maintain useful actions and margins | P0 |
| MX-I02 | Large phone with wide cutout | Anchor Main to measured cutout/insets; maximize safe width without generic fixed-pixel positioning | P0 |
| MX-I03 | Left/right offset punch-hole or unusual camera hardware | Device-calibrated safe bounds; do not place live controls over cutout | P0 |
| MX-I04 | Device rotates while Main + children visible | Recalculate geometry, preserve selected key, suppress unsafe animation/touch ghosting | P0 |
| MX-I05 | Foldable moves between inner/outer display | Recompose responsive stack count and width; preserve identity/queue | P1 |
| MX-I06 | Keyboard opens when 3 children visible | Protect editor; use one/no visible child and +N where safe; no keyboard overlap | P0 |
| MX-I07 | User increases font scale to 1.5x | Expand measured surfaces within bounds, wrap readable text, preserve action labels | P0 |
| MX-I08 | Font scale 2x, short viewport | Prioritize message identity and one safe action; offer Open to see rest, never clip critical controls | P0 |
| MX-I09 | TalkBack enabled and user navigates pager | Offer explicit Next/Previous accessibility actions and announce position/total without exposing private text | P0 |
| MX-I10 | TalkBack focuses a mini child | Pause its visual TTL while focused; label source and action “Open new notification” | P0 |
| MX-I11 | Touch exploration traverses Main and children | Main first, then newest child to oldest, then overflow; predictable semantic order | P1 |
| MX-I12 | Reduce Motion enabled | Remove long spring travel/budding while retaining clear state changes and semantic announcements | P0 |
| MX-I13 | RTL layout (Gujarati/Arabic/Hebrew mix) | Mirror layout/navigation affordances where semantic; preserve phone numbers/timestamps and direction-critical icons | P1 |
| MX-I14 | Bright outdoor sunlight, black surface, low contrast text | High enough contrast, readable labels/metrics, no low-opacity primary text | P1 |
| MX-I15 | Motor impairment / shaky tap on small chip | At least practical 48dp effective action targets with safe separation; no overlapping hit areas | P0 |
| MX-I16 | User has vibration disabled / hearing impairment | Every event remains understandable visually and through accessibility semantics; haptics/audio never mandatory | P1 |

### J — Lifecycle, stability, rate control and touch-window reality (16)

| ID | Human situation → event | Recommended visible behavior | Priority |
|---|---|---|---|
| MX-J01 | Listener reconnects after process death | Reconcile active notifications by real keys; clear stale mini animations, pending effects and secret drafts | P0 |
| MX-J02 | System reposts 20 existing notifications at startup | Rebuild queue silently; no 20 “new” previews; distinguish sync from actual arrival | P0 |
| MX-J03 | Source removes key concurrently with user tapping its child | Event-serialize; prevent ghost promotion and invalid PendingIntent | P0 |
| MX-J04 | Window is resizing while child timeout fires | Generation/epoch guards prevent orphan touch areas and stale final placement | P0 |
| MX-J05 | Android overlay bounds include transparent margins | Test pass-through physically; never assume `FLAG_NOT_TOUCH_MODAL` makes interior transparent regions click-through | P0 |
| MX-J06 | Underlying app button is directly below mini-Island | Keep independently bounded touch regions; verify app receives taps outside actual Island controls | P0 |
| MX-J07 | Android 12+ untrusted-overlay touch protection blocks pass-through | Use verified topology/fallback, do not disable platform security to make demo pass | P0 |
| MX-J08 | 60/90/120Hz display or low-end 30/60Hz phone | Time-based animation, stable queue semantics, no frame-dependent timer drift | P1 |
| MX-J09 | Battery Saver restricts background work | Keep reducer deterministic; reduce decorative motion/work, preserve core queue semantics | P1 |
| MX-J10 | App/service restart occurs while user is replying | Never auto-send, persist no raw secret draft unnecessarily; re-enter safe compact after reconcile | P0 |
| MX-J11 | Artwork loading finishes after its notification removed | Ignore stale result by identity/generation; no reappearance | P0 |
| MX-J12 | Notification permission/access changes with Main expanded | Remove unsupported actions immediately; never leave phantom buttons | P0 |
| MX-J13 | Device receives 100 notifications overnight | Bound in-memory representation, show accurate eligible count policy, no animation backlog | P1 |
| MX-J14 | User quickly rotates, locks, unlocks and taps back | Deterministic safe state, no duplicate overlays or retained unsafe hitboxes | P0 |
| MX-J15 | Debug Playground scenario passes in preview only | Label logic/UI preview PASS, device overlay touch `UNVERIFIED` until instrumented device evidence | P0 |
| MX-J16 | OEM changes notification posting/update behavior | Adapter normalizes live keys and capabilities; missing signals degrade gracefully | P0 |

**Matrix total: 176 distinct `MX-*` scenarios** (A 12 + B 14 + C 18 + D 30 + E 16 + F 16 + G 22 + H 16 + I 16 + J 16). The original 90 archived acceptance cases are kept intact and remain additional targets; `MX-*` are not advertised as 176 passed tests.

## 16. PROACTIVE UX RECOMMENDATIONS — CHOICES MADE BY THE PRODUCT ARCHITECT

This table proposes real improvements beyond the November 7–8 defaults. **Status: recommended / awaiting implementation evidence, not a new owner vote.** If a choice harms field usability, adjust from observed test evidence without weakening UX-C01–C15.

| ID | Default recommendation | Human reasoning | Ship priority |
|---|---|---|---|
| NPD-01 **Reading protection** | Freeze current selected Main key and preserve its text scroll anchor during updates; indicate appended content rather than jerk text under reader's eyes. | People read at different speeds and may be copying, thinking, or distracted. | P0 |
| NPD-02 **New-arrival visibility** | A subtle `New` marker/count appears near Main's pager navigation while children exist; badge clears only after explicit view/promotion, not after timer expiry. | Timeouts are visual, not a claim the person read it. | P1 |
| NPD-03 **Temporary children, durable queue** | Independent child TTL and child visual cap; expired children remain reachable via pager. | Protect attention without losing data. | P0 |
| NPD-04 **Conversation coalescing** | Same stable key updates its existing child; if a reliable group represents one active thread, offer `3 new messages` within that child, while distinct keys remain distinct. | Busy group chats should not create a stack of identical bubbles. | P1 |
| NPD-05 **Quiet context** | Suppress unsolicited preview/child animation in DND, full-screen games, protected flows, and during intense typing when appropriate; retain eligible queue. | Respect work, play, accessibility, and safety. | P1 |
| NPD-06 **Meaningful haptics** | Light feedback only on deliberate pager settle, child promotion, or successful actionable control when enabled; never on every arriving mini. | Premium feel comes from feedback that confirms intention, not noise. | P2 |
| NPD-07 **Safe Mini overflow** | Overflow `+N` is a tappable, accessible entry to pending arrivals within the pager; it never creates a tall modal stack over the foreground app. | Large bursts remain understandable on small phones. | P1 |
| NPD-08 **Recoverable return** | Keep a short ephemeral `previousMainKey` when a child is promoted; user can page back naturally, without a second hidden back stack for the OS Back button. | Allows curiosity without losing place. | P1 |
| NPD-09 **Transparent dismissal semantics** | Default `×` means **remove from Island only** with accessible label; advanced OS-clear option has distinct explanation, clearability checks and failure feedback. | Avoid irreversible surprises and mistrust. | P0 |
| NPD-10 **Adaptive intensity** | Reduce animation density for 3+ arrivals in a short window, battery saver, or reduced motion; never use frame rate to determine state truth. | Rich animation should remain graceful under load. | P1 |
| NPD-11 **Real-content fidelity** | Notification cards inherit real source actions/capabilities and use family-appropriate layouts: chat, image, progress, delivery, call, music, navigation. | A single generic template makes the product feel cheap and creates fake affordances. | P0 |
| NPD-12 **Opt-in advanced personalization** | Basic settings: show/quiet notifications, privacy, motion, `×` mode. Advanced: app/category filters, preview/mini duration, max visible child, game mode. | Avoid asking ordinary users to design their own interaction system. | P2 |
| NPD-13 **One-touch truthfulness** | Touch target bound to pointer-down identity and generation; if state changes before up, cancel or finish *original* semantic action only. | Prevents dangerous double-tap leakage into newly appearing call/end/dismiss controls. | P0 |
| NPD-14 **Action recovery** | Source action success/failure is tracked separately from visual collapse; when unsupported, allow Open app rather than claim completion. | Users should trust what they see. | P0 |
| NPD-15 **Accessibility parity** | Every swipe-only feature also has an explicit TalkBack/keyboard access path; focused mini doesn't expire under the user. | Horizontal pager and ephemeral child are otherwise inaccessible. | P0 |
| NPD-16 **Device-safe windows** | Optimize visually for a black cutout-aligned main + children, but build minimal independently sized touchable bounds proven on actual Android/OEM versions. | A beautiful overlay that blocks an underlying app is a UX failure. | P0 |

### 16.1 Decisions deliberately NOT adopted

- **No automatic opening of another notification while the user reads Main**, including a “higher-ranked” ordinary message. A real system critical event follows the arbitration contract instead.
- **No “close all notifications” upward swipe** or implicit shade dismissal; it breaks muscle memory and conflicts with the owner's non-destructive model.
- **No forceful auto-collapse of an intentionally expanded Main.** Timers belong to passive previews and mini visual lifespan, not a person's reading time.
- **No generic permanent floating stack** while Main is compact. The mini stack exists to serve an expanded context and retires on deliberate collapse.
- **No always-on audio or strong haptic for every notification birth.** Context-sensitive quiet presentation is more premium.
- **No fake actions or universal Android call controls.** Support is source-, role-, permission- and OEM-dependent.
- **No full-screen transparent touchable overlay** merely for outside tap capture. Android touch policy can make this steal or block app input.
- **No “AI urgency” that guesses private message meaning** without trustworthy signals and clear user control. Do not label arbitrary text an emergency.
- **No first-launch request for every permission.** Progressive explanation and capability-specific consent; UX degrades clearly if not granted.

## 17. DETERMINISTIC BEHAVIOR ENGINE CONTRACT

The implementation must be predictable under any event order, not an expanding forest of `if` statements tied to individual screenshots.

| Single canonical model field | Meaning / invariant |
|---|---|
| `eligibleQueue: keyedItems` | Truthful source-backed notification records, keyed by Android identity + profile. One key once. Bound/count policy documented. |
| `selectedMain: DomainOrKey` | Exactly one focused domain or stable notification key, never a mutable pager index alone. |
| `presentationOwner` | `NONE`, `TRANSIENT`, `USER`, `REPLY`, `INTERRUPTED`; only owning event may auto-close its presentation. |
| `pagerCursor` | Selected stable key, relative neighbors, first-open policy, optional short-lived previous-main bookmark. |
| `childNotices` | Ordered ephemeral keyed references to eligible queue records; no cloned notification payload. Each has birth epoch, generation, TTL remaining, focus/touch pause. |
| `unseenArrivalKeys` | Eligible arrivals not yet explicitly viewed; not inferred unread OS state. Different from visible child count and queue count. |
| `interruptionContext` | Bounded prior owner/key/scroll state saved only for legitimate high-priority events; privacy invalidates restoration. |
| `capabilities` | Source PendingIntent, RemoteInput, media/Telecom, clearability, profile permissions, overlay window ability; missing means action hidden/disabled. |
| `environment` | Display geometry, lock/privacy state, font/RTL/accessibility, IME, DND, battery saver, current safe overlay constraints. |
| `generation` | Monotonic event epoch per window/card/child/action, preventing stale async completion or animation callbacks. |

Reducer effects should be pure decisions: `KeepMain`, `Preview`, `AppendOrUpdateChild`, `PromoteChild`, `SetPagerSelection`, `RemoveIslandOnly`, `RequestOsDismissIfAllowed`, `MergeChildVisual`, `SuspendForCall`, `RestoreIfSafe`, `Redact`, `DeferVisual`, and `CollapseWithoutDismiss`. Real actions belong to a separate validated effect executor. Render **exactly this state** in both Playground and production; mock data must never dispatch real external side effects.

### 17.1 Important event ordering examples

1. **New child → source remove → child tap in same frame:** `remove` invalidates key/generation; promotion is rejected; Main remains safe.
2. **Child tap → concurrent newer arrival:** tapped key becomes Main; new item appears below it; no automatic switch to newest.
3. **Manual collapse → child timeout callback:** collapse has already retired children; timeout is ignored, queue intact.
4. **Main notification update → async image loads after switch:** image can update that key's canonical record but may not mutate the now-selected Main surface.
5. **Privacy lock → pending delayed preview:** privacy invalidates the preview effect and content immediately, even if timer wants to expand.
6. **Real call interrupt → user deliberately opens another view after call:** explicit user action wins over stale restore request; never yank back to prior notification.

### 17.2 Counting rules, made explicit

| Count/badge | Count exactly | Do not count |
|---|---|---|
| Compact total | Active **Island-eligible** unique notification records | Removed/suppressed keys, redundant group summaries, status HUDs |
| Pager total | Same eligible queue (subject to documented bound) | Cloned mini surfaces or speculative unread messages |
| Mini overflow `+N` | Pending **child notices beyond those currently visible** | All queue entries or children already merged/retired |
| Subtle `New` count | New eligible keys/events since current user attention acknowledged them | Timestamp-only updates, untrusted read receipts, child visual expiry |
| Source app unread | Only display when actually provided/reliable by source | Any model estimate from Android notification count |

## 18. DESIGN QUALITY AND HUMAN RESEARCH CHECKS

### 18.1 Personas that must be evaluated

| Persona / attention mode | Test task | What “premium” means for them |
|---|---|---|
| Busy seller with 30 updates | Read one customer message while parcel, payment and chat notifications flood in | Current message never shifts; latest children are compact; no spam; backlog browsable |
| Parent receiving a call | Read notification, reply, answer a real call, return | Never lose the draft or call affordance; safe restoration without ghost UI |
| Student in a meeting | DND on, WhatsApp update, low battery | No flashing children for muted noise; no accidental embarrassment |
| Driver following live navigation | Turn approaching while music + group messages are active | Reliable turn cue, minimal reading/touch burden; no invented maps control |
| Delivery checker | Dismiss 70% progress; see “nearby” and “delivered” milestones | No spam at every percent; real milestones resurface once |
| TalkBack / reduced-motion user | Navigate pager, focus child, promote and return | Equal functionality without fast gestures or ephemeral loss |
| Small-hand or one-handed user | Open Main, tap mini, swipe away accidentally | Generous distinct hit targets; no accidental cancel/send/end |
| Budget Android phone owner | Notifications burst under battery saver, rotate, reopen | Fluid enough and deterministic; no stutter that changes meaning |
| Privacy-conscious user | Receive OTP on lock screen / screen share | No secret body leak; privacy isn't buried behind 20 settings |
| Heavy multitasker | Media controls open; several new notifications | Music remains usable and children appear under it, not over it |

### 18.2 Visual authority and polish gates

- The current owner-selected **`referenceapp` black-surface design** is the visual authority for cutout-aligned shape, compact/expanded dimension families, iconography, border geometry, spacing and actual motion. Earlier experimental red `Minimal` presentation is archival only, unless the current reference app explicitly uses that exact state.
- A Premium Main should look deliberately composed for content family: chat, image alert, real media transport, call, timer, delivery and navigation. Typography baseline, optical centers, content gravity and button alignment must be measured, not guessed.
- The signature visual test is **Main expanded + 1/2/3 children budding underneath + overflow** on small and large phones. Capture the enter, shift, promote and merge phases, not only settled screenshots.
- Full-screen foreground app stays interactive outside the verified Island windows. If visual fidelity and safe touch conflict, **safety wins**; choose a narrower/shorter surface or different event affordance.
- User-selected text should remain stationary when only counters, sibling notifications or art changes. Avoid shifting all controls because one number updates.
- Use semantic minimal color accents and restrained shadows. “Premium” here means clarity, continuity and confident motion—not constant neon glow or generic oversized glass cards.

## 19. ENGINEERING ACCEPTANCE AND EVIDENCE PLAN

### 19.1 Test suites, not a misleading single PASS number

| Suite | Required coverage | Evidence |
|---|---|---|
| Owner invariants | Every UX-C01–C15 outcome, plus independent child TTL and approved visual hierarchy | Deterministic Kotlin tests + production/playground event trace |
| Extended scenarios | Every MX-A..J row triaged as `PASS`, `FAIL`, `NOT IMPLEMENTED`, `BLOCKED` or `NOT RUN` | Tests mapped to IDs, actual results and open defects |
| Original acceptance | Archived A01–A40, U01–U18, C01–C12, P01–P20 retained without renumbering | Existing test matrix and reproducible commands |
| Visual motion | Main+child birth, shift, overflow, promotion, merge, 1x/0.5x motion, reduced-motion | Phone video and screenshot comparison with reference source |
| Overlay input | Actual underlying app tap-through, outside tap, IME, diagonal drag, moving target, Android 12+ touch security | On-device coordinates/video/logcat; OEM and Android version recorded |
| Reliability | 50 keys, grouped summary, same-key updates, process death, lock, source-removal race, rotation, permissions | Fuzz/property tests, state traces, memory and jank metrics |
| Accessibility | TalkBack focus order/announcements, 1x/1.5x/2x font, RTL, reduced-motion, target sizes | Device accessibility recordings and screenshot audits |
| Security/privacy | Lock-screen, OTP/finance, work profile, OS action capability, debug logs | Negative tests and no-leak assertions |

**Gate:** Do not call a Playground layout “implemented in production” or “verified on device.” The initial Gemini foundation task modeled policy outcomes but explicitly did not authorize claiming pager or Mini-Island rendering was completed. Inspect the **current** repository and the completed `TASK_02B_EXAMINER_CORRECTIONS` and `UX_C11_LAYERED_NOTIFICATION_ISLAND_RESEARCH` reports before deciding next work; their latest actual state has not been supplied in this revision.

### 19.2 Release-blocking failures (P0)

1. Incoming ordinary notifications ever replace a user-expanded selected Main or move its reading position unexpectedly.
2. A newly arrived notification fails to appear as a separate child **beneath** an eligible expanded Main when safe/allowed; or a child visual timeout deletes real queue/OS entries.
3. Tap-to-promote changes or dismisses the previous Main's source notification; child identity/count is duplicated.
4. Swipe-up, Back, outside tap, default `×`, or timer expiration cancels Android shade notifications without explicit user authority.
5. Second tap on morphing UI activates newly positioned `×`, Send, Accept, Decline or End Call.
6. A huge transparent overlay blocks underlying app taps or system shade on supported Android/OEM test devices.
7. Locked/secret/work-profile content leaks through child, Main, capture path, logs or async image.
8. Actual source action does not exist but a working-looking control is shown; or debug mock dispatches a real action.
9. Source removal, process restart, rotation or permission revoke leaves ghosts, stale click targets or invalid selected keys.
10. User reply or media/nav ownership is silently lost to an ordinary notification; unsent draft is sent/discarded unexpectedly.

### 19.3 Suggested execution order for the coding agent

1. **Reconcile reality.** Read real repository and latest Gemini reports; publish honest `Implemented / Partially implemented / Not implemented / Unverified` table for C01–C15 and the 176 MX scenarios. Preserve existing user code and reference-app visual assets.
2. **Stabilize state engine.** One pure reducer/queue, identity, owner modes, significance/suppression policy, generation and child timer model; production and Playground share it.
3. **Build horizontal pager and content actions.** Keep stable key, non-destructive ×, source-backed actions, update/remove behavior, reply safety.
4. **Build layered child compositor.** Actual windows/touch feasibility prototype, Main+child geometry, animated birth/shift/promotion/merge, adaptive count and overflow, reduced motion.
5. **Integrate concurrent domains.** Music, real calls, timers, navigation, delivery, recording, system HUDs and priority restoration with capability checks.
6. **Polish and validate.** Reference-app screenshot/video matching, real device tap-through, cutout families, accessibility, 50/100-event burst, low-end performance and security.
7. **Report with evidence.** For each phase, show changed files, build/test commands, results, device proofs, unresolved blockers and actual pass counts. Stop between phases for principal-architect review; do not claim future UI exists based on reducer events alone.

### 19.4 Android platform references (checked 22 November 2026)

- [Android `WindowManager.LayoutParams`](https://developer.android.com/reference/android/view/WindowManager.LayoutParams): overlay window type, bounds, touch flags and IME/system-window behavior.
- [Android 12 behavior changes — untrusted touches](https://developer.android.com/about/versions/12/behavior-changes-all): why a visually transparent overlay does not guarantee safe pass-through input.
- [Android `NotificationListenerService`](https://developer.android.com/reference/android/service/notification/NotificationListenerService): source-backed notification intake, ranking, listener lifecycle and cancellation capabilities.
- [Android `RemoteInput`](https://developer.android.com/reference/android/app/RemoteInput) and [`Notification.Action`](https://developer.android.com/reference/android/app/Notification.Action): real reply/action capability checks and dispatch.

These references constrain implementation. They do not establish that the current app has permission, supports a particular OEM, or can reliably execute any source-app action.

## 20. PRODUCT REVIEW DECISION RECORD — CURRENT RECOMMENDATION

**Keep as non-negotiable:** UX-C01–C15, original Main+children vision (C11–C15), non-destructive gestures, default Island-only `×`, newest-first horizontal pager, selected-page stability, source-backed real actions, user-owned expansion, privacy and reference-app visual fidelity.

**Adopt as recommended premium evolution:** Reading protection; separately counted unseen arrivals; child stack/overflow focus behavior; grouped update coalescing; safe action target identity; quiet-context adaptation; motion/haptic restraint; ergonomic accessibility; short-lived previous-Main bookmark; unambiguous failure feedback; device-proven minimal touch windows.

**Defer until evidence exists:** Universal “outside tap and still pass the same touch through” on every OEM; fake OS/system call controls; arbitrary AI urgency classification; guaranteed reliable capture/game detection; an exact imitation of unsupported proprietary iOS behavior; any claim that all 176 scenarios have passed on physical devices.

**Final vision:** The Island is a small, living attention system. **Main is what I chose. Children are what just arrived. Pager is what I can return to.** Every interaction should preserve that mental model.

## 21. NOVEMBER 22 SCREENSHOT DEFECT — WRONG RETURN DESTINATION

**Input evidence:** Three user-provided screenshots, in order: (1) normal/resting state with a small timer-icon main capsule and a distinct globe-icon companion bubble; (2) after tapping the first island, expanded timer controls with play/reset and the running time; (3) after tapping outside, a *different* wider timer countdown compact pill and no globe companion. The globe's actual source/meaning is **not verified by the screenshots**; engineering must identify it from the real activity/source data, not guess.

| Step | Screenshot state | User action | Observed destination | Product-approved expected destination |
|---|---|---|---|---|
| 1 | `REST-SPLIT`: timer symbol in main capsule + separate globe bubble | Tap timer Main | `EXP-TIMER`: play/reset/timer detail | **Correct** expansion of the chosen primary item |
| 2 | `EXP-TIMER` | Tap safely outside | `REST-TIMER-WIDE`: timer glyph + countdown, companion missing | **Restore `REST-SPLIT`** if both source activities are still eligible and no structural change occurred |
| 3 | `EXP-TIMER` | Swipe up / Back / explicit close | Not evidenced | Same original resting arrangement under equivalent conditions |
| 4 | `EXP-TIMER` | Actual source timer/companion changes | Not evidenced | Recompute *current valid* resting layout, with reason; never blindly resurrect ended activities |

**Diagnosis category:** `RESTORE_WRONG_VARIANT / LOST_COMPANION` is the visible symptom. Actual root cause (e.g. hardcoded `TimerCompact`, lost `returnState`, overwritten default, companion owner mismatch, or missing multi-activity projection) must be determined from source and an event trace. **Do not claim the code cause is confirmed from pictures.**

**New non-negotiable transition rule — RST-001:** A user-initiated temporary expansion must have a deterministic return contract. An outside tap, ordinary upward collapse, or top-level Back does **not** mean “pick any compact view for the expanded domain.” It means **end the expansion session and return to the current valid resting arrangement**, including primary/secondary bubble membership, layout family, compact density, source-backed icons, relative positions, and genuine active domains. Time/metrics update live; stale pixels are not frozen. This augments prior PD-010/PD-014 without changing non-destructive owner behavior.

**Crucial exception:** If the user paused/ended a timer, a companion source vanished, a phone call started, privacy changed, or another real high-priority activity altered the eligible set during expansion, the correct destination may differ from screenshot 1. It must be justified by a **typed event and deterministic resting-layout resolver**, not by whichever UI composable happened to be displayed last.

### 21.1 Which changes preserve the original resting *shape*?

| Change while expanded | On collapse, preserve original variant? | Explanation |
|---|---|---|
| Timer value ticks `07:52 → 07:51` | **Yes** | Content value changes, not the active source or resting presentation policy |
| Timer source merely updates artwork or notification timestamp | **Yes** | Cosmetic same-key update cannot silently replace two-bubble rest with one wide timer pill |
| User pauses/resumes the *same* timer | **Usually yes**, with updated play/pause status | Source remains eligible; if source explicitly changes family requirements, re-resolve with trace |
| Globe/companion source still active, user didn't touch it | **Yes** | Companion remains present and in its previous role |
| Globe/companion source ends or is revoked | **No** | Remove that bubble and resolve truthful timer-only rest; no ghost companion |
| Timer finishes/exits but globe continues | **No** | Resolve globe as remaining activity or next eligible domain |
| Timer and globe both end | **No** | Idle compact or notification compact, depending actual queue |
| User explicitly changes resting layout setting | **No** | Adopt the new explicit preference |
| Incoming ordinary notification while user-expanded timer | **Yes** | Show child beneath Main; afterward original activity arrangement plus appropriate notification indication, not hijack |
| Real incoming call while timer expanded | **Temporarily suspend** | Call arbitration; restore current resting arrangement when call is no longer priority and sources remain valid |
| Screen locks / privacy mode activates | **Safety overrides** | Redact/hide until safe; never replay private expansion on unlock automatically |
| Rotation/fold state changes | **Semantic family yes, geometry recalculated** | Source roles survive, but safe bounds and child count may change |

## 22. RESTING-STATE AND EXPANSION TAXONOMY

The user experiences a **presentation system** rather than isolated screenshots. Every visible frame belongs to one of the following *behavior families*. `REST-*` variants are selected from current source/capability/priority plus preferences; they are not names for fake platform notifications. `EXP-*` belongs to an explicit expansion session. `PEEK-*` is transient. `CHILD-*` is a temporary visual projection of a source-backed queue record. `SAFE-*` is environmental suppression.

| State ID | State family / examples | Key invariant |
|---|---|---|
| `REST-IDLE` | Black resting capsule, no eligible activity/notification | Single tap → Quick Controls |
| `REST-MINIMAL-ACTIVITY` | Small symbolic capsule for a single real activity | Preserve icon-only presentation if that is the chosen baseline; do not upgrade to wide compact on close |
| `REST-SPLIT` | Main capsule + separate companion bubble for **two genuine presentations** | Preserve both roles and spacing across expansion/close unless source set or preference changes |
| `REST-TIMER-WIDE` | Single wide timer/countdown compact | Valid when source/policy selected this variant; not the automatic return from all timer expansions |
| `REST-NOTIF-ONE` | One notification compact | Tap → one detailed notification |
| `REST-NOTIF-MANY` | Multi-notification compact/count | Tap → newest-first pager |
| `REST-MEDIA` | Playback compact with source-backed status | Tap → real media controls |
| `REST-CALL` | Active call compact, only when real source supports | Tap → supported call details/controls |
| `REST-NAV` | Active navigation compact | Tap → next-turn/activity detail if supported |
| `REST-RECORDING` | Recording/progress status compact | Persistent honest indicator, no fake stop action |
| `REST-MIXED` | True activity plus notification companion or multiple activities | Deterministic primary/secondary roles; not arbitrary last-rendered card |
| `EXP-QUICK` | User-expanded Quick Controls from idle | Close → valid resting arrangement (often idle) |
| `EXP-NOTIF` | One user-expanded notification | Close → valid rest; retain canonical item |
| `EXP-PAGER` | User-owned horizontal notification pager | Close → valid rest; preserve stable selected key for short session |
| `EXP-TIMER` | Timer controls/details | Close → *originating* resting variant when still structurally valid |
| `EXP-MEDIA` | Media controls with session actions | Close → media/mixed rest, not automatically generic compact |
| `EXP-CALL` | Real call actions/status | Close → current valid rest; never end call from collapse |
| `EXP-NAV` | Navigation activity details | Close → appropriate navigation/mixed rest |
| `EXP-LIVE` | Delivery, flight, sports or other supported live details | Close → source-valid rest, preserving companion if active |
| `EXP-REPLY` | Source-backed inline reply editor + keyboard | Exit draft/IME safely before or during session close |
| `PEEK-NOTIF` | Time-limited unsolicited ordinary preview | Timeout → current valid resting arrangement, no queue removal |
| `PEEK-STATUS` | Bounded volume/charging/ringer/Bluetooth status HUD | Timeout → same valid rest; not an unread page |
| `CHILD-STACK` | 1–3 actual new-arrival mini-islands **under** expanded Main | Never changes Main selection or forms a second canonical queue |
| `CHILD-OVERFLOW` | `+N` unseen pending children beyond visible safe stack | Tap → intentional arrival navigation; timeout never marks read |
| `INTERRUPT-CALL` | Genuine high-priority incoming call preemption | Suspend user context, safe restore after event if still valid |
| `INTERRUPT-URGENT` | Verified alarm/timer completion or turn-now safety event | Avoid covering OS-critical UX, preserve lower-priority content for return |
| `SAFE-REDACTED` | Locked, confidential, work-profile or capture-sensitive | No private body/action leak; restoration gated by current safety |
| `SAFE-HIDDEN` | Overlay unavailable/not permitted/unsafe full-screen surface | No invisible touch window; recover when allowed |

**Important distinction:** `REST-MINIMAL-ACTIVITY`, `REST-TIMER-WIDE`, and `REST-SPLIT` can all involve the **same timer source** but represent different resting layouts. They must never be collapsed into a single `isTimerActive` boolean. Equally, a genuine companion bubble is not a Mini-Island child; the companion represents a concurrent *ongoing* source whereas the child represents a new *arrival while expanded*.

### 22.1 Three kinds of change: interaction, source, and environment

| Change class | Examples | Default effect on resting arrangement |
|---|---|---|
| **Interaction-only** | Tap to expand, pager swipe, outside tap, tap a Mini-Island, visual timeout | Do **not** change selected resting layout family or source roles merely because expansion happened |
| **Data-only** | Timer tick, artist text change, ETA jitter, battery percent | Update values; preserve chosen resting geometry unless content genuinely cannot fit |
| **Structural source change** | Timer ended, new call begins, second genuine activity starts/ends, user Island-dismissal affects eligibility | Recompute resting primary/companion layout from live source truth |
| **Environment/safety** | Lock, IME, orientation, reduced motion, permission loss, secure OS UI | Recompute safe bounds/visibility; preserve semantic identity where possible, do not restore private content blindly |
| **Explicit user preference** | User picks minimalist vs informative compact, app filter, music preference | Recompute and persist user-chosen resting style, not an accidental mutation from closing expansion |

### 22.2 Return-target decision algorithm (normative)

1. **Before expansion**, record an immutable `RestingLayoutContract` (semantic primary/secondary source identities, compact family/variant, display density mode, anchors, order, user preference revision), plus `ExpansionOrigin` and current safety epoch. Do not store an image bitmap or freeze timer values.
2. On a **direct outside tap / upward collapse / top-level Back**, close the current expansion *session*; do not run `toCompact(expandedDomain)` as a global shortcut. Cancel only visual child projections and ephemeral timer callbacks.
3. **Reconcile live sources** and all typed source/permission/priority changes since opening. If the originating semantic arrangement remains valid, restore its **same presentation family and companion roles**, with *updated* content values and safe geometry.
4. If the source arrangement changed structurally, call the one canonical **resting-layout resolver** and present its current valid result. Produce a machine-readable reason (`SOURCE_ENDED`, `NEW_ACTIVITY_PRIORITY`, `COMPANION_REMOVED`, `USER_PREFERENCE`, `PRIVACY`, `PERMISSION`, etc.).
5. If no eligible activity remains, choose notification compact (one/many) or idle. If a real call is now highest priority, never animate a stale timer back on top of it.
6. Restore through a **single interruptible transition** with correct visual morph; no flash of a generic wider compact for one frame, no duplicate windows, and no shifted hitboxes.
7. Outside tap never **automatically sends replies, marks read, dismisses source notifications, cancels a timer or ends a call**. If platform-safe outside-tap detection is impossible on that device, provide a clearly accessible close alternative without stealing underlying app touches.

### 22.3 Real state transition versus pixels

The program must distinguish `visualState`, `logicalRestingLayout`, `expandedSession`, `selectedKey`, `sourceSet`, and `interactionOwner`. The surface can be mid-morph while the logical destination is already known; touch routing follows **stable semantic target identity**, never a stale on-screen rectangle or last animated frame. `Compact` is a category, not one universally correct destination.

## 23. FULL FROM-STATE → EVENT → TO-STATE MATRIX

The matrix below fills the gap exposed by the user's three screenshots. `→ REST(valid)` means restore the same resting presentation family/companion arrangement **if still structurally valid**, otherwise resolve a new truthful rest from current sources with a logged reason. `→ SAME` means the main selection/owner is protected while values may update. `P0` is a correctness/release gate; `P1` is premium standard UX. All transitions retain the existing UX-C01–C15 behaviors, the 176 `MX-*` scenarios, and the original 90 test targets. These are *target results, not tests already passed*.

### TR-A — Which island opens from each resting state? (18)

| ID | From | User input / event | To (exact target) | Priority |
|---|---|---|---|---|
| TR-A01 | `REST-IDLE` | Tap main capsule | `EXP-QUICK`; bookmark `REST-IDLE` origin | P0 |
| TR-A02 | `REST-MINIMAL-ACTIVITY` timer | Tap timer | `EXP-TIMER`; bookmark icon-only compact variant | P0 |
| TR-A03 | `REST-SPLIT` timer main + globe companion | Tap timer main | `EXP-TIMER`; bookmark **entire two-bubble** rest, not only timer | P0 |
| TR-A04 | `REST-SPLIT` timer main + globe companion | Tap globe companion | Expand source-backed companion details; bookmark same two-bubble rest | P0 |
| TR-A05 | `REST-TIMER-WIDE` | Tap timer | `EXP-TIMER`; bookmark **wide** timer rest | P0 |
| TR-A06 | `REST-NOTIF-ONE` | Tap main | `EXP-NOTIF` for that key, no app launch | P0 |
| TR-A07 | `REST-NOTIF-MANY` | Tap main | `EXP-PAGER` newest eligible first on fresh entry | P0 |
| TR-A08 | `REST-MEDIA` | Tap primary | `EXP-MEDIA` with real MediaSession controls | P0 |
| TR-A09 | `REST-CALL` | Tap source-backed active call | `EXP-CALL`, no synthetic accept/decline | P0 |
| TR-A10 | `REST-NAV` | Tap navigation | `EXP-NAV` with supported live guidance | P1 |
| TR-A11 | `REST-RECORDING` | Tap indicator | Recording detail only if genuinely supported; never fabricated Stop | P0 |
| TR-A12 | `REST-MIXED` music main + notification companion | Tap music main | `EXP-MEDIA`; preserve notification companion in return contract | P0 |
| TR-A13 | `REST-MIXED` music main + notification companion | Tap notification companion | `EXP-NOTIF` or pager; preserve music as original ongoing source | P0 |
| TR-A14 | `REST-SPLIT` any two active domains | Tap main/secondary in succession | Selected domain expands intentionally; no second simultaneous expanded Main | P1 |
| TR-A15 | Any resting arrangement | Long press Main | App customization/settings; return to prior rest unless setting changes | P1 |
| TR-A16 | Any resting arrangement | Fast double tap | One semantic expansion only; never activate controls appearing under second tap | P0 |
| TR-A17 | `PEEK-STATUS` over resting arrangement | Tap a genuine status action | Execute supported action or detail; save underlying resting layout | P1 |
| TR-A18 | Any rest with unsupported bubble action | Tap decorative icon within Main | Use whole semantic pill action or no-op; never claim unavailable control works | P0 |

### TR-B — Explicit close, outside tap, Back, upward collapse and restoration (28)

| ID | From | User input / event | To (exact target) | Priority |
|---|---|---|---|---|
| TR-B01 | `EXP-QUICK` opened from idle | Outside tap | `REST-IDLE` (unless new genuine source started) | P0 |
| TR-B02 | `EXP-TIMER` opened from screenshot `REST-SPLIT` | Outside tap | **Original two-bubble `REST-SPLIT`**, not `REST-TIMER-WIDE`, if both sources remain active | P0 |
| TR-B03 | `EXP-TIMER` opened from `REST-SPLIT` | Swipe up | Same valid `REST-SPLIT` with companion restored | P0 |
| TR-B04 | `EXP-TIMER` opened from `REST-SPLIT` | Top-level Back | Same valid `REST-SPLIT`; no source timer cancellation | P0 |
| TR-B05 | `EXP-TIMER` opened from `REST-MINIMAL-ACTIVITY` | Outside tap | Original **icon-only minimal** rest; live time continues privately | P0 |
| TR-B06 | `EXP-TIMER` opened from `REST-TIMER-WIDE` | Outside tap | Original wide timer compact with current time | P0 |
| TR-B07 | Companion expanded from `REST-SPLIT` | Outside tap | Both original bubbles restored with same main/companion roles | P0 |
| TR-B08 | `EXP-NOTIF` opened from single compact | Outside tap | `REST-NOTIF-ONE` if item still eligible; no OS dismissal | P0 |
| TR-B09 | `EXP-PAGER` opened from many compact | Outside tap | `REST-NOTIF-MANY` or latest structurally valid rest; queue intact | P0 |
| TR-B10 | `EXP-MEDIA` opened from media compact | Outside tap | Same source-valid `REST-MEDIA` variant, not arbitrary media card | P0 |
| TR-B11 | `EXP-MEDIA` opened from `REST-MIXED` | Outside tap | Restore **media+companion** arrangement if both still valid | P0 |
| TR-B12 | `EXP-NAV` opened from navigation compact | Outside tap | Return to original navigation rest family while route active | P0 |
| TR-B13 | `EXP-CALL` for active call | Swipe up or outside tap | Minimize supported visual to call rest; call remains active | P0 |
| TR-B14 | `EXP-LIVE` delivery/flight/score | Outside tap | Prior source-backed live resting family, not generic unread notification unless source stopped | P1 |
| TR-B15 | `EXP-NOTIF` or `EXP-PAGER` | Back at top level | Current valid rest; save short-term selected key without canceling source | P0 |
| TR-B16 | `EXP-REPLY`, keyboard visible | First Back | Close IME safely while preserving draft and editor context | P0 |
| TR-B17 | `EXP-REPLY`, IME already hidden | Second Back / safe close | Current valid rest; unsent draft preserved briefly only when unlocked/safe | P0 |
| TR-B18 | `EXP-PAGER` after child promotion | Outside tap | **Resting arrangement**, not previous expanded Main; old Main remains reachable in pager | P0 |
| TR-B19 | `PEEK-NOTIF` unsolicited preview | Preview timeout | Current valid resting arrangement, never auto-cancel item | P0 |
| TR-B20 | `PEEK-STATUS` charging/volume HUD | HUD timeout | Underlying rest/companions restored, not replaced by status compact | P1 |
| TR-B21 | Any `EXP-*` with 1–3 children | Manual outside close | Children merge/retire visually; source queue intact; `→ REST(valid)` | P0 |
| TR-B22 | Any expanded Main still morphing in | Immediate outside tap | Queue/cancel to one `→ REST(valid)` result; no intermediate wide compact flash | P0 |
| TR-B23 | Expanded Main, source now ended | Outside tap | **New valid rest** from remaining source set, not stale prior shape | P0 |
| TR-B24 | Expanded Main, new genuine companion started | Outside tap | New valid split/companion rest if policy selects it | P0 |
| TR-B25 | Expanded Main during orientation change | Outside tap | Semantic same rest family with recalculated safe geometry | P0 |
| TR-B26 | Expanded Main, privacy/lock now active | Outside tap | `SAFE-REDACTED`/hidden rest as required, never private old card | P0 |
| TR-B27 | Expanded Main while true ringing call owns priority | Outside tap | Yield to current call/system UI; do not resurrect older timer on top | P0 |
| TR-B28 | Expanded Main, OEM cannot safely pass through outside click | Explicit Close / Back / upward swipe | Same `→ REST(valid)` destination; do not create unsafe invisible touch-catching overlay | P0 |

### TR-C — Source changes while expanded: when must the resting base re-resolve? (24)

| ID | From | Source/event while expanded | To and return consequence | Priority |
|---|---|---|---|---|
| TR-C01 | `REST-SPLIT → EXP-TIMER` | Countdown ticks each second | `EXP-TIMER` updates number; later restore original split layout with current timer value where visible | P0 |
| TR-C02 | Same | Timer notification icon/timestamp repaint | Main stays; return variant unchanged; no new split membership | P0 |
| TR-C03 | Same | User pauses timer through actual action | Main shows paused status; return still split if same timer/companion sources eligible | P0 |
| TR-C04 | Same | User resumes timer | Main resumes live time; return still split if sources eligible | P1 |
| TR-C05 | Same | User resets timer to a new valid duration | Update timer content; preserve rest family unless source explicitly reclassifies activity | P1 |
| TR-C06 | Same | Timer finishes | Show truthful completion/urgent cue as allowed; return resolver removes completed source or selects its actual completion status | P0 |
| TR-C07 | Same | User deletes/stops timer permanently | Timer source removed; return companion-only/other rest, not ghost timer | P0 |
| TR-C08 | Same | Globe companion source ends | Keep timer Main while expanded; return timer-only rest chosen from current source policy | P0 |
| TR-C09 | Same | Timer ends but globe companion remains | Return globe as remaining eligible source, no timer-shaped fake rest | P0 |
| TR-C10 | Same | Both sources end | Resolve notifications or idle; do not return original split | P0 |
| TR-C11 | `REST-TIMER-WIDE → EXP-TIMER` | Second real activity begins | Expanded timer stays user-owned; on close resolve justified split/companion arrangement | P1 |
| TR-C12 | Any `EXP-*` | A new ordinary notification arrives | Main selection stays, child buds underneath; resting source roles not hijacked | P0 |
| TR-C13 | Any `EXP-*` | Same-key ordinary cosmetic update | Same Main/child identity; no new queue entry; rest variant unchanged | P0 |
| TR-C14 | `EXP-MEDIA` | Track title/artist/artwork advances in same active session | Media Main updates coherently; rest stays media family with truthful new content | P1 |
| TR-C15 | `EXP-MEDIA` | Session stops/removes source | Main controls disappear safely; return remaining true source/notification/idle | P0 |
| TR-C16 | `EXP-NAV` | Distance decreases to next maneuver | Update in place; no forced collapse or rest-family jump | P1 |
| TR-C17 | `EXP-NAV` | Route ends | Navigate to completion summary if supported; return next valid rest not stale navigation | P0 |
| TR-C18 | `EXP-CALL` | Call becomes connected/held/ended | Transition among actual supported call stages; return resolver reflects reality | P0 |
| TR-C19 | `EXP-LIVE` delivery | ETA jitters without real milestone | Update content in place, do not steal Main or create new child | P1 |
| TR-C20 | `EXP-LIVE` delivery | Arriving/Delivered/Failed milestone | Surface true meaningful state; return depends on live activity eligibility, not old screenshot | P1 |
| TR-C21 | Any `EXP-*` | User changes preferred compact density/visibility | Closing uses newly selected preference; history records preference-based change | P1 |
| TR-C22 | Any `EXP-*` | Source package/profile permission revoked | Clear unsafe controls/items and re-resolve truthful state; no orphan companion | P0 |
| TR-C23 | `EXP-PAGER` | Source removes selected key | Select next at same slot else previous, remain expanded; return current eligible rest | P0 |
| TR-C24 | Any `EXP-*` | Multiple same-frame source events (timer end, new message, companion stop) | Reduce in deterministic order, compute one final valid Main/rest projection; no intermediate ghost pill | P0 |

### TR-D — Child Mini-Islands, overflow, pager and focused-reading transitions (28)

| ID | From | Event | To and return consequence | Priority |
|---|---|---|---|---|
| TR-D01 | `EXP-NOTIF` with A selected | Telegram B arrives | Keep A; spawn B **beneath Main**; retain originating rest | P0 |
| TR-D02 | `EXP-PAGER` on page 5 | New WhatsApp C arrives | Stay page 5 with same scroll; C top child + New badge; no snap | P0 |
| TR-D03 | `EXP-TIMER` from `REST-SPLIT` | Message B arrives | Timer remains Main; B child below; outside → split rest plus notification indication as policy allows | P0 |
| TR-D04 | `EXP-MEDIA` from mixed music+notification rest | Message B arrives | Media stays Main; B child; outside → valid mixed/rest roles, no media pause | P0 |
| TR-D05 | Main + B child | New C arrives | C becomes top child; B shifts down, each independent TTL | P0 |
| TR-D06 | Main + 3 visible children | Fourth arrives on small screen | Use adaptive cap and `+N` overflow; do not overlap main/keyboard | P0 |
| TR-D07 | Main + 10 pending mini arrivals | More items burst | Coalesce animation; canonical queue updates; stable Main and truthful count | P1 |
| TR-D08 | Main A + child B | Tap B | B becomes Main; A retained in pager; expansion origin/rest contract remains session-level | P0 |
| TR-D09 | Main A + children B/C | Tap older B | Promote **B**, not topmost C; C remains queued/child if still valid | P0 |
| TR-D10 | Main A + child B | B visually expires | Merge B only; A stays selected; B remains queue/shade | P0 |
| TR-D11 | Main A + child B | Touch B near TTL | Pause B timer at contact; release grace; no expire-under-finger | P0 |
| TR-D12 | Main A + children B/C | C arrives while B TTL running | B clock unaffected; C independently timed | P0 |
| TR-D13 | Main A + child B | Source removes B | B visual/touch removed; queue B removed; Main A untouched | P0 |
| TR-D14 | Main A + child B | Source updates same B key | Update B in place, no duplicate child/count, no cosmetic TTL reset | P0 |
| TR-D15 | Main A + child B | New separate conversation in same app | Show distinct keyed child if eligible; never incorrectly collapse two keys into one | P1 |
| TR-D16 | Main A + child B | Two actual new messages within same key | Coalesce/update one child with reliable message indicator, not duplicate bubbles | P1 |
| TR-D17 | Main A + child B | Tap `+N` | Intentional navigation into unseen arrivals/pager; previous selected A stays in queue | P1 |
| TR-D18 | Main A + B promoted Main | User swipes pager backward | Navigate eligible pager keys naturally, can return to A; no phantom hidden Back stack | P1 |
| TR-D19 | Main A + B promoted Main | Outside tap | Close expanded session to original valid resting arrangement, not automatic A Expanded | P0 |
| TR-D20 | User reading A at mid-scroll | Same A key gets appended text | Preserve scroll anchor; unobtrusive New content affordance; no paragraph jump | P0 |
| TR-D21 | User reading A at bottom | Same A key gets verified new message | Reveal content without resetting selected key; no child duplicate for same main key | P1 |
| TR-D22 | Pager A selected | Source removes A while B child exists | Next/previous selection; retain valid B child; no empty flash | P0 |
| TR-D23 | Pager count 2 → 1 | Source removes nonselected item | Keep remaining selected user-expanded card; hide pager count/chrome cleanly | P1 |
| TR-D24 | Pager count 1 → 0 | Final item removed | Restore ongoing rest if any, else idle compact; never ghost pager | P0 |
| TR-D25 | Main + children | User swipes Main horizontally | Only pager selection changes; children retain own identities/positions | P0 |
| TR-D26 | Main + children | User swipes upward to collapse | Entire expansion session retires; queue and real companion survive | P0 |
| TR-D27 | Main + children | Real source selected for child becomes privacy-sensitive | Redact that child immediately; prevent old body from flashing during merge/promotion | P0 |
| TR-D28 | Main + children, TalkBack focus on C | C's TTL arrives | Defer visual expiry while focused; accessible explicit promotion remains possible | P0 |

### TR-E — Concurrent domains, system priority, interrupts and return after interruption (22)

| ID | From | Trigger | To and restoration policy | Priority |
|---|---|---|---|---|
| TR-E01 | `REST-MEDIA` | User starts real timer | Resolver chooses media-primary + timer companion or timer-primary from explicit priority/prefs; no arbitrary last-state selection | P1 |
| TR-E02 | `REST-SPLIT` timer + second source | Companion becomes highest legitimate priority | Rebase roles only on typed priority change; preserve both sources | P1 |
| TR-E03 | `EXP-TIMER` user-owned | Ordinary email arrives | Timer stays Main; email below as mini; rest unchanged unless source eligibility changes | P0 |
| TR-E04 | `EXP-MEDIA` user-owned | Ordinary chat arrives | Media stays Main; chat child; return media/mixed valid rest | P0 |
| TR-E05 | `EXP-PAGER` user-owned | Real incoming phone call | `INTERRUPT-CALL`; suspend selected key/scroll; no notification deletion | P0 |
| TR-E06 | `EXP-TIMER` from split | Real incoming phone call | Call/OS interface legitimately preempts; timer and companion still tracked for safe return | P0 |
| TR-E07 | `EXP-REPLY` with draft | Real call rings | Protect draft, avoid Send, show permitted call UI without keyboard hijack leakage | P0 |
| TR-E08 | `INTERRUPT-CALL` | User declines short call | Restore prior user-owned expanded context when still relevant/unlocked and no newer explicit user choice | P1 |
| TR-E09 | `INTERRUPT-CALL` | User answers and talks for minutes | Preserve active call context; after end prefer safe current rest unless explicit prior focus is still relevant | P1 |
| TR-E10 | `INTERRUPT-CALL` | Original selected notification removed | On post-call return use next valid key or rest; never resurrect stale card | P0 |
| TR-E11 | `INTERRUPT-CALL` | User deliberately opens different app/island | New explicit user choice cancels stale auto-restore of earlier Main | P0 |
| TR-E12 | `EXP-PAGER` | Real alarm/timer completion | Bounded urgent presentation, preserve pager owner/key for safe return | P1 |
| TR-E13 | `EXP-NAV` | Critical genuine next-turn event | Update navigation Main prominently, avoid ordinary takeover | P1 |
| TR-E14 | `EXP-REPLY` | Navigation turn-now occurs | Do not silently close editor; use safest supported urgent cue without covering OS navigation/IME | P0 |
| TR-E15 | Media playing + navigation active | Ordinary notification appears | Preserve most relevant active Main; new child if expanded, passive preview if eligible compact | P1 |
| TR-E16 | Ongoing call compact | Ordinary notification arrives | Do not cover critical call controls; bounded child or deferred cue, queue retained | P1 |
| TR-E17 | Expanded timer | User opens actual source app via supported control | Android source UI may take focus; Island transitions according to app/window safety; no forced generic compact first | P1 |
| TR-E18 | Active call ends while media continues | Source event | Re-resolve rest to media/mixed current activity; no stale call bubble | P0 |
| TR-E19 | Recording indicator + notification pager | User collapses pager | Return current rest with recording indicator intact; collapse must not stop recording | P0 |
| TR-E20 | Charging/volume HUD over split rest | HUD timeout | Exact currently valid split arrangement restored, no bubble loss | P1 |
| TR-E21 | `REST-MIXED` two sources | One source revoked/paused | Survivor becomes legitimate primary or companion per deterministic resolver; no ghost split | P0 |
| TR-E22 | Multiple events at once (call ends, timer finishes, message arrives) | One reducer transaction | Final priority/source-consistent rest or expanded owner with reason trace; no A→B→C flicker | P0 |

### TR-F — Gestures, hitboxes, animations, race conditions and “one tap means one thing” (22)

| ID | From | Trigger | To / safety invariant | Priority |
|---|---|---|---|---|
| TR-F01 | `REST-SPLIT` | User taps timer while globe companion is moving | Expand actual timer key bound at pointer-down; no globe misfire | P0 |
| TR-F02 | `REST-SPLIT` | User taps globe while main is expanding | Either safely queue companion intent or ignore with feedback; never fire hidden timer destructive control | P0 |
| TR-F03 | Any compact pill | Rapid second tap during expansion | One expansion only; second pointer cannot hit newly revealed `×`, reset, stop or send | P0 |
| TR-F04 | `EXP-TIMER` | Tap outside during size morph | One valid rest destination; no bounce through `REST-TIMER-WIDE` unless that was original | P0 |
| TR-F05 | `EXP-TIMER` | Upward swipe while child entering | Cancel/retire child motion and return same valid rest; queue intact | P0 |
| TR-F06 | `EXP-PAGER` | Horizontal pager drag + diagonal upward movement | Exactly one recognizer owns gesture after touch slop; cannot both page and collapse | P0 |
| TR-F07 | Scrollable expanded message | User vertically scrolls | Content scroll owns gesture; no accidental collapse until explicit parent gesture criterion | P1 |
| TR-F08 | `EXP-MEDIA` | User scrubs real progress slider horizontally | Slider action only, no pager navigation or close | P0 |
| TR-F09 | `CHILD-STACK` child B shifting downward | Touch begins over B | Touch remains on B's stable key regardless moving rectangle | P0 |
| TR-F10 | `CHILD-STACK` child B expires mid-press | Press keeps B valid for gesture duration; timeout only after release or safe cancellation | P0 |
| TR-F11 | Any expanded Main | OS Back arrives while touch in progress | Cancel/complete current gesture deterministically; no duplicate action | P0 |
| TR-F12 | Any expanded Main | Two-finger or stylus ambiguous gesture | Do not synthesize tap on unrelated control; preserve Main | P1 |
| TR-F13 | User taps `×` | Source key removed before up/dispatch | Reject stale action or handle idempotently; never remove new occupant of same position | P0 |
| TR-F14 | Main `×` Island-only action | User immediately taps same screen coordinate | Stable target generations prevent newly exposed End/Send/control being triggered | P0 |
| TR-F15 | Split rest | Repeated main/companion expand/collapse cycle 20 times | Return same topology every time if source unchanged; no cumulative size drift | P0 |
| TR-F16 | Expanded child promotion | User rotates halfway through morph | Preserve promoted key and session origin; recalc safe geometry without ghost duplicate | P0 |
| TR-F17 | Expanded Main | Safe outside click lands over foreground app button | Collapse without stealing app input where platform-proven; otherwise explicit close fallback, no fake pass-through claim | P0 |
| TR-F18 | Expanded Main | User swipes down from status bar | Yield to OS shade/gesture where needed, not a spurious island expansion | P0 |
| TR-F19 | Main + child | Source removal exactly as child motion completes | Stale animation callback ignored via per-key generation/epoch | P0 |
| TR-F20 | Expanded Main | Interruptible spring cancelled/restarted by source update | Logical destination remains single; no two layers become simultaneously touchable by accident | P0 |
| TR-F21 | `EXP-REPLY` | User taps child while text composing | Preserve draft and focused editor; defer or require deliberate context switch, never silently discard | P0 |
| TR-F22 | Any `EXP-*` | User executes real action and gets delayed result | Render pending/failure/success according to source response, not visual collapse mistaken for success | P0 |

### TR-G — Privacy, device geometry, accessibility, recovery and persistent correctness (22)

| ID | From | Trigger | To / safety invariant | Priority |
|---|---|---|---|---|
| TR-G01 | `REST-SPLIT` | Device locks | Safe-redacted/hidden resting arrangement; same source identities maintained only as permitted | P0 |
| TR-G02 | `EXP-TIMER` | Device locks mid-animation | End unsafe expansion immediately; secure state wins, no last-frame private leak | P0 |
| TR-G03 | `SAFE-REDACTED` | Device unlocks | Reconcile live source set, return current safe rest; never auto-reopen last private expanded card | P0 |
| TR-G04 | Main + child private message | Screen share/recording known active | Redact according to real detectable conditions/policy; do not promise universal detection | P0 |
| TR-G05 | Split with work-profile globe source | Work profile locks/pauses | Drop/redact affected companion; survivor rests alone, no cross-profile leak | P0 |
| TR-G06 | Any active Island | Notification listener disconnected | Degrade honestly, purge stale sensitive queue and transient children; no ghost old card | P0 |
| TR-G07 | Any active Island | Overlay permission revoked | Remove window safely; no invisible touch stealing or permission request loop | P0 |
| TR-G08 | Split rest on 320dp phone | User expands Main | Fit within actual cutout/safe width; on close restore split semantics in feasible geometry | P0 |
| TR-G09 | Expanded Main + 3 children | IME appears | Prioritize keyboard/editor; reduce/defer children without losing queue or changing rest origin | P0 |
| TR-G10 | Expanded Main | Font scale rises to 2x | Re-measure Main and controls, keep semantics; on close restore rest family with adapted geometry | P0 |
| TR-G11 | Expanded Main + children | Reduced Motion toggled | Replace travel with quiet semantic fades; preserve ordering/TTL safety | P0 |
| TR-G12 | Focused mini-child under TalkBack | Child TTL due | Pause focused child, accessible promote/navigation, no surprise disappearance | P0 |
| TR-G13 | Expanded pager in RTL | User pages / presses Back | Correct logical order/accessibility, proper rest; do not mirror numeric timer values incorrectly | P1 |
| TR-G14 | Split rest on foldable | Device folds/unfolds | Recompute visual bounds/count while preserving true source identities and role policy | P1 |
| TR-G15 | Any state | Android process killed and restarted | Reconcile canonical active records; establish fresh resting baseline, not stale expanded/session snapshot | P0 |
| TR-G16 | Reconnected listener | Existing 30 notifications replayed | Silent snapshot reconciliation; no 30 new children or auto-previews | P0 |
| TR-G17 | Any expanded state | 50+ queued items / memory pressure | Preserve selected key and active source truth; bounded queue/animations with documented eviction | P1 |
| TR-G18 | Full-screen game/video | Incoming ordinary item | Quiet according to user policy, keep queue; no interference with critical gameplay controls | P1 |
| TR-G19 | Expanded Main, Android 12+ overlay | Outside touches in transparent window margins | Must be proven to pass safely; if blocked, redesign bounds rather than disabling platform security | P0 |
| TR-G20 | Split with 2 separately touchable islands | User taps gap between bubbles | Treat as outside/background according to expanded session; never invent invisible third hitbox | P0 |
| TR-G21 | Any expanded state | Screen reader requests “collapse” action | Equivalent return contract to safe outside/Back, without requiring fast swipe | P0 |
| TR-G22 | Playground mock showing split→expand→outside | Test is green only in debug | Label policy/preview PASS, **device overlay behavior UNVERIFIED** until actual WindowManager/touch proof | P0 |

**Transition matrix total: 164 additional `TR-*` cases** (A 18 + B 28 + C 24 + D 28 + E 22 + F 22 + G 22). All target the same canonical behavior engine; the goal is not to implement 164 independent bespoke screen classes.

## 24. CANONICAL NAVIGATION AND RESTORATION CONTRACT

The renderer must no longer have a generic `minimizeExpandedCard()` destination. Its domain reducer should produce a typed `EndExpansionSession` event whose result is `RestoreRestingLayout` or `RebaseRestingLayout(reason)`. Any old `TimerExpanded → TimerCompact` hardcoding is only valid when `TimerCompact` was the previously chosen and still eligible resting family.

### 24.1 State-relationship map

```mermaid
flowchart TD
    R["Resting layout: one or split bubbles"]
    E["User-owned expanded Main"]
    M["Mini-islands below Main"]
    P["Transient preview / status HUD"]
    I["Valid urgent interruption"]
    S["Privacy / unavailable overlay"]
    R -->|"Tap primary or companion"| E
    R -->|"Eligible passive arrival"| P
    E -->|"Ordinary new arrival"| M
    M -->|"Tap child"| E
    M -->|"New arrivals"| M
    E -->|"Outside / Back / swipe up"| R
    M -->|"Outside / Back / swipe up"| R
    P -->|"Timeout"| R
    E -->|"Real urgent event"| I
    M -->|"Real urgent event"| I
    I -->|"Event resolves safely"| R
    E -->|"Lock / permission loss"| S
    R -->|"Lock / permission loss"| S
    S -->|"Safe reconcile"| R
```

The arrows returning to `R` mean **resolve/restored valid resting layout**, not a fixed generic capsule. For an urgent interruption, a prior user-owned expanded context may be resumed first only when still valid and safe (as in the existing call-restoration rule); this is a deliberate restoration subcase, not an unexplained state jump.

### 24.2 Semantic return contracts

| Contract | When selected | Return destination |
|---|---|---|
| `RETURN_TO_ORIGIN_REST` | Interaction-only expansion and same source-role structure | Original resting layout **variant**, current live values, all genuine companions |
| `REBASE_FOR_SOURCE_CHANGE` | Source starts/ends, eligibility/priority structurally changes | New deterministic `RestingLayout` with explicit reason |
| `REBASE_FOR_USER_PREFERENCE` | User explicitly changes compact style/filter/visibility | Rest chosen from new preference, preserve source truth |
| `REDACT_OR_HIDE` | Lock/secure/permission/OEM safety change | Safe visual/permission state, never stale private card |
| `SUSPEND_FOR_INTERRUPT` | Supported real call/urgent system event | Preserve prior context conditionally; current interrupt owns presentation |
| `END_TRANSIENT_PREVIEW` | Passive TTL expires | Return current resting layout; never mark read or remove source |
| `END_MINI_VISUAL` | One child TTL expires | Remove only child projection, retain queue and Main selection |
| `END_EXPANSION_SESSION` | Outside, top-level Back, explicit close, safe collapse gesture | Retire children/keyboard appropriately, then restore/rebase resting layout |

### 24.3 Minimum state data to persist during an expanded session

| Item | Required fields | Why |
|---|---|---|
| `RestingLayoutContract` | `primarySourceId`, `secondarySourceIds`, ordered roles, `restVariant`, `compactDensity`, `layoutMode`, user preference revision | Restore **split and minimal** variants, not merely domain type |
| `ExpansionSession` | `sessionId`, `originRestContract`, `expandedDomainId`, `selectedKey`, `owner`, `returnPolicy`, `openGeneration` | Know how current expansion started, and where it goes on close |
| `LiveSourceRegistry` | Current eligible timer/media/call/nav/recording/live status, notification keys, source lifecycle versions | Never return to an activity that has ended |
| `VisualStack` | Main owner/key, canonical child refs, per-child TTL/position/gesture generation | Separate children from ongoing companion bubble and preserve independent timers |
| `InteractionState` | Pointer-down target ID, gesture owner, IME/draft status, current viewport geometry | Prevent double-tap leakage, wrong child promotion and lost draft |
| `SafetyEpoch` | Lock/profile/permission/overlay capability/capture policy revision | Invalidate unsafe restoration and stale callbacks |
| `TransitionTrace` | From family/variant, event, chosen destination, reason code, source IDs hashed, result | Diagnose unexpected `Split → Expanded → Wide` transitions without logging private content |

**Implementation rule:** A collapsed layout is a derived presentation of **live facts plus explicit user preference**, with a remembered *presentation choice*. Do not persist stale rendered Compose state or use the currently expanded card family as the sole argument for compact selection. The app may cache the `originRestContract`, but the resolver must revalidate its source IDs and safety before rendering it.

### 24.4 Priority when multiple causes happen together

1. Security/lock/permission invalidation.
2. Actual source removal/termination, call role and critical OS state.
3. Explicit user action completed against a valid stable target.
4. Source content update and notification eligibility change.
5. Child TTL/preview TTL and decorative animation completion.

Within one reducer transaction, compute the **logical destination first**, commit a single coherent state, then animate. A delayed `onAnimationEnd` cannot overwrite newer source truth. Time progression from a running timer is a **data update**, not an excuse to reselect the resting layout variant.

## 25. FULL-TRANSITION VALIDATION STRATEGY

### 25.1 Screenshot defect acceptance (must pass first)

| Test | Steps | Required observed result |
|---|---|---|
| REST-01 | Start from user's screenshot 1 timer-small + globe split, tap first island, outside tap | Returns to same **two-bubble** resting arrangement; current timer data allowed to change |
| REST-02 | Same, but collapse by swipe up | Returns to original split; neither timer nor globe source canceled |
| REST-03 | Same, but top-level Back | Returns to original split; no intermediate wide timer flash |
| REST-04 | Same, expand/collapse 20 times | No shape drift, lost companion, unexpected variant switching or duplicate overlay |
| REST-05 | Same, tick timer for 30s while expanded | Return remains split, timer still correctly running |
| REST-06 | Same, explicitly pause timer | Correct status/controls on return, split survives while both source roles eligible |
| REST-07 | Same, globe source ends before close | Return truthful timer-only layout, *not* stale globe |
| REST-08 | Same, timer source ends before close | Return remaining valid globe/notification/idle arrangement, not ghost timer |
| REST-09 | Same, both sources end | Return notification compact if eligible; otherwise idle |
| REST-10 | Start from actual wide timer compact, expand, close | Return **wide timer compact** (not always the split screenshot) |
| REST-11 | Start from one-icon minimal timer, expand, close | Return **minimal icon-only** timer rest |
| REST-12 | Start split, expand companion instead of main, close | Both original bubbles preserved with correct source roles |
| REST-13 | Start split, expand timer, ordinary message arrives as child, close | Original valid split/rest roles plus honest notification cue; no default wide override |
| REST-14 | Start split, expand timer, valid incoming call, decline, close | Safe restored state per current source/call lifecycle; no stale source or lost companion |
| REST-15 | Start split, expand, lock/unlock while open | No private leak or automatic unsafe expansion; current valid rest after reconcile |
| REST-16 | Start split, expand, instantly outside-tap during morph | One smooth return to valid split; no generic timer variant flash |
| REST-17 | Start split, expand, rotate/fold, close | Same semantic source arrangement within new safe geometry |
| REST-18 | Start split, expand, remove overlay permission | Safe teardown, no invisible touch hitbox; restoring requires permission and reconciliation |
| REST-19 | Start split, expand, tap outside above real foreground-app button | Verify Android window input strategy; no blocked/duplicated underlying action where claimed |
| REST-20 | Start split, expand, child begins entering, collapse immediately | All visual children retire, canonical notifications survive, original rest valid |

### 25.2 Test generation instead of hand-testing every possible combination

Generate deterministic model-based tests from the cross-product of:

- **Rest origins:** idle, minimal, split, timer-wide, notification-one, notification-many, media, call, navigation, recording, mixed.
- **Expanded destinations:** Quick Controls, notification, pager, timer, media, call, navigation, live activity, reply.
- **Exit inputs:** outside tap, Back, swipe up, explicit close, preview timeout, child visual timeout, action completion.
- **Interleaved source events:** unchanged, timer tick, pause/resume, source start/stop, companion added/removed, key posted/updated/removed, real call, privacy change.
- **Visual conditions:** no child, 1/2/3 children, `+N`, keyboard, narrow/large screen, cutout offsets, reduced motion, TalkBack, 200% font, rotation.
- **Gesture conditions:** tap, rapid double, long press, diagonal drag, touch during morph, expired target under finger, pointer cancellation.

Property assertions for **every generated trace**:

1. No user-driven ordinary collapse changes canonical source/OS notification state.
2. If source-role set and rest preference are unchanged, closed expansion returns the same semantic `restVariant` and same primary/companion identities.
3. If a source ends, no next state displays its stale controls, title or bubble.
4. `selectedMainKey` never changes due solely to another ordinary arrival.
5. Every child references an eligible canonical queue key at most once, and child visual merge never deletes it.
6. At most one interaction target fires per pointer sequence, and the selected key equals the pointer-down semantic target unless gesture was canceled.
7. A source callback/timer/async image with an invalid generation cannot mutate a newer logical or visual state.
8. No state flashes sensitive content when privacy epoch becomes restrictive.
9. Every visible real action must be backed by a valid source capability at dispatch time.
10. Resting Main and genuine companion are still distinguishable from notification child projections after any interruption/restart.

### 25.3 Evidence required from Gemini or another implementation agent

- An **actual** state/transition inventory from the current code: every sealed state, reducer event, composition renderer, overlay window and routing function. Identify defaults that collapse a timer to the wider compact and any path that discards the companion, **with file/function/line evidence**.
- A from/to transition trace recorded while reproducing the three screenshot steps: `restContract`, `expandedSession`, live source IDs, observed output and chosen reason codes (hash source IDs, do not log private notification text).
- **Before/after device video or screenshots** of REST-01 through REST-20 on at least one real device, plus overlay tap-through proof for REST-19; never call a Playground pass a device pass.
- Table of `TR-A01` through `TR-G22` with `PASS`, `FAIL`, `NOT IMPLEMENTED`, `BLOCKED`, or `NOT RUN`; categorize by policy test, UI test, on-device motion/touch test. Show actual totals and evidence links.
- Regression results for **all 176 MX scenarios, UX-C01–C15, and original 90 acceptance tests**. A passing return-to-split fix must not break pager/mini-island focus or call/IME behavior.
- Reference-app comparisons for exact resting split width/spacing, expanded timer controls, true compact variants and animated return. Visual quality is reviewed separately from behavior correctness.

## 26. PRODUCT ARCHITECT DIRECTIVE AFTER THIS REVIEW

**Adopt `RST-001` and Sections 21–25 as an immediate P0 addition to the master UX specification.** The first implementation milestone should be a **Resting Layout Resolver + Expansion Return Contract** that fixes the three-screenshot transition generically for all domains. Implement a pure reducer and canonical companion source registry, share with Playground, and verify actual overlay bounds; do not patch the timer page with a one-off navigation hack.

The 164 `TR-*` transitions, 176 `MX-*` scenarios, and 90 original acceptance cases describe the **same coherent system**, not 430 unrelated screens. Use composition of axes and generated tests to cover combinations; implement a focused set of surface families with canonical data/identity and role-preserving transitions.

**Exact experience target:** The Island remembers *where I came from*, protects *what I am doing*, acknowledges *what just arrived underneath*, and returns to the *right living state* when I leave. The state seen after closing must be explainable from a visible user choice or real source/safety event—not accidental `if/else` ordering.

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
| Idle, 0 notifications/activities | **Quick Controls (UX-C01)** | Customization/settings | No special action | No destructive action | No-op | N/A |
| Compact 1 notification, no activities | **Expand card (UX-C02)** | Expand same card (redundant but intuitive) | One logical tap, safe no double dispatch | No deletion | No pager action | N/A |
| Compact >=2 notifications, no activities | **Open pager, newest first (UX-C03)** | Same pager | One logical tap | No deletion | Disabled until expanded | N/A |
| Compact Music/Call/Timer/Nav | Expand *that* activity's controls/details if supported | Expand/full details | No special action | Minimize only if safe, never end | Companion selected by its own target | N/A |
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

