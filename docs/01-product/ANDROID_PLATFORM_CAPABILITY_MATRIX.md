---
title: Android platform capability matrix
summary: Which Dynamic Island features Android can observe directly (A), only via notifications (B) or not at all, with risks.
tags: [product, android, feasibility, platform]
---
# Android Platform Capability Matrix — Dynamic Island features

**TL;DR:** Use before promising a feature: category A = public API, B = notification listener only, others = not observable. Items marked (verify) are unconfirmed.

App: `com.blur.notch.notificationbar`, minSdk 24, targetSdk 36. Written 2026-11-16 from Android platform knowledge;
items marked **(verify)** should be confirmed against developer.android.com before shipping.

**Categories**
- **A** — public API/broadcast/callback observes it directly.
- **B** — only observable by reading other apps' notifications (`NotificationListenerService`) or needs that
  app's cooperation.
- **C** — restricted: system/hidden API, privacy-gated, or impossible for a third-party app.

## 0. Prerequisites (apply to every row)

| Need | API | Notes |
|---|---|---|
| Draw over everything | `SYSTEM_ALERT_WINDOW` + `TYPE_APPLICATION_OVERLAY` (API 26+; `TYPE_PHONE` below) | Settings grant via `ACTION_MANAGE_OVERLAY_PERMISSION`. Alternative: `AccessibilityService` + `TYPE_ACCESSIBILITY_OVERLAY` (draws over status bar, but Play policy restricts non-accessibility use). |
| Read other apps' notifications | `NotificationListenerService` (API 18+) | User grant in Notification access. Android 13+: sideloaded APKs hit "Restricted settings" until the user allows them in App info (verify). |
| Stay alive | Foreground service; Android 14+ needs a declared `foregroundServiceType` (e.g. `specialUse`) | The listener service is system-bound and survives without FGS; the overlay host usually needs one. |
| Cutout geometry | `DisplayCutout.getBoundingRects()` (API 28), `getCutoutPath()` (API 31) | Below API 28: no cutout info → centre on screen. |
| Platform analogue | Android 16 "Live Updates": `Notification.ProgressStyle` + promoted ongoing notifications (API 36) (verify) | Apps that adopt this post exactly the data an island needs; read them via the listener (B). |

## 1. Matrix

| Feature | A — public API | B — notification signal | C — restricted / why | Min SDK caveats |
|---|---|---|---|---|
| **Music / media** | `MediaSessionManager.getActiveSessions(listenerComponent)` + `addOnActiveSessionsChangedListener`; then `MediaController.getMetadata()` (title, artist, art), `getPlaybackState()` (position, speed → interpolate progress), `transportControls` for play/pause/skip | `Notification.MediaStyle`, `EXTRA_MEDIA_SESSION` token | Needs the notification-listener grant to call `getActiveSessions` from a third-party app (that is the gate, not a hidden API) | API 21+; fine at 24 |
| **Timer / stopwatch** | Own timers only (`AlarmManager`, `Chronometer`) | Clock app ongoing notification: `when` + `EXTRA_SHOW_CHRONOMETER`, `EXTRA_CHRONOMETER_COUNT_DOWN` (API 24), category `CATEGORY_STOPWATCH` (API 30, verify) / `CATEGORY_ALARM`; title text | No public API to read another app's timers | Countdown flag API 24 = minSdk OK |
| **Maps directions** | — | Navigation app ongoing notification: `CATEGORY_NAVIGATION` (API 30, verify), big text/title (next turn, distance), large icon (maneuver arrow); Android 16 `ProgressStyle` segments (verify) | Google Maps route data has no public API; parsing is per-app string scraping, locale-fragile | Category constant API 30; else match package `com.google.android.apps.maps` |
| **Calls — incoming / outgoing / ongoing (carrier)** | `TelephonyManager` call state: `TelephonyCallback.CallStateListener` (API 31) / `PhoneStateListener` (<31) with `READ_PHONE_STATE`; `ACTION_PHONE_STATE_CHANGED` | Dialer `Notification.CallStyle` (API 31) / `CATEGORY_CALL`; `EXTRA_CALL_PERSON`, chronometer `when` for duration | Caller number needs `READ_CALL_LOG`; answering/ending requires `ANSWER_PHONE_CALLS` (API 26) / `TelecomManager.endCall` (API 28, deprecated 29); full call control only as default dialer (`InCallService`) | Split 24–30 vs 31+ |
| **Calls — VoIP (WhatsApp, Telegram…)** | Only if the app uses self-managed `ConnectionService` *and* you are the default dialer — effectively no | `CallStyle` (API 31) / `CATEGORY_CALL` + `FLAG_ONGOING_EVENT`; actions = answer/decline `PendingIntent`s (can be fired from the island) | Call audio/state of other apps not exposed | `CallStyle` API 31; fall back to category + package heuristics |
| **Bluetooth accessory connect** | `BluetoothDevice.ACTION_ACL_CONNECTED/DISCONNECTED`, `BluetoothA2dp`/`BluetoothHeadset` `ACTION_CONNECTION_STATE_CHANGED`; device name/class | — | API 31+: `BLUETOOTH_CONNECT` runtime permission required to get name/receive | Permission split at 31 |
| **Bluetooth battery** | BLE devices exposing Battery Service (GATT 0x180F) — needs a GATT connection you own | Some OEM companion apps post battery notifications | `BluetoothDevice.ACTION_BATTERY_LEVEL_CHANGED` + `EXTRA_BATTERY_LEVEL` and `getBatteryLevel()` are **hidden/@SystemApi**. The broadcast string `android.bluetooth.device.action.BATTERY_LEVEL_CHANGED` is still delivered to dynamically registered receivers on many builds (verify per OEM) — treat as best-effort | Hidden-API policy applies to methods, not to receiving a broadcast string |
| **Face ID → biometrics / face unlock** | Device-unlock moment only: `Intent.ACTION_USER_PRESENT` (register at runtime), `KeyguardManager.isDeviceLocked()`; your own `BiometricPrompt` result | — | Biometric events of the system keyguard or other apps are not exposed (`BiometricManager` reports only capability). Cannot show a "scanning face" state from real data — only animate on `USER_PRESENT` | `ACTION_USER_PRESENT` not manifest-receivable since API 26 → dynamic receiver in the FGS |
| **Shazam / music recognition** | Own recognition only (record mic + third-party fingerprint SDK) | Shazam's ongoing/result notification (auto-Shazam); Pixel "Now Playing" posts a notification (package `com.google.intelligence.sense`, verify) | No public recognition API; Pixel Now Playing data is private | — |
| **Personal hotspot / tethering** | — | Tethering system notification ("Hotspot on", N devices) from `com.android.settings`/systemui (OEM-specific) | `WifiManager.WIFI_AP_STATE_CHANGED_ACTION` ("android.net.wifi.WIFI_AP_STATE_CHANGED") and `TetheringManager` are hidden/@SystemApi; connected-client count not exposed. Broadcast string often still received dynamically (verify) | — |
| **Voice memo / mic recording** | `AudioManager.registerAudioRecordingCallback` (API 24) + `getActiveRecordingConfigurations()` → "someone is recording" + source; `isClientSilenced()` (API 29); `AudioManager.MODE_IN_COMMUNICATION` for calls | Recorder app's ongoing notification for name/duration | Package of the *other* recording app is not exposed to non-system apps (anonymized); privacy indicator (API 31) is system-only | Callback API 24 = minSdk OK |
| **Flashlight** | `CameraManager.registerTorchCallback` → `onTorchModeChanged(cameraId, enabled)`; toggle via `setTorchMode` | — | Brightness level control `turnOnTorchWithStrengthLevel` API 33 | API 23+ |
| **Live sports (FotMob etc.)** | — | App's ongoing match notification (title = teams, text = score, chronometer = minute); Android 16 promoted/`ProgressStyle` if adopted | No score API; per-app parsing | — |
| **Flights (Flighty)** | — | Flight-tracker ongoing notifications (gate, delay, ETA). Flighty is iOS-first; Android availability unconfirmed (Estimate) — target any tracker / airline app | Per-app parsing | — |
| **Notes / Shelf (quick items)** | Own data store; drag-and-drop into the island window (`View.OnDragListener`, API 24 cross-app DnD); share-target intent | — | Background clipboard read blocked since API 29 (only focused app / default IME) → no automatic "copied" shelf; clipboard toast is system UI (API 33) | DnD between windows API 24 |
| **Screen recording** | Own: `MediaProjection`. Detect *your* windows being recorded: `WindowManager.addScreenRecordingCallback` (API 35); screenshots of your activity: `Activity.registerScreenCaptureCallback` (API 34) | System recorder ongoing notification (`com.android.systemui`, OEM recorders) | Cannot detect another app recording the whole screen | Callbacks only 34/35+ |
| **Charging** | `ACTION_POWER_CONNECTED/DISCONNECTED` (runtime-registered), sticky `ACTION_BATTERY_CHANGED` (`EXTRA_LEVEL`, `EXTRA_SCALE`, `EXTRA_PLUGGED`, `EXTRA_STATUS`), `BatteryManager.isCharging()` (API 23), `BATTERY_PROPERTY_CURRENT_NOW` for fast-charge hint; `computeChargeTimeRemaining()` (API 28) | — | Charging wattage not standard (OEM extras) | Fine at 24 |
| **Ringer / silent mode** | `AudioManager.RINGER_MODE_CHANGED_ACTION` + `getRingerMode()`; DND via `NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED` + `getCurrentInterruptionFilter()` | — | Changing DND requires `ACCESS_NOTIFICATION_POLICY` grant | Fine at 24 |
| **Downloads** | Own `DownloadManager` (`ACTION_DOWNLOAD_COMPLETE` is delivered only to the enqueuing app since API 24); query `COLUMN_BYTES_DOWNLOADED_SO_FAR` for own IDs | Other apps' progress notifications: `EXTRA_PROGRESS`, `EXTRA_PROGRESS_MAX`, `EXTRA_PROGRESS_INDETERMINATE`, `CATEGORY_PROGRESS`; Play Store / Chrome download notifications | Cannot query other apps' `DownloadManager` rows | Fine at 24 |

## 2. Generic notification → island mapping (B rows)

One parser covers most B rows; per-package overrides only where strings matter.

| Island field | Notification source |
|---|---|
| Activity kind | `notification.category` → `CATEGORY_CALL/TRANSPORT/NAVIGATION/STOPWATCH/PROGRESS/ALARM`, else `MediaStyle` template, else package allow-list |
| Is live | `FLAG_ONGOING_EVENT` (or `FLAG_FOREGROUND_SERVICE`); Android 16 promoted flag (verify) |
| Title / subtitle | `EXTRA_TITLE`, `EXTRA_TEXT`, `EXTRA_SUB_TEXT`, `EXTRA_BIG_TEXT` |
| Icon / art | `getLargeIcon()`, `smallIcon` (tint with `notification.color`), `EXTRA_PICTURE` |
| Timer | `when` + `EXTRA_SHOW_CHRONOMETER` + `EXTRA_CHRONOMETER_COUNT_DOWN` |
| Progress | `EXTRA_PROGRESS` / `EXTRA_PROGRESS_MAX` / indeterminate |
| Actions | `notification.actions[].actionIntent` — fire from island buttons (answer, pause, skip) |
| Accent / keyline colour | `notification.color` (if not `COLOR_DEFAULT`), else Palette from large icon |
| Ended | `onNotificationRemoved` → T8 collapse |

## 3. Risks

- **Play policy:** `NotificationListenerService` + `SYSTEM_ALERT_WINDOW` + AccessibilityService for non-a11y
  use is review-sensitive; declare the use clearly. AccessibilityService is the riskiest — prefer overlay.
- **OEM differences:** hidden-broadcast rows (BT battery, hotspot) and system notification packages vary.
- **Sensitive content:** Apple says redact sensitive info; respect `Notification.visibility == VISIBILITY_SECRET`
  / `publicVersion` on the lock screen (A — public fields).
- **Battery:** listener callbacks are free; avoid polling. Only `MediaController` position needs
  client-side interpolation from `PlaybackState.position + (elapsedRealtime − lastPositionUpdateTime) × speed`.
