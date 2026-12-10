# Play Console permission declarations

Copy-ready answers for the Play Console forms, matching what the app shows in its in-app disclosures (`PermissionScreen.kt`, D-75). Keep all three in sync: code, in-app text, and these answers.

## Accessibility API (Policy: "Use of the AccessibilityService API")

Superseded by [PLAY_POLICY_ACCESSIBILITY.md](PLAY_POLICY_ACCESSIBILITY.md) (D-94): key-event filtering and Back handling were removed, so the older D-84 answers that mentioned them were removed and must not be resubmitted. Use the declaration text, listing sentence and video storyboard there.

## Notification listener
No declaration form. The in-app disclosure lists notification title, text, icon, actions, media details and call notifications, and says content is not stored or uploaded.

## REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
Not declared (removed in D-94). The app opens the battery optimization settings list, which needs no permission.

## Phone: READ_PHONE_STATE, CALL_PHONE, ANSWER_PHONE_CALLS
- No call-log or SMS permissions are requested, so no Call log/SMS declaration is needed.
- Use: show call state in the island, answer and end calls from it, and call back from the after-call screen.

## READ_CONTACTS
- Caller name and photo for the calling number (`PhoneLookup`), and the email address for "Send email". Read on-device only; nothing is uploaded.
- Quick controls favourites use the system contact picker and do not need this permission (D-94).
- Data safety: "Contacts: accessed, not collected" (on-device processing that never leaves the device is not "collected").

## Call screening role
- Optional. It rejects only numbers the user blocked on the after-call screen.

## SYSTEM_ALERT_WINDOW
- Shows the app's own after-call screen above other apps when a call ends.

## Data safety form summary
| Data | Collected | Shared | Notes |
|---|---|---|---|
| App activity, crash logs, device IDs | Yes (Firebase Analytics, Crashlytics) | Yes, with Google | Analytics consent screen |
| Advertising ID | Yes (AdMob) | Yes, with Google | UMP consent |
| Contacts, calls, notifications, calendar | No | No | Processed on-device only |
| Purchase history | Yes (Play Billing) | No | |

## Optional permissions (requested in context)
- BLUETOOTH_CONNECT: earbud name and battery.
- READ_CALENDAR: next event in the idle island.
- Do Not Disturb access: the silent toggle.
- WRITE_SETTINGS: brightness and rotation controls.
- POST_NOTIFICATIONS: call-back reminders and status alerts.
