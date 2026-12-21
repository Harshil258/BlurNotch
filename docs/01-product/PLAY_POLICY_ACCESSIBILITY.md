---
title: Play policy compliance - AccessibilityService API and permissions
summary: D-94 audit of Blur Notch against the current Play Accessibility API, User Data (prominent disclosure) and sensitive-permission policies, with the Console declaration text, video storyboard and permission table.
tags: [product, play, policy, accessibility, permissions]
---
# Play policy compliance: AccessibilityService API and permissions (D-94)

Audited 2026-12-10 after the 2026-12 rejection ("insufficient prominent disclosure", fixed in D-84). This page replaces the accessibility parts of [PLAY_PERMISSION_DECLARATIONS.md](PLAY_PERMISSION_DECLARATIONS.md). Keep three things in sync: code, in-app disclosure text, and the Console answers below.

## 1. Binding requirements (read 2026-12-10)

1. Only apps whose primary purpose is helping people with disabilities may set `isAccessibilityTool="true"`. Blur Notch is not one; claiming it is a misuse of the flag. [Use of the AccessibilityService API](https://support.google.com/googleplay/android-developer/answer/10964491)
2. Every other app must complete the Play Console **Accessibility declaration** (purpose, whether data is collected or shared, a video link). Re-submit it whenever the API use changes; undeclared or deceptive use can suspend the app. (same page)
3. The in-app disclosure must be inside the app, in normal use (not only in Settings, the listing or the privacy policy), say which data the API accesses and how it is used or shared, and be **separate** from other disclosures. (same page; [User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311))
4. Consent needs an affirmative action ("Agree"). Back, Home, tapping outside or a timeout are **not** consent. The disclosure must come immediately before the system request. (User Data policy, "Prominent Disclosure & Consent")
5. The Accessibility API cannot be used to change settings without permission, work around Android security or privacy controls, deceive users, record call audio, or act autonomously. Deterministic "if the user does X, do Y" actions are allowed. ([Permissions and APIs that Access Sensitive Information](https://support.google.com/googleplay/android-developer/answer/16558241), Accessibility API section)
6. Use of the Accessibility API must be documented in the Play listing, and narrower APIs must be used where possible. (same page)
7. Runtime permissions: request only what the feature needs, in context, after a disclosure when the access may not be expected. Contacts and phone data are personal and sensitive. (User Data policy)
8. SMS and Call Log permissions need the default SMS/Phone/Assistant role; `QUERY_ALL_PACKAGES` needs a core all-apps use case; `USE_EXACT_ALARM` is for alarm/calendar apps; background location needs a declaration. (Sensitive Information page)
9. Foreground services targeting Android 14+ need a declared type, the matching `FOREGROUND_SERVICE_*` permission, and a Console declaration with a video. ([FGS requirements](https://support.google.com/googleplay/android-developer/answer/13392821))
10. `isAccessibilityTool` defaults to false; `getWindows()` and `getRootInActiveWindow()` work only with `canRetrieveWindowContent="true"` (and `flagRetrieveInteractiveWindows` for windows). ([AccessibilityServiceInfo](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo), [AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService#getWindows()))

## 2. What the service actually does (code, D-94)

| Capability | Where | Why | Disclosed |
|---|---|---|---|
| `TYPE_ACCESSIBILITY_OVERLAY` window | `IslandOverlayService` window setup | The island above every app, the status bar and the lock screen | Use 1 |
| `TYPE_WINDOW_STATE_CHANGED`, `TYPE_WINDOWS_CHANGED` events: `event.packageName` only | `onAccessibilityEvent` | Which app is in front | Use 2 + data list |
| `getWindows()`: window type, bounds, focus, title of `TYPE_SYSTEM` windows; `rootInActiveWindow.packageName` / `window.root.packageName` only | `evaluateForegroundWindows`, `updateShade`, `updateForegroundFullscreen`, `updateForegroundSource` (D-109) | Hide on the shade, permission and system screens, full-screen apps, Hide in apps; **D-109:** hide a live activity, call or song while the app that posts it is in front (same package name, no new event type or field; never stored) | Use 2 + data list |
| `performGlobalAction` (Back, **Home** (D-99), Recents, Notifications, Quick settings, Power dialog (also an island gesture since D-99), Lock screen, Screenshot) | Quick controls taps, island gestures from Gestures, the "Notifications" custom action | User-started shortcuts only | Use 3 |
| No node text, no `dispatchGesture` (`canPerformGestures=false`), no `takeScreenshot`, no key filtering, nothing stored, logged (beyond a boolean) or sent | | | "Never" list |

Removed in D-94: `flagRequestFilterKeyEvents`, `canRequestFilterKeyEvents` and `onKeyEvent` (Back closed the island; this was keystroke-stream access). An open card still closes on an outside tap or swipe up; the reply editor closes with Cancel, Send, or Back while its own window has focus (`ViewCompat.addOnUnhandledKeyEventListener` on the overlay view, not the accessibility key stream). `canRetrieveWindowContent` stays `true` because `getWindows()` requires it; only the fields above are read.

## 3. Checklist

| # | Requirement | Status | Evidence |
|---|---|---|---|
| A1 | `isAccessibilityTool` false | PASS (now explicit) | `res/xml/accessibility_service_config.xml` |
| A2 | No key-event filtering | FIXED | config flags removed; `onKeyEvent` deleted from `IslandOverlayService` |
| A3 | Event types and flags minimal | PASS | two window event types, `flagRetrieveInteractiveWindows` only, no gestures, no touch exploration |
| A4 | `android:description` matches the disclosure | FIXED | `accessibility_service_description` now lists 3 uses, no Back/keys |
| A5 | In-app disclosure, separate, names the API, data, use, sharing, Agree / Not now | FIXED copy | `AccessibilityDisclosureSheet`: added full-screen hiding, window type/position/size and system-window titles, island gestures, screenshot handled by Android; removed Back and "button presses" |
| A6 | Dismiss (Back, outside tap, Not now) is never consent | PASS | `AppSheet.onDismiss` logs `declined` and opens nothing |
| A7 | Every route to Accessibility settings passes the disclosure | PASS | `PermissionUtils.openAccessibilitySettings` is called only from the sheet's `onAgree` (setup, Home Fix banner, activation card, Overlay row) |
| A8 | Every route to Notification access passes a disclosure | FIXED | Notification settings › Reconnect notification access opened Settings directly; now shows the `notificationAccessItem` sheet. The Quick controls "Notifications" action opened the Notification access page; it now pulls down the shade |
| A9 | Runtime permissions preceded by a disclosure | FIXED | Call settings requested Phone + Contacts on open with no disclosure; now one `PermissionExplanationSheet` per group, then the system dialog |
| A10 | Contacts minimised | FIXED | Quick controls favourites use the system contact picker (`ACTION_PICK` on `Phone.CONTENT_URI`, one-time grant); the whole-address-book query `ActionIslandRepository.contacts()` is deleted. `READ_CONTACTS` remains only for caller-ID lookups |
| A11 | Unused permissions removed | FIXED | `FOREGROUND_SERVICE`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `BLUETOOTH_SCAN`, `VIBRATE`, `FLASHLIGHT`; `BLUETOOTH` capped at `maxSdkVersion=30` |
| A12 | Battery: settings list, not the one-tap dialog | PASS | `PermissionUtils.openBatteryOptimizationSettings` uses `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` |
| A13 | No SMS, Call Log, location, exact alarm, `QUERY_ALL_PACKAGES` | PASS | none declared |
| A14 | Console Accessibility declaration + video | OWNER-ACTION | text and storyboard below |
| A15 | Play listing mentions the Accessibility API use | OWNER-ACTION | add the listing sentence below |
| A16 | Privacy policy URL in the listing and in the app | OWNER-ACTION | the in-app link comes from Remote Config (`privacy_policy_url`); make sure it is set and lists the same data |
| A17 | Merged `FOREGROUND_SERVICE` + `SystemForegroundService` from `androidx.work:work-runtime` (Ads SDK) | FIXED | removed in the main manifest with `tools:node="remove"`; release merged manifest has neither (verified); the app runs no foreground or expedited work |

Known unused code: `PrivacyRespectDialog` (`ui/dialogs/SetupDialogs.kt`) says "We never read ... chats" and "Everything is processed on your device". Both are false with Notification access and Firebase/AdMob. It is not shown anywhere; do not wire it up without fixing the copy.

## 4. Play Console: Accessibility declaration (copy-ready)

> **D-109 (2026-12-21): OWNER ACTION — re-submit this declaration.** The text below now includes the foreground-source hiding (Use 2) and the Home / Power-menu island gestures (Use 3). Update the Console free text and the listing sentence, and add one shot to the video: open the Play Store during a download, the island hides; go Home, it returns.

- **Q1 Why does your app need the Accessibility Services API?** App functionality.
- **Q2 Do you collect and/or share personal or sensitive data using the accessibility capabilities?** No. The package name and window information are used in memory on the device to show or hide the island. They are never stored, logged or transmitted.
- **Free text (if asked):** "Blur Notch draws a Dynamic Island around the front camera. It is not an accessibility tool and does not set isAccessibilityTool. It uses the AccessibilityService API for three user-facing features: (1) a TYPE_ACCESSIBILITY_OVERLAY window so the island can appear above other apps, the status bar and the lock screen; (2) window-change events and getWindows(), reading only the package name of the app in front and the type, bounds and system-window title of on-screen windows, to hide the island on the notification shade, system and permission screens, full-screen apps, and apps the user picks in Hide in apps, and to hide a live activity, call or song while the user is in the app that posts it; (3) performGlobalAction (back, home, recents, notification shade, quick settings, power dialog, lock screen, screenshot) only when the user taps that Quick controls shortcut or uses an island gesture they assigned to it. It does not read node text, filter key events, perform gestures, act autonomously, or store or share any data. A separate in-app disclosure with Agree and Not now is shown before every visit to Android's Accessibility settings."
- **Play listing sentence:** "Blur Notch uses Android's AccessibilityService API to draw the island above other apps, hide it on system and full-screen screens or while you are in the app it is showing, and run the Quick controls shortcuts and island gestures you choose. It does not read your screen content or what you type, and it does not collect or share data through this API."

## 5. Video storyboard (about 75 s, unlisted YouTube, captions on)

1. **0-5 s** Fresh install. Open Blur Notch from the launcher. Caption: "Blur Notch: a Dynamic Island around your camera."
2. **5-15 s** Onboarding to "Allow permissions". Tap the **Accessibility service** row.
3. **15-35 s** The "Accessibility Service API" disclosure opens. Scroll slowly from top to bottom so every line is readable: the 3 uses, the data list, the "never" list, how it is used and shared, Your choice.
4. **35-42 s** Decline path: tap **Not now**. The row still says Allow and the app keeps working. Tap the row again: the disclosure appears again.
5. **42-52 s** Consent path: tap **Agree**. Android Accessibility settings opens. Installed apps › Blur Notch › turn on › Allow in Android's dialog. Return to the app.
6. **52-70 s** The features that use the API:
   - The island appears around the camera over the home screen and another app.
   - Pull down the notification shade: the island steps aside. Play a full-screen video: it hides.
   - Add an app in Hide in apps and open it: no island.
   - Long press the island to open Quick controls; tap Lock screen.
   Caption: "Only these features use the API. Nothing is read from the screen, and nothing is stored or shared."
7. **70-75 s** Settings › Accessibility › Blur Notch › turn off. Caption: "You can turn it off at any time."

Record on a phone with the release build, with no debug overlays.

## 6. Permissions and Data safety

Data safety answers: Contacts, Phone/calls, Notifications content, Calendar, Installed apps and window info are **processed on device, not collected**. Collected: app activity, crash logs and device IDs (Firebase, with Google), advertising ID (AdMob, with Google, UMP consent), purchase history (Play Billing).

| Permission | Class | Used for | Asked | Justification (Console / Data safety) |
|---|---|---|---|---|
| `BIND_ACCESSIBILITY_SERVICE` (service) | Special | Island overlay, hide rules, Quick controls actions | `AccessibilityDisclosureSheet` → Settings | Section 4 |
| `BIND_NOTIFICATION_LISTENER_SERVICE` (service) | Special | Notifications, music and app calls in the island; replies and actions | `notificationAccessItem` sheet → Settings | "Shows the user's notifications inside the island on the device; content is not stored after dismissal or uploaded." |
| `BIND_SCREENING_SERVICE` (role) | Role | Rejects numbers the user blocked | Setup row sheet → role request | Optional; only user-blocked numbers |
| `SYSTEM_ALERT_WINDOW` | Special | After-call screen above other apps | Setup row sheet → Settings | Own screens only |
| `READ_PHONE_STATE`, `CALL_PHONE`, `ANSWER_PHONE_CALLS` | Dangerous | Call island, answer or end from it, call back | Setup row or Call settings sheet → system dialog | No call log or SMS; calls never recorded |
| `READ_CONTACTS` | Dangerous | Caller name and photo (`PhoneLookup` for the calling number), email for Send email | Setup row or Call settings sheet → system dialog | On-device lookup of one number; never copied or uploaded |
| `READ_CALENDAR` | Dangerous | Next event in the idle island | When the user turns on "Date and next event" (subtitle says it needs calendar access), or setup row sheet | On device only |
| `BLUETOOTH_CONNECT` | Dangerous | Earbud name and battery | Setup row sheet | On device only |
| `POST_NOTIFICATIONS` | Dangerous | Call-back reminders, status alerts | Setup row sheet; after-call reminder | No promotional notifications |
| `ACCESS_NOTIFICATION_POLICY` | Special | Silent / DND toggle | Setup row sheet → Settings | |
| `WRITE_SETTINGS` | Special | Brightness and rotation controls | Setup row sheet → Settings | |
| `BLUETOOTH` (≤ API 30), `ACCESS_WIFI_STATE`, `ACCESS_NETWORK_STATE`, `NFC`, `READ_SYNC_SETTINGS`, `WRITE_SYNC_SETTINGS`, `MODIFY_AUDIO_SETTINGS` | Normal | Quick controls tile states and toggles | Install time | |
| `RECEIVE_BOOT_COMPLETED` | Normal | Rebind the services after reboot or update | Install time | |
| `INTERNET` | Normal | Firebase, AdMob, Remote Config, Billing; opt-in Online lyrics (lrclib.net: song title, artist, length only; D-141) | Install time | |
| `<queries>` launcher intent + WhatsApp packages | Package visibility | Hide in apps and Quick controls app shortcuts (user picks apps); WhatsApp actions on the after-call screen | none | Not `QUERY_ALL_PACKAGES`; installed-app list stays on the device |

Removed in D-94: `FOREGROUND_SERVICE`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `BLUETOOTH_SCAN`, `VIBRATE`, `FLASHLIGHT` (no code used them). Debug-only `FOREGROUND_SERVICE_SPECIAL_USE` and `USE_FULL_SCREEN_INTENT` stay in `src/debug` and never reach release.

Favourite contacts picked before D-94 keep their stored photo URI; without `READ_CONTACTS` the avatar falls back to initials.
