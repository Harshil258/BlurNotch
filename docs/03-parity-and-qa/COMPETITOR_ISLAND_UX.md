# Competitor island UX research (vs D-85)

Researched 2026-12-10. Research only. No code changed.

Scope: Apple Dynamic Island and Live Activities, Android 16 Live Updates, Samsung Now Bar, Xiaomi HyperIsland, OnePlus/OPPO Live Alerts (Fluid Cloud), Realme Mini Capsule, Honor Magic Capsule, vivo Atomic Island, and third-party Play Store island apps. Each is compared against our D-85 behaviour contract.

Confidence: The Apple and Google facts come from their official design and developer pages. The Honor, vivo and Realme facts come from their own support pages. The Samsung, Xiaomi and OnePlus facts come from reviews and how-to guides with screenshots, so treat them as observed behaviour, not a spec. Where a fact comes from one review only, this file says so.

---

## Section 1: Per-system summary

### 1.1 Apple Dynamic Island and Live Activities (iOS)

Source: https://developer.apple.com/design/human-interface-guidelines/live-activities (HIG, change log dated Oct 13, 2026). There is no separate "Dynamic Island" HIG page. That URL returns 404, and the guidance now lives on the Live Activities page.

- **States**
  - **Compact** is used when one activity runs. It has two elements, leading and trailing, one on each side of the camera. Design them to read as one piece of information. Keep them snug against the camera with no padding between content and camera. Keep both sides about the same width.
  - **Minimal** is used when several activities run. It shows up to three: one attached to the island, and one or two detached on the sides. A detached element is a circle or an oval, depending on its content.
  - **Expanded** is shown on touch-and-hold. It is an enlarged version of compact, and elements keep their relative placement. Wrap the content tightly around the camera.
- **Sizes (pt, 393 x 852 screen)**
  - Compact: 52.33 x 36.67 per side.
  - Minimal: 36.67 to 45 wide x 36.67 high.
  - Expanded: 371 x 84 to 160.
  - Lock Screen: 371 x 84 to 160.
  - Limited width (landscape): a 28 x 28 circle.
  - On the 430 pt screen, compact is 62.33 and expanded is 408.
  - The expanded height changes with the content.
- **Interaction**
  - Tap compact or minimal to open the app at the related screen. The leading and trailing elements must both link to the same screen.
  - Touch-and-hold opens expanded.
  - Apple prefers one interactive control, to avoid wrong taps. Controls are only for essential, related actions such as play/pause or pause workout.
- **Alerts**
  - Alerts are for essential updates only. An alert lights the screen, plays the notification sound and shows the expanded presentation.
  - Do not send a push notification and a Live Activity update for the same event.
- **Timing and lifetime**
  - Live Activities are for tasks up to 8 hours.
  - When an activity ends, it leaves the island immediately.
  - On the Lock Screen it can stay up to 4 hours. Apple recommends a custom dismissal time of 15 to 30 minutes.
- **Animation**
  - System and custom animations last at most 2 s.
  - The system does not animate on a low-luminance Always-On display.
  - Animate existing elements to their new positions. Do not remove them and re-add them.
- **Privacy**
  - Do not show sensitive data. Show an innocuous summary, or redact and let the user choose.
  - No ads or promotions.
  - Do not add UI elsewhere that draws attention to the island.
- **Visual details**
  - The background is always opaque black.
  - In Dark Mode the island has a key line (rim). Tint it to match the content.
  - Text should be Medium weight or heavier.
  - In StandBy, the minimal view grows to a full-screen Lock Screen layout at 2x scale.
- **Delightful detail:** the minimal Timer shows the remaining time, not a static icon.

### 1.2 Android 16 Live Updates, ProgressStyle and status-bar chips (Google)

Sources:
- https://developer.android.com/develop/ui/views/notifications/live-update
- https://developer.android.com/about/versions/16/features/progress-centric-notifications

- **What it is:** a promoted ongoing notification. It appears at the top of the shade, on the lock screen and as a status-bar chip. Promoted cards are expanded by default and cannot be collapsed.
- **Eligibility**
  - The style must be Standard, BigText, Call, Progress or Metric.
  - The app must hold the `POST_PROMOTED_NOTIFICATIONS` permission and call `setRequestPromotedOngoing`.
  - The notification must be ongoing and have a content title.
  - It must not use custom RemoteViews, must not be a group summary and must not be colorized.
  - The channel must not be `IMPORTANCE_MIN`.
  - The system marks a promoted notification with `FLAG_PROMOTED_ONGOING`.
- **Usage rules**
  - A Live Update must be ongoing, user-initiated and time-sensitive.
  - Appropriate: navigation, calls, rideshare, food delivery.
  - Inappropriate: ads, promotions, chat messages, alerts, upcoming calendar events, shortcuts to app features.
  - Package tracking does not qualify.
- **Chip spec**
  - The chip always shows an icon and may show text, up to 96 dp wide.
  - Under 7 characters, the whole text shows.
  - If less than half the text would fit, the chip shows the icon only. Otherwise it shows as much text as fits.
  - With `setWhen`, the chip counts down ("5min") when the time is at least 2 minutes ahead, and hides when the time has passed.
  - With `setShortCriticalText`, the chip shows that text.
  - A chronometer counts down while it is positive.
- **UX rules**
  - Never show an empty state. Use placeholder text such as "Rerouting...".
  - Do not repost a Live Update the user dismissed. Detect dismissal with `setDeleteIntent`.
  - Users can demote an app's Live Updates.
  - OEMs may add their own criteria.
- **ProgressStyle:** a progress bar with coloured segments and milestone points, plus a tracker icon (for example the car). A white dot marks the end of the bar.

### 1.3 Samsung One UI 7/8 Now Bar and Live Notifications

Sources:
- https://www.sammobile.com/news/one-ui-7-now-bar-desing-feature
- https://www.androidcentral.com/apps-software/how-set-up-use-now-bar-samsung-galaxy-phone
- https://www.androidauthority.com/one-ui-8-live-updates-support-3573794/
- https://www.bgr.com/2316305/apps-replicate-apple-dynamic-island-on-android/

- **Placement**
  - Unlocked: a pill on the left of the status bar with its controls. Tap it to grow a pill-shaped bar at the top.
  - Locked or on AOD: a pill at the bottom of the lock screen, near the thumb. Tap it to expand a full card.
- **Multiple items:** stacked activities. Swipe up or down on the lock-screen bar to cycle through them. Swiping sideways does nothing.
- **Long press:** opens a menu with Dismiss and Now Bar settings.
- **Settings:** under Lock screen and AOD > Now Bar, with a per-app toggle list.
- **Third-party support:** One UI 8 uses Android 16 Live Updates. In the beta this was behind the developer option "Live notifications for all apps".
- **Delightful detail:** the charging Now Bar fills like a progress bar to the battery level.

### 1.4 Xiaomi HyperOS 3 HyperIsland

Sources:
- https://c.mi.com/my/post/838840 (Xiaomi Community moderator)
- https://gadgets.beebom.com/news/xiaomi-hyperos-3-announced
- https://gizmochina.com/2026/02/10/5-hyperos-3-features-that-make-it-better-than-stock-android
- https://drfone.wondershare.com/android-xiaomi/how-to-use-hyper-island-on-xiaomi-hyperos-3-dynamic-notification-zone.html (third-party guide, lower confidence)

- **Concurrency:** up to 3 live activities at once, such as music, recording and navigation.
- **Gestures**
  - Swipe left or right to switch islands. Keep swiping past the last one to hide all islands.
  - Tap an island to open a function card. For example, the music card can skip tracks and seek.
  - Swipe down to open the app in a floating window without leaving the current app.
- **Settings**
  - A per-app permission list.
  - A choice of whether tap expands or opens the app.
  - An "always-on" option that keeps the island while the screen is dimmed (from the third-party guide).
- **Third-party apps:** supported broadly (WhatsApp, YouTube, Spotify).

### 1.5 OnePlus / OPPO Live Alerts (OxygenOS 15/16, formerly Fluid Cloud)

Sources:
- https://howtosimply.com/guides/how-to-use-live-alerts-on-a-oneplus/ (OxygenOS 16.0.5, real screenshots)
- https://www.makeuseof.com/i-found-4-oxygenos-features-so-useful-im-confused-why-oneplus-doesnt-show-them/
- https://service.oneplus.com/content/dam/support/user-manuals/common/OxygenOS_14.0_User_Manual.pdf (cited by the guide, not fetched)

- **States:** a capsule at the top. Tap it to open a card with controls, such as time left, name and pause/close for a timer. The same card shows on the lock screen above the notifications.
- **Gestures:** swipe left or right on the capsule to hide it or move to the next one.
- **Settings**
  - "Tap a capsule to": a choice of View in card or Open app.
  - Per-app toggles. Third-party apps are off by default in OxygenOS 16.
  - Per-system-service toggles.
  - **"Unobtrusive Live Alerts"**: minimises the capsule into a bubble after a short period.
- **Long press:** in the OxygenOS 14 manual, a touch-and-hold on the card offers "Turn off this reminder" or "Turn off reminders for this service".
- **Limits**
  - System activities (timer, recording, screen recording) cannot be switched off.
  - On narrow status bars, users complain the capsule hides the battery percentage: https://www.reddit.com/r/oneplus/comments/1j6mi23/worst_design_ever_dynamic_island_hides_battery/ (title only).

### 1.6 Realme Mini Capsule 2.0 (Realme UI)

Sources:
- https://realme-parts.trackit.co.in/support/mini-capsule-2-0 (mirror of the realme support doc #2242242)
- https://www.realme.com/global/support/kw/doc/2107918 (did not render)

- **Scope:** mostly system events: charging, low battery, data usage, steps, weather, calendar, music.
- **Music**
  - A short animated rhythm bar whose colour changes on every track change.
  - Tap it for a long form with album art and time.
  - Drag the capsule left or right to skip to the previous or next track. The capsule splits into a small ball, then retracts.
- **Timeouts**
  - Event capsules (weather, schedule, step goal) stay "several seconds", then retract on their own.
  - Weather fires once per day, on the first unlock after 06:00.
  - These capsules trigger only while the screen is on.

### 1.7 Honor MagicOS Magic Capsule

Sources:
- https://www.honor.com/global/support/content/en-us15873103/
- https://www.hardwarezone.com.sg/mobile/smartphones/tech-news-honor-magiclm-magic-portal-capsule-explainer-artificial-intelligence-smartphone-apps-supported

- **Shrink cycle:** after showing for a while, the capsule shrinks to a "little ball". It grows back to a capsule from time to time until the task ends.
- **Tap:** tap the capsule or the ball to expand it. Tap the expanded area to open the app.
- **Scope:** preset first-party tasks (call, timer, alarm, recorder, casting).
- **Not released globally:** eye-tracking control was demoed but has not shipped outside China.

### 1.8 vivo OriginOS Atomic Island (原子岛)

Source: https://www.vivo.com.cn/service/questions/all?categoryId=170&questionId=1864 (official vivo FAQ, Chinese)

- **Gestures**
  - Tap the capsule to open the app or expand a card. Tap the card to open the app.
  - Tap outside, or swipe up on the card, to collapse.
  - **Swipe inward from both sides of the capsule to hide it.** Swipe outward from the middle of the status bar to bring it back.
  - The settings page can block a whole category of island.
- **Content policy (deliberate)**
  - No WeChat or QQ messages, because chat is content-heavy and frequent and looks poor in a capsule.
  - No lyrics, for the same reason.
  - Only status changes and real-time tasks are shown.
- **Hidden when empty:** the island is hidden when there is nothing to show, to avoid visual noise.
- **Landscape:** the island follows the status bar, not the camera, and is usually hidden. vivo explains that landscape is mostly games and video, where an island popping up would interrupt.
- **Lock screen:** scenes that duplicate the lock-screen cards (music, notifications, charging) are suppressed.
- **Extras:** drag text or images onto the island to send them to a service, and suggestions based on the clipboard ("小V建议").

### 1.9 Third-party Play Store island apps

Sources:
- https://play.google.com/store/apps/details?id=com.jamworks.dynamicspot&hl=en_US
- https://chrome-stats.com/d/com.jamworks.dynamicspot
- https://www.androidpolice.com/android-app-fixed-one-of-my-biggest-notification-frustrations/
- https://www.bgr.com/2316305/apps-replicate-apple-dynamic-island-on-android/
- https://www.reddit.com/r/androidapps/comments/1mpog1e/what_is_the_best_dynamic_island_app/
- https://positioniseverything.net/dynamic-island-for-every-android-device

- **dynamicSpot** (10M+ installs, about 14.9M; rated 4.37 from 72.4k reviews). It also uses an AccessibilityService overlay.
  - Tap to open the app. Long-press to expand the card with full text and reply.
  - Pro features: two concurrent activities, lock-screen display, and auto-hide for fullscreen apps and games.
- **Material Capsule:** colours follow the wallpaper (Material You). Supports tap, double-tap, long press and swipe.
- **Action Notch:** five gestures on the cutout, each mapped to a system action.
- **TheNotch:** three expansion styles, "standby pills" (calendar, steps), no ads and no analytics.
- **What users praise**
  - Glanceable music controls without opening the shade.
  - Timers, charging and navigation always visible.
  - Reply from the popup.
  - Per-app filters, plus size and position controls.
  - Low battery cost (one Reddit user measured under 1%).
- **What users complain about**
  - The service "stops working after some time", blamed on OEM battery management.
  - The island does not hide when the notification shade is pulled down.
  - It overlaps the status bar, including the screen-record indicator.
  - Users want to turn off only the expanded popup on the lock screen and keep the small one.
  - Banking apps refuse to run while the island's accessibility service is on.
  - Paid features stay locked after purchase.
  - It interrupts gameplay (one review).
  - It hides the battery percentage (OnePlus system island).
  - Users want a "secondary pill": when music plays and a message arrives, split off a small circle.
- **Platform policy for overlay apps like ours.** Source: https://support.google.com/googleplay/android-developer/answer/10964491?hl=en
  - Apps that are not accessibility tools must not set `isAccessibilityTool`.
  - They must show an in-app prominent disclosure with affirmative consent, separate from other disclosures.
  - They must file the Play Console accessibility declaration with a video.
  - Any change in how the app uses the API requires a new declaration.

---

## Section 2: Comparison against D-85

Verdict key: **Match** means we already do what the best competitor does. **Ahead** means we do more than any system island. **Gap** means a competitor does something better that we should consider. **Diverge (OK)** means we differ on purpose and should keep our way.

| Topic | D-85 (ours) | What competitors do | Verdict |
|---|---|---|---|
| Tap | Opens the source app. In idle, runs the custom action (default Quick Controls). On a stacked compact, opens the pager. | Apple and dynamicSpot open the app. OnePlus defaults to the card and offers a setting. HyperOS has a setting. vivo opens the app or the card, depending on the activity. | Match. Gap: no user setting for "tap expands". |
| Long press | Expands. | Apple and dynamicSpot expand. Samsung shows a Dismiss/Settings menu. OnePlus 14 shows a "Turn off this reminder / service" menu on the card. | Match. Gap: no way to mute an activity or an app from the island itself. |
| Swipe down | Expands. | HyperOS opens the app in a floating window. | Diverge (OK). |
| Swipe up | Collapses. | vivo collapses the card with swipe up. | Match. |
| Horizontal swipe | Not defined. | HyperOS switches islands and hides all past the end. OnePlus hides or switches. vivo hides with an inward swipe and restores with an outward swipe from the status bar. Realme skips tracks. | Gap. |
| Concurrent activities | Priority: call > nav > timer > recording > music > download. Top one in the main pill, a detached circle for the second. | Apple shows 1 attached + up to 2 detached minimal. HyperOS holds 3 and switches by swipe. Samsung stacks them vertically. dynamicSpot Pro supports 2. | Match (2 visible is right for a 393 dp width). |
| Detached circle content | Not specified. | Apple: the minimal view should show live data (Timer shows time left). Minimal is 36.67 to 45 wide. | Gap: specify live content. |
| New notification over a busy island | Child mini-island grows from the parent's bottom through a liquid neck, then retracts into an unread badge. | No system does this. dynamicSpot users ask for a "secondary pill" split. | Ahead. |
| Same-conversation bursts | Merge. | Apple: prefer one Live Activity that rotates events over several activities. | Match. Could extend to same-type activities (LATER). |
| Preview and compact timing | Preview 3.5 s, then compact 5 s, then idle. | Realme: "several seconds" then retract. Honor: shrinks to a ball, re-grows periodically. OnePlus: optional "Unobtrusive" shrink to a bubble. | Match. Gap: no opt-in shrink for long-running activities. |
| Expanded auto-close | 8 s after the last touch. | No system publishes a number. Most close on an outside tap. vivo closes on an outside tap or swipe up. | Ahead (explicit). Confirm an outside tap also closes it. |
| Actions | Up to 3 buttons, reply chips, a checkmark for background actions. | Apple prefers one control. HyperOS has rich controls. dynamicSpot has reply. | Ahead of Apple, in line with HyperOS. Keep 0 buttons in compact. |
| Activity end | Not specified. | Apple removes it from the island immediately. The Lock Screen summary stays 15 to 30 min. | Gap. |
| Empty or calculating state | Not specified. | Android: never empty. Show "Rerouting..." or similar. | Gap. |
| Compact text fitting | Not specified. | Android chip: max 96 dp. Under 7 characters, full text. Less than half fits, icon only. | Gap. |
| Fullscreen video or game | The island hides, and a summary child appears on exit. | dynamicSpot Pro auto-hides. vivo hides in landscape. | Ahead (the summary on exit is unique). |
| Landscape | Not specified. | Apple: a limited-width 28 x 28 circle. vivo: follows the status bar and is usually hidden. | Gap. |
| Notification shade open | Not specified. | Users complain that dynamicSpot stays on top of the shade. System islands hand off to the shade. | Gap. |
| Status-bar overlap | Not specified. | Users complain when the island hides the battery %, the screen-record indicator or icons. Apple: "try not to obscure key information in the status bar". | Gap. |
| DND | Filtered notifications never preview. | System islands follow DND. | Match. |
| Low-importance and silent | Never preview. | Android excludes `IMPORTANCE_MIN` from promotion. | Match. |
| Lock-screen privacy | SECRET hidden. PRIVATE shows publicVersion. | Apple: innocuous summary, or redact. vivo suppresses duplicates. dynamicSpot users want "small popup only" on the lock screen. | Match on privacy. Gap: no "compact only" lock-screen level. |
| Swipe away | Removes it from the island only. | Android: do not repost a dismissed Live Update. vivo: temporary hide, restore by gesture. | Match. Gap: re-appearance rule not defined. |
| Android 16 Live Updates input | Not specified. | Samsung, OnePlus and HyperOS all render Android 16 Live Updates (shortCriticalText, when/chronometer, ProgressStyle). | Gap. |
| Sizes | Compact 36.67 dp high, expanded 369 dp wide (393 ref), child under compact up to 313 dp. | Apple: compact 36.67, expanded 371, minimal 36.67 to 45, limited 28. | Match (369 vs 371 is a deliberate 1 dp margin each side). |
| Animation | Liquid neck morph, no duration cap stated. | Apple caps at 2 s and does not animate on low-luminance AOD. | Gap: cap and reduced-motion fallback. |
| Dark Mode edge | Not specified. | Apple: a key-line rim tinted to the content. | Gap (small). |
| Accessibility | Not specified in D-85. | Apple: Medium+ weight, large text. Gestures (long press, swipes) cannot be found by TalkBack users without custom actions. | Gap. |
| Survival against OEM kill | Not specified. | The top third-party complaint is "stops working after a while". | Gap. |
| Per-app control | Not stated in D-85. | Every system and app has per-app toggles. OnePlus turns third-party apps off by default. | Check: confirm our settings have per-app on/off. |

---

## Section 3: Prioritised improvements

Ordered by user value per unit of effort. Effort: S is under 1 day, M is 1 to 3 days, L is more than 3 days. "ADOPT" means a clear win that is safe to build now. "LATER" means it needs more design work or conflicts with D-85.

### 1. Never block taps outside the visible pill — ADOPT
- **What:** the overlay window's touchable area is only the pill or card that is drawn, never a full-width strip at the top.
- **Who does it:** every system island (by construction). Third-party apps get complaints when they fail at this.
- **Why it helps:** users expect status-bar pull-down and the top app bar (back arrow, search) to keep working. Blocked taps are the fastest route to uninstall.
- **Spec**
  - Touchable region = pill bounds + 4 dp slop.
  - In idle, the region is the idle pill only.
  - An expanded card closes on an outside tap using `FLAG_WATCH_OUTSIDE_TOUCH`, not a full-screen touchable scrim.
  - Use `FLAG_NOT_TOUCH_MODAL` on every island window.
  - QA: with the island idle, a swipe down that starts 8 dp beside the pill must open the shade on 3 devices.
- **Effort:** S, or M if the window is currently full-width.
- **Risk:** none with D-85. If an accessibility-overlay window is sized wrong, it eats system gestures.

### 2. Hide while the notification shade or Quick Settings is open — ADOPT
- **What:** fade the island out while the system shade is down. Restore it when the shade closes.
- **Who does it:** system islands hand off to the shade. dynamicSpot users complain that it does not.
- **Why it helps:** stops the island from covering shade content and the clock. Avoids showing the same item twice.
- **Spec**
  - Detect the shade from `TYPE_WINDOWS_CHANGED` or `TYPE_WINDOW_STATE_CHANGED` from `com.android.systemui`, or from a system window in `getWindows()` that covers more than 50% of the screen height from the top.
  - Fade out over 150 ms.
  - Restore 300 ms after the shade closes.
  - Keep all state. Pause the timeout clocks while hidden.
- **Effort:** M.
- **Risk:** detection varies by OEM. Keep a fallback: when detection is unsure, do nothing.

### 3. Keep status-bar indicators visible — ADOPT
- **What:** the compact pill and the detached circle never cover the battery, the privacy dot (camera or mic in use) or the screen-record indicator.
- **Who does it:** Apple ("try not to obscure key information in the status bar"). OnePlus and dynamicSpot users complain when it fails.
- **Why it helps:** the privacy dot is a security signal. Covering the battery % is the most common complaint.
- **Spec**
  - Compute the right-side status icon area as screen width minus the status-bar end inset, minus at least 72 dp on the 393 dp reference.
  - Clamp the compact pill plus the detached circle so neither enters that area. If they would, drop the detached circle into the pager badge.
  - The expanded card is allowed to cover the area, because it is transient and closes after 8 s.
- **Effort:** S.
- **Risk:** on corner-cutout phones the budget is tighter. Test a left-corner cutout and a centre cutout.

### 4. Render Android 16 Live Update fields first-class — ADOPT
- **What:** when a posted notification is a promoted Live Update, build the compact and expanded content from its structured fields instead of from heuristics.
- **Who does it:** Samsung Now Bar, OnePlus Live Alerts and HyperIsland all consume Live Updates.
- **Why it helps:** Uber, food-delivery and Maps updates become accurate (ETA, progress, milestones) with no per-app parsing. Text follows Google's own fitting rules.
- **Spec**
  - Detect `Notification.FLAG_PROMOTED_ONGOING`, or `EXTRA_REQUEST_PROMOTED_ONGOING` plus `FLAG_ONGOING_EVENT`.
  - Compact trailing text: `shortCriticalText` if present. Otherwise the `when` countdown, shown only when at least 2 min ahead (format "5min"). Otherwise a positive chronometer.
  - Expanded: render `ProgressStyle` progress, segment colours, points and the tracker icon.
  - If the content title or text is empty, show a placeholder such as "Updating..." rather than an empty slot.
  - Priority class: CallStyle = call. Navigation category = nav. Other promoted ongoing = between recording and music.
- **Effort:** M.
- **Risk**
  - These fields only exist on API 36+. Keep the current heuristics for older APIs.
  - Do not re-promote something the user dismissed (see item 6).
  - The priority insertion needs a D-85 amendment.

### 5. Compact text-fitting rule — ADOPT
- **What:** one rule for the trailing text in compact and in the detached circle.
- **Who does it:** Android 16 status chip (official spec).
- **Why it helps:** no ugly ellipses such as "12 mi…". The pill width stays stable.
- **Spec**
  - Max trailing text width 96 dp in compact.
  - Under 7 characters: show it all.
  - If at least half the characters fit: show as many as fit, with no ellipsis glyph.
  - If less than half fits: show the icon only.
  - Use abbreviated units ("5min", "2.4km", "42%").
  - Keep the leading and trailing elements within 8 dp of equal width (Apple's balance rule).
- **Effort:** S.
- **Risk:** none.

### 6. Sticky swipe-away (no re-appearance until real change) — ADOPT
- **What:** after the user swipes an activity off the island, it stays off until something meaningful happens.
- **Who does it:** Android ("Don't repost Live Updates that the user dismissed"). vivo (temporary hide).
- **Why it helps:** an activity that pops back after every progress tick feels broken.
- **Spec**
  - Store the dismissed `StatusBarNotification.key` with its category.
  - Allow it back only when one of these happens:
    - the notification is removed and reposted with a new key;
    - its priority class changes (for example, a download fails, or a call starts);
    - a milestone is reached (timer at 10 s or less, download complete, nav arrival).
  - Progress ticks never re-show it.
  - Clear the list on reboot.
- **Effort:** S.
- **Risk:** none. This makes the D-85 "removes from island only" rule concrete.

### 7. Horizontal swipe on compact to cycle and hide — ADOPT
- **What:** swiping left or right on the compact pill moves to the next or previous concurrent activity. Swiping past the last one hides all live activities until the next new event.
- **Who does it:** HyperIsland (switch, then hide all past the end), OnePlus (hide or switch), vivo (inward swipe hides, outward swipe from the status bar restores).
- **Why it helps:** gives fast access to the second activity without opening the pager, and a quick "get out of my way" gesture.
- **Spec**
  - Trigger on a horizontal fling of at least 48 dp, or a velocity of at least 1000 dp/s, with less than 24 dp vertical drift.
  - Order follows D-85 priority.
  - Swiping past the end: the pill shrinks to idle with a 250 ms squash animation, and live activities are hidden.
  - Restore on any new notification, any priority change, or an outward swipe from the cutout.
  - The tap-to-open-pager behaviour on a stacked compact stays unchanged.
- **Effort:** M.
- **Risk**
  - Possible confusion with tap on a 36.67 dp tall target. Use system touch slop before deciding.
  - Must not take over the system swipe-down for the shade (horizontal only).

### 8. Landscape and limited-width behaviour — ADOPT
- **What:** in landscape, the island does not follow the side camera. Show at most a 28 dp minimal dot at the top centre for call, nav and recording. Hide everything else.
- **Who does it:** Apple (28 x 28 limited-width circle), vivo (follows the status bar, usually hidden in landscape).
- **Why it helps:** landscape is mostly video and games. A pill near the side camera collides with game HUDs.
- **Spec**
  - Landscape and not fullscreen: show only a 28 dp dot, and only for call, nav or recording.
  - No previews, except an incoming call. The call keeps today's call UI.
  - Fullscreen still uses D-85 hide-plus-summary.
- **Effort:** S.
- **Risk:** none. This extends the D-85 fullscreen rule.

### 9. Detached circle shows live data — ADOPT
- **What:** the detached circle for the second activity shows a live value, not just an app icon.
- **Who does it:** Apple (the minimal Timer shows time left). The minimal view is 36.67 to 45 wide.
- **Why it helps:** the second activity stays useful at a glance.
- **Spec**
  - Size 36.67 dp, growing to 45 dp wide (oval) only when the text needs it.
  - Timer: mm:ss, or "m" when over 60 min.
  - Download: a progress ring around the app icon.
  - Recording: a red dot plus elapsed minutes.
  - Music: an animated equaliser, with the album-art colour as the ring colour.
  - Nav: the turn arrow.
  - Tap opens the app. Long press expands. The same rules as the main pill.
- **Effort:** S.
- **Risk:** none.

### 10. Long-press menu on the expanded card — ADOPT
- **What:** long-press on an expanded card (not on compact) opens a 3-item menu: "Hide this activity", "Don't show [App] on island", "Island settings".
- **Who does it:** Samsung Now Bar (long press: Dismiss / Settings), OnePlus OxygenOS 14 (turn off this reminder / this service).
- **Why it helps:** users can fix a noisy app in place instead of hunting through settings.
- **Spec**
  - 500 ms long-press on the expanded card body, not on buttons.
  - A small anchored menu.
  - Choosing "Don't show" writes the per-app setting and shows a 3 s snackbar-style child with Undo.
- **Effort:** M.
- **Risk:** D-85 gives long press on compact to "expand". Confirm that long press on an already expanded card is unassigned before building.

### 11. Setting: "Tap the island to: Open app / Expand" — ADOPT
- **What:** a global setting. The default stays "Open app" (D-85).
- **Who does it:** OnePlus ("Tap a capsule to: View in card / Open app"), HyperOS (tap expands or opens the app).
- **Why it helps:** users from iPhone expect tap to open the app. Users from OnePlus and HyperOS expect tap to expand. Both get what they expect.
- **Spec**
  - With "Expand" selected: tap does what long press does, and long press opens the app.
  - Idle tap (custom action) is not affected.
- **Effort:** S.
- **Risk:** this is a setting only. The D-85 default is unchanged.

### 12. Lock-screen level: Off / Compact only / Full — ADOPT
- **What:** a lock-screen display setting, applied on top of the existing SECRET and PRIVATE rules.
- **Who does it:** a dynamicSpot user request ("disable only the expanded pop-up in the lock screen while keeping the small pop-up"). Apple recommends redacting and letting people choose.
- **Why it helps:** gives privacy without losing glanceable timers and calls.
- **Spec**
  - Default: Compact only.
  - Compact only: no previews or expansion while `KeyguardManager.isKeyguardLocked()` is true. A tap asks for unlock first.
  - SECRET and PRIVATE rules always apply on top.
- **Effort:** S.
- **Risk:** none.

### 13. Animation cap and reduced-motion fallback — ADOPT
- **What:** hard caps on morph durations, and a simple fallback when motion is reduced or power is low.
- **Who does it:** Apple (2 s max, no animation on low-luminance AOD).
- **Why it helps:** saves battery, protects motion-sensitive users, and avoids janky morphs on low-end phones.
- **Spec**
  - Compact to expanded: 350 to 450 ms spring.
  - Child neck emerge or retract: 600 ms or less.
  - No single transition over 2000 ms.
  - If `Settings.Global.ANIMATOR_DURATION_SCALE == 0` or `PowerManager.isPowerSaveMode()`: use a 150 ms crossfade, no liquid neck, and a static music equaliser.
  - Stop all animation while the screen is off.
- **Effort:** S.
- **Risk:** none. The liquid neck stays the default look.

### 14. Accessibility actions and text rules — ADOPT
- **What:** make every gesture reachable for TalkBack and switch-access users, and keep text legible.
- **Who does it:** Apple (Medium+ weight, legibility at a glance). Gestures that cannot be discovered are a known gap in every island.
- **Why it helps:** long press and swipes are invisible to screen-reader users.
- **Spec**
  - Expose these custom accessibility actions on the pill node: "Open app", "Expand", "Collapse", "Next activity", "Hide from island".
  - Content description examples: "Timer, 4 minutes left"; "Message from Alex".
  - The polite live region announces new previews only. Progress ticks are announced at most once per 10 s or at milestones.
  - Text weight Medium or heavier. Compact text at least 11 sp.
  - Expanded text honours a font scale up to 1.3x. The card grows in height, within an 84 to 160 dp range like Apple.
- **Effort:** S to M.
- **Risk:** these are standard View or Compose semantics on our own overlay, not a new use of the AccessibilityService API. No Play declaration change is needed.

### 15. Activity-end behaviour — ADOPT
- **What:** when an activity ends (download 100%, timer stopped, call ended, nav arrived), show the end state once, then leave the island.
- **Who does it:** Apple (removed from the island immediately; summary 15 to 30 min on the Lock Screen).
- **Why it helps:** finished items do not linger and clutter the pill.
- **Spec**
  - Show a completion state in compact for 2 s (check icon plus a short label such as "Downloaded").
  - Then remove it. The next activity by priority takes the pill.
  - Keep a summary entry in the pager for 15 min.
  - Timer completion that rings is a call-class alert. It uses the existing alert path.
- **Effort:** S.
- **Risk:** none.

### 16. Keep alive against OEM battery killers — ADOPT
- **What:** onboarding steps and a self-check, so the island does not silently die.
- **Who does it:** this is the top third-party complaint ("stops working after some time"). HyperIsland guides tell users to allow background activity.
- **Why it helps:** the island being silently dead is the main reason users leave.
- **Spec**
  - Onboarding step after the accessibility and notification-access steps: open `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, plus OEM autostart pages where known (Xiaomi, Oppo/OnePlus/Realme, vivo, Honor, Samsung "Never sleeping apps").
  - In `onListenerDisconnected`, call `requestRebind`.
  - Store a heartbeat timestamp from the accessibility service every 15 min while the screen is on.
  - On app open, if the service is not bound or the heartbeat is over 30 min stale, show a "Island was stopped by the system" banner with a fix button.
- **Effort:** M.
- **Risk**
  - **Play policy:** do not use the `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` direct-request intent unless it passes Play's acceptable-use list. Send users to the settings list instead.
  - The heartbeat must not add wakeups. Write it only on events we already get.

### 17. Dark Mode key line — ADOPT
- **What:** a thin rim around the expanded island when it sits over dark content.
- **Who does it:** Apple (key line tinted to the Live Activity's colour).
- **Why it helps:** a black card on a black app otherwise has no visible edge, so the shape and the morph are lost.
- **Spec**
  - Draw a 1 dp stroke at 25% alpha of the activity accent colour (album art colour, app colour, or white at 12% when there is no accent).
  - Only when expanded and the luminance sampled under the card is below 0.1.
  - Never in compact. The compact pill must look like the camera hole.
- **Effort:** S.
- **Risk:** sampling luminance under an accessibility overlay may not be possible. As a fallback, follow the system dark theme.

### 18. Opt-in "Unobtrusive" shrink for long-running activities — LATER
- **What:** a long-running ongoing activity (music, download, recording) shrinks from compact to a minimal dot after a quiet period, and grows back on a state change.
- **Who does it:** OnePlus ("Unobtrusive Live Alerts" minimise into bubbles), Honor (the capsule shrinks to a "little ball" and re-expands periodically).
- **Why it helps:** less visual weight during a 40-minute playlist.
- **Spec**
  - Off by default.
  - When on: after 20 s in compact with no state change, shrink to a 36.67 dp dot.
  - Grow back for 5 s on a track change, a 25% download milestone, timer 10 s or less, or a recording stop.
- **Effort:** M.
- **Risk:** it touches the D-85 timing chain (compact 5 s, then idle) and the idle tap action. It needs a D-85 amendment first, which is why it is LATER.

### 19. Merge same-type activities into one rotating activity — LATER
- **What:** combine activities of the same type into one rotating activity. For example, 3 downloads show as one pill: "3 downloads, 42%".
- **Who does it:** Apple ("prefer a single Live Activity that... rotates through events").
- **Why it helps:** concurrent items of one type do not take the detached-circle slot from a different, more useful activity.
- **Spec**
  - Group by priority class and package.
  - Compact shows the count plus the aggregate progress.
  - Expanded shows a list, up to 3 rows.
  - Rotate the compact label every 4 s, only if the values differ.
- **Effort:** M.
- **Risk:** it overlaps the D-85 "bursts from the same conversation merge" logic. Design one merge engine, not two.

### 20. Drag content onto the island — LATER
- **What:** long-press a link, text or image, then drop it on the island to share it with a recent chat or app.
- **Who does it:** vivo (拖放直达).
- **Why it helps:** fast sharing. It is a signature delight feature.
- **Spec:** not specified. It needs cross-app drag-and-drop through an accessibility overlay, which Android does not reliably support for third-party windows.
- **Effort:** L.
- **Risk**
  - The technical feasibility is doubtful.
  - Any clipboard or drag-content reading changes the Play accessibility declaration (new data use). The declaration must be refiled.

ADOPT count: 17 (items 1 to 17). LATER: 3 (items 18 to 20).

---

## Section 4: Things competitors do that we should NOT copy

1. **Ads, promotions or upsell inside the island.**
   - Apple forbids it outright. Android lists ads and promotions as inappropriate for Live Updates.
   - For an overlay that sits on top of every app, an ad in the island reads as malware and invites Play "Disruptive ads" action.
   - Keep any monetisation (see `docs/ADS_MONETIZATION.md`) out of the island surface.

2. **Unsolicited "ambient" content.** Examples: Realme's daily weather capsule, Honor Magic Portal intent suggestions, vivo 小V建议 suggestions.
   - Android's guidance says not to show ambient information or anything the user did not start.
   - It also costs battery.
   - Suggestions built from the clipboard need clipboard reading. Android 12+ shows a "pasted from" toast, and that would also need a new Play accessibility data declaration.

3. **Dropping chat messages from the island** (vivo does this on purpose).
   - Our product is notification-first. Previews, merge and reply are our advantage.
   - Keep messages. Keep the D-85 importance, DND and privacy filters instead.

4. **Swipe down opens the app in a floating window** (HyperIsland).
   - It conflicts with D-85 (swipe down expands).
   - Third-party apps cannot reliably launch a freeform window across OEMs.

5. **Three separate visible islands** (Apple's third detached minimal on supported devices; HyperIsland's 3 concurrent).
   - On a 393 dp reference width, a third element collides with the status icons (item 3).
   - Keep 2 visible (main plus one detached circle). The rest go in the pager.

6. **Front-camera face checks to hide notifications** (OnePlus Smart Notifications Hiding) **and eye-tracking control** (Honor).
   - These need the camera permission, cost battery, and look like surveillance from an app that already holds accessibility access.
   - They are a Play review and trust risk for little gain.

7. **Always-on island on AOD or a dimmed screen** (HyperIsland option, according to a third-party guide).
   - A third-party overlay cannot draw on AOD.
   - Keeping it drawn while dimmed wastes battery.
   - Apple itself stops animating on low-luminance AOD.

8. **Lyrics or scrolling text in the compact pill.**
   - vivo rejects lyrics because the content is too large for a capsule.
   - A constant marquee costs battery and distracts.
   - Lyrics may appear in the expanded music card only, and only if they are ever added.

9. **Declaring `isAccessibilityTool` to skip the disclosure.**
   - Play allows it only for apps whose primary purpose is serving users with disabilities.
   - Misuse risks suspension.
   - Keep the separate in-app prominent disclosure with explicit consent, and refile the Play declaration whenever the API use changes.

10. **Expanded-by-default, uncollapsible cards** (the Android promoted-card shade behaviour).
    - That suits the shade, not an overlay on top of the user's app.
    - Never auto-expand except for an incoming call. Keep the D-85 preview, compact and idle chain.

11. **Turning third-party apps off by default** (OxygenOS 16 Live Alerts).
    - Our users install us to see their apps on the island.
    - Default to on for apps that post DEFAULT importance or higher. The D-85 importance filter already removes the noise.

---

## Sources (all)

- Apple HIG, Live Activities: https://developer.apple.com/design/human-interface-guidelines/live-activities
- Android, Live update notifications: https://developer.android.com/develop/ui/views/notifications/live-update
- Android 16, Progress-centric notifications: https://developer.android.com/about/versions/16/features/progress-centric-notifications
- Google Play, Use of the AccessibilityService API: https://support.google.com/googleplay/android-developer/answer/10964491?hl=en
- SamMobile, One UI 7 Now Bar: https://www.sammobile.com/news/one-ui-7-now-bar-desing-feature
- Android Central, Now Bar setup and use: https://www.androidcentral.com/apps-software/how-set-up-use-now-bar-samsung-galaxy-phone
- Android Authority, One UI 8 Live Notifications for all apps: https://www.androidauthority.com/one-ui-8-live-updates-support-3573794/
- Xiaomi Community, HyperOS 3 on 15T Pro: https://c.mi.com/my/post/838840
- Beebom, HyperOS 3 announcement: https://gadgets.beebom.com/news/xiaomi-hyperos-3-announced
- Gizmochina, HyperOS 3 vs stock Android: https://gizmochina.com/2026/02/10/5-hyperos-3-features-that-make-it-better-than-stock-android
- Dr.Fone, Hyper Island guide: https://drfone.wondershare.com/android-xiaomi/how-to-use-hyper-island-on-xiaomi-hyperos-3-dynamic-notification-zone.html
- HowToSimply, Live Alerts on OxygenOS 16: https://howtosimply.com/guides/how-to-use-live-alerts-on-a-oneplus/
- MakeUseOf, OxygenOS 16 buried features: https://www.makeuseof.com/i-found-4-oxygenos-features-so-useful-im-confused-why-oneplus-doesnt-show-them/
- Realme Mini Capsule 2.0 (support mirror): https://realme-parts.trackit.co.in/support/mini-capsule-2-0
- Honor, Magic Capsule: https://www.honor.com/global/support/content/en-us15873103/
- HardwareZone, Magic Capsule explained: https://www.hardwarezone.com.sg/mobile/smartphones/tech-news-honor-magiclm-magic-portal-capsule-explainer-artificial-intelligence-smartphone-apps-supported
- vivo, 原子岛功能介绍: https://www.vivo.com.cn/service/questions/all?categoryId=170&questionId=1864
- Google Play, dynamicSpot: https://play.google.com/store/apps/details?id=com.jamworks.dynamicspot&hl=en_US
- Chrome-Stats, dynamicSpot review summary: https://chrome-stats.com/d/com.jamworks.dynamicspot
- Android Police, dynamicSpot review: https://www.androidpolice.com/android-app-fixed-one-of-my-biggest-notification-frustrations/
- BGR, 5 apps that replicate the Dynamic Island: https://www.bgr.com/2316305/apps-replicate-apple-dynamic-island-on-android/
- Reddit r/androidapps, best dynamic island app: https://www.reddit.com/r/androidapps/comments/1mpog1e/what_is_the_best_dynamic_island_app/
- Reddit r/oneplus, island hides battery % (title only): https://www.reddit.com/r/oneplus/comments/1j6mi23/worst_design_ever_dynamic_island_hides_battery/
- Position Is Everything, Dynamic Island on Android: https://positioniseverything.net/dynamic-island-for-every-android-device

Not reachable: huaweicentral.com (bot-blocked), the realme.com support page (did not render), dev.vivo.com.cn (redirected to the home page). Samsung's own Now Bar page was found in search but not fetched.
