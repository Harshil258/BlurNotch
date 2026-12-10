---
title: D-85 scenario QA matrix
summary: Device checklist for the D-85 interaction + concurrency contract - gestures, payload shapes, children + badge, burst, priority, reply, fullscreen, flood - driven by the debug notification poster.
tags: [qa, d-85, scenarios, gestures, notifications, debug-poster]
---
# D-85 scenario QA matrix

**TL;DR:** One row per D-85 rule. Post payloads with the debug-only poster ([DEBUG_NOTIFICATION_PAYLOAD](../04-workflows/DEBUG_NOTIFICATION_PAYLOAD.md#debug-poster-d-85)), record one screen video per row into `docs/03-parity-and-qa/evidence/d85/<ID>.mp4`, fill PASS/FAIL. A row is PASS only with a video or frame (golden rule 7). Contract: [DECISIONS D-85](../01-product/DECISIONS.md#d-85-scenario-playbook).

## Setup (once per run)

```bash
a() { adb -s emulator-5556 "$@"; }            # never the owner's phone
PKG=com.blur.notch.notificationbar
post() { a shell am broadcast -a com.blur.notch.DEBUG_POST -p $PKG "$@"; }
rec() { a shell screenrecord --time-limit "${2:-30}" /sdcard/d85_$1.mp4; }   # run in a second terminal
pullrec() { MSYS_NO_PATHCONV=1 a pull /sdcard/d85_$1.mp4 docs/03-parity-and-qa/evidence/d85/$1.mp4; }
```

1. Debug build installed, island on (Accessibility + Notification access), app launched once.
2. `a shell pm grant $PKG android.permission.POST_NOTIFICATIONS`
3. The listener must accept own-package posts tagged `d85:` in debug builds (payload owner, see the poster doc). Without it nothing reaches the island.
4. Clean state before each row: `post --es kind cancel_all`.
5. Payload rows: also pull `notifications.jsonl` ([DEBUG_NOTIFICATION_PAYLOAD](../04-workflows/DEBUG_NOTIFICATION_PAYLOAD.md) step 4) and keep it next to the video as `<ID>.jsonl`.

## Concurrency scenarios

| ID | Scenario | Steps | Expected | PASS/FAIL | Evidence |
|---|---|---|---|---|---|
| S01 | Expanded card + 5 posts -> children + badge | `post --es kind messaging`; long press the pill to expand; then `post --es kind bigtext --ei count 5` | Card stays put. Children emerge from its bottom edge through the neck, max 2 visible + "+N". Each child lives 5 s (paused while touched), retracts into the card and leaves a badge. Nothing lost. | | `evidence/d85/S01.mp4` |
| S02 | Message during a live activity -> child under compact | `a shell am start -a android.intent.action.SET_TIMER --ei android.intent.extra.alarm.LENGTH 300 --ez android.intent.extra.alarm.SKIP_UI true`; wait for the compact timer; `post --es kind messaging` | Timer pill keeps the island. Child widens to 313 (`wideAlertWidth`) after the neck detaches, then retracts and leaves an app-icon badge on the timer pill. Tap on the child opens the app. | | `evidence/d85/S02.mp4` |
| S03 | Message during a call -> child only for people | `post --es kind call_ongoing`; then `post --es kind messaging`; then `post --es kind low_importance`; then `post --es kind bigtext` | The messaging post spawns a child under the call pill. Low-importance and BigText (non-person) spawn no child; they join the badge count and show after the call ends (tap Hang up on the call notification). | | `evidence/d85/S03.mp4` |
| S04 | 8-post burst from 3 "apps" | `post --es kind burst --ei count 8` (3 channels within 5 s: Family group, Alex 1:1 - both update in place - and promos) | At most one expansion per ~6 s. Family and Alex update their existing preview/child in place ("Family · 3 new"), no re-expand. The rest become children / count. | | `evidence/d85/S04.mp4` |
| S05 | Timer + music + fake call -> priority | Start the S02 timer; `post --es kind media`; `post --es kind call_ongoing` | Main pill = call, detached circle = timer, music reachable by swiping inside the expanded card. `post --es kind cancel_all` ends the call and the media; timer morphs up to main. | | `evidence/d85/S05.mp4` |
| S06 | Reply open + posts | `post --es kind actions3`; expand; tap Reply; while the field is open `post --es kind messaging_group` and `post --es kind bigtext` | No children, no haptic while the field is open; only the badge count grows. After Send (or close) the children appear. Send reaches `DebugActionReceiver` (`a logcat -s D85Poster` shows `replyLength`). | | `evidence/d85/S06.mp4` |
| S07 | Fullscreen video + posts | Play any video fullscreen (e.g. `a push clip.mp4 /sdcard/Movies/` then open it in Photos/Files and go fullscreen); `post --es kind bigtext --ei count 4`; `post --es kind call_incoming`; dismiss the call; exit fullscreen | Island hidden while fullscreen. The incoming call breaks through. On exit one child "N new while you were watching". | | `evidence/d85/S07.mp4` |
| S08 | Low-importance flood | `post --es kind flood` (50 LOW posts over ~11 s) | No preview, no expansion; count only. No jank (`a shell dumpsys gfxinfo $PKG`). Posts past the platform's 50-per-app cap are dropped by Android, not by us. | | `evidence/d85/S08.mp4` |
| S09 | ONLY_ALERT_ONCE progress | `post --es kind progress` (0-100 % every 500 ms) | One appearance, no re-pop on each update; finish shows one 2 s "Done" milestone. | | `evidence/d85/S09.mp4` |
| S10 | Same conversation update in place | `post --es kind messaging --ei count 1`; 2 s later `post --es kind messaging --ei count 3` | Second post updates the same preview/child silently (same key), no second expansion. | | `evidence/d85/S10.mp4` |
| S11 | Source removed while reading | `post --es kind bigtext`; expand; `post --es kind cancel_all` | Card fades to "Cleared" and stays until collapse. | | `evidence/d85/S11.mp4` |
| S12 | Incoming call while replying | `post --es kind actions3`; expand; tap Reply; type text; `post --es kind call_incoming`; tap Decline | Call takes over; after Decline the reply card returns with the draft kept. | | `evidence/d85/S12.mp4` |
| S13 | Locked privacy | Emulator only: `a shell locksettings set-pin 1111`; lock (`a shell input keyevent KEYCODE_SLEEP`, then `KEYCODE_WAKEUP`); `post --es kind messaging`; `post --es kind secret`; `post --es kind private_public_version`. Afterwards `a shell locksettings clear --old 1111` | Messaging -> redacted (app icon + "New message"). SECRET -> nothing at all. Private -> public version "Messages / New message". | | `evidence/d85/S13.mp4` |
| S14 | DND filter | `a shell cmd notification set_dnd priority`; `post --es kind bigtext`; then `a shell cmd notification set_dnd off` | Filtered post never previews. | | `evidence/d85/S14.mp4` |

## Gesture scenarios

| ID | Scenario | Steps | Expected | PASS/FAIL | Evidence |
|---|---|---|---|---|---|
| G01 | Idle tap | Clean state; tap the idle pill | The user's custom Gestures tap action (default Quick Controls). | | `evidence/d85/G01.mp4` |
| G02 | Idle long press | Long press the idle pill | Quick Controls (free users too; the premium-expiry island never appears on a gesture). | | `evidence/d85/G02.mp4` |
| G03 | Single notification tap | `post --es kind bigtext`; wait for the compact pill; tap | Opens the source app (here the Blur Notch app) and AUTO_CANCEL removes the item. No expansion, no ~300 ms delay. | | `evidence/d85/G03.mp4` |
| G04 | Stacked tap | `post --es kind bigtext --ei count 3`; wait for compact; tap | Opens the pager, newest first. Horizontal swipe pages. | | `evidence/d85/G04.mp4` |
| G05 | Long press / swipe down expand | One notification compact: long press; collapse; swipe down | Both expand the card in the island. | | `evidence/d85/G05.mp4` |
| G06 | Swipe up collapse / hide | Expanded card: swipe up. Then with Settings > Notifications swipe-to-dismiss ON repeat on a new post and check the shade | Swipe up hides the item from the island only; the shade keeps it. With the setting ON the shade copy is cleared too. | | `evidence/d85/G06.mp4` |
| G07 | Music / call / activity tap | `post --es kind media`: tap, then long press. `post --es kind call_ongoing`: tap, then long press | Tap opens the source app; long press expands the controls. | | `evidence/d85/G07.mp4` |
| G08 | HUD tap | Toggle ringer (`a shell input keyevent KEYCODE_VOLUME_DOWN` to vibrate); tap the HUD; tap the app below | HUD tap does nothing; it times out on its own; app touches never dismiss it. | | `evidence/d85/G08.mp4` |
| G09 | App below gets taps | With a compact notification pill showing, tap the status-bar area 40 dp left and right of the pill (e.g. a Settings toolbar button) | The app below receives the tap; the island does not react. | | `evidence/d85/G09.mp4` |
| G10 | 8 s auto-close | Expand a card; touch it; stop touching | Collapses 8 s after the last touch. Repeat with the reply field open and during S12's incoming call: no auto-close. | | `evidence/d85/G10.mp4` |
| G11 | Child gestures | During S01: tap a child; swipe a child up; swipe a child down | Tap swaps the card to it in place; swipe up hides it from the island; swipe down makes it the main card (old main becomes a child). | | `evidence/d85/G11.mp4` |

## Payload matrix

Post each with `post --es kind <kind>`, then pull the recorder JSONL. Expected = the island shows the right family and real data; nothing crashes.

| ID | Kind | Expected | PASS/FAIL | Evidence |
|---|---|---|---|---|
| P01 | `bigtext` | Notification preview; expanded body = big text | | `evidence/d85/P01.png` |
| P02 | `bigpicture` | Picture visible in the expanded card (default PRIVATE no longer blocks it) | | `evidence/d85/P02.png` |
| P03 | `inbox` | Title + lines; count 5 | | `evidence/d85/P03.png` |
| P04 | `messaging` | Sender Alice with her avatar (last message's `sender_person`, not the device user); Reply chip | | `evidence/d85/P04.png` |
| P05 | `messaging_group` | Group "Family", per-sender avatars, reply choices as chips | | `evidence/d85/P05.png` |
| P06 | `messaging_image` | Image message shown | | `evidence/d85/P06.png` |
| P07 | `media` | Music compact with art, title, artist; play/pause toggles the session | | `evidence/d85/P07.png` |
| P08 | `call_incoming` | Incoming call with Answer / Decline matched by PendingIntent identity (API 31+) | | `evidence/d85/P08.png` |
| P09 | `call_ongoing` | Ongoing call pill with a running timer from `when` | | `evidence/d85/P09.png` |
| P10 | `call_screening` | Screening call treated as a call, not a message | | `evidence/d85/P10.png` |
| P11 | `progress` | Download activity; see S09 | | `evidence/d85/P11.png` |
| P12 | `progress_indeterminate` | Indeterminate progress activity, no fake percent | | `evidence/d85/P12.png` |
| P13 | `custom_remoteviews` | Title/text read from the custom view ("Gate B7 · Boarding 12:30") even though extras are empty | | `evidence/d85/P13.png` |
| P14 | `secret` | Unlocked: normal. Locked: nothing (S13) | | `evidence/d85/P14.png` |
| P15 | `private_public_version` | Unlocked: real text. Locked: public version (S13) | | `evidence/d85/P15.png` |
| P16 | `low_importance` | No preview; count only | | `evidence/d85/P16.png` |
| P17 | `foreground_service_like` | Ongoing LOW service notice: no preview | | `evidence/d85/P17.png` |
| P18 | `actions3` | Three equal-width single-line buttons; Reply opens the inline field with chips; Mark read / Archive run in place -> checkmark -> retract | | `evidence/d85/P18.png` |
| P19 | `actions5` | At most 3 buttons shown | | `evidence/d85/P19.png` |
| P20 | `otp` | Classified OTP ("Your code is 482913"): body hidden where OTP rules apply | | `evidence/d85/P20.png` |
| P21 | `chat_false_payment` | "see you in 2 hours, sent to mom" stays an ordinary chat message, not payment | | `evidence/d85/P21.png` |
| P22 | `long_text` | 2000 chars RTL + emoji: no clipping or overflow, preview held up to +6 s, ingestion capped | | `evidence/d85/P22.png` |

## Geometry and smoothness (no poster)

| ID | Check | Expected | PASS/FAIL | Evidence |
|---|---|---|---|---|
| Q01 | Playground gallery deltaW at font 1.0 / 1.3 / 2.0, widths 320 / 393 / 411 / 673, portrait + landscape | <= 1 dp per state; island centred on the cutout | | `evidence/d85/Q01/` |
| Q02 | `a shell dumpsys gfxinfo $PKG` across S01-S05 morphs | Janky frames low; no `Choreographer skipped frames` in logcat | | `evidence/d85/Q02.txt` |
