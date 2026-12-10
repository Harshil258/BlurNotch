---
title: Debug a notification payload
summary: Trace why a real notification shows (or does not show) a given island, using the debug JSONL recorder, adb pull and IslandEngine logcat.
tags: [workflow, notifications, debug, payload, adb]
---
# Debug a notification payload

**TL;DR:** Debug builds write every posted/removed notification (all extras) to `files/island_debug/notifications.jsonl`. Reproduce, pull the file, read the exact payload, then fix the classifier/mapper - never guess payload shapes.

## Steps

1. Build and install a **debug** APK ([BUILD_AND_VERIFY](BUILD_AND_VERIFY.md)). The recorder returns early when `BuildConfig.DEBUG` is false.
2. Clear old data (optional): `a shell rm /sdcard/Android/data/com.blur.notch.notificationbar/files/island_debug/notifications.jsonl`
3. Reproduce the notification (real app, Clock timer, or `cmd notification post`).
4. Pull (Git Bash needs `MSYS_NO_PATHCONV=1`, see [EMULATOR_AND_DEVICE_TESTING](EMULATOR_AND_DEVICE_TESTING.md)):
   ```bash
   a pull /sdcard/Android/data/com.blur.notch.notificationbar/files/island_debug/notifications.jsonl .
   ```
   Big files rotate to `notifications.old.jsonl` - pull both.
5. Read the lines for your package: `grep '"pkg":"com.google.android.deskclock"' notifications.jsonl`. Fields: `event` (posted/removed), `key`, `pkg`, `channel`, `category` (if set), `ongoing`, `flags`, `groupKey`, `isGroupSummary`, `actions`, `extras` (template, title, text, chronometer...). Sample: `docs/02-design-reference/evidence/notification-samples/emulator_clock_timer_and_shell_2026-11-18.jsonl`.
6. Watch decisions live: `a logcat -s IslandEngine` (classify / queue / engine_trace lines; metadata only, no bodies).
7. Find where it goes wrong:

| Symptom | Look in |
|---|---|
| Nothing on the island | `data/notification/NotificationEventPolicy.kt` (IGNORED?), listener gates in `service/IslandNotificationListener.kt`, blocked-apps prefs |
| Shows as a plain notification, should be a live activity | `data/liveactivity/NotificationLiveActivityMapper.kt`, `data/notification/ClockNotificationClassifier.kt`, `ReferenceRecordingNotificationCatalog.kt` |
| Wrong design for the activity | `ui/components/IslandPresentationMapper.kt` |
| Preview repeats / never repeats | `NotificationReplayGuard.kt`, `IslandSuppressionTombstoneRegistry.kt`, `isNewChatMessage` in `IslandBehaviorEngine.kt` |
| Activity loses to a queued notification (or vice versa) | `LiveActivitySurfacePolicy.kt`, `LiveActivityPrioritizer.kt` |

8. Fix in the pure policy/mapper, add or extend the matching unit test in `app/src/test/...` (do not run it unless asked), build once.
9. Record the payload fact in [FACTS](../FACTS.md) (e.g. F-079 Android 17 Clock timer shape).

## Debug poster (D-85)

Debug builds ship a payload poster, `app/src/debug/java/com/blur/notch/notificationbar/debug/DebugNotificationPoster.kt` (never in release). It posts every notification shape the island must handle, on channels it creates on demand (`d85_high`, `d85_default`, `d85_low`, `d85_burst_a/b/c`). Every post is tagged `d85:<pkgTag>:<kind>:<n>`. The receiver is guarded by `android.permission.DUMP`, which only adb shell (and the system) holds.

**Prerequisites**
- `a shell pm grant com.blur.notch.notificationbar android.permission.POST_NOTIFICATIONS` (Android 13+).
- Launch the app once after install (a stopped package gets no broadcasts).
- The listener drops the app's own package (`IslandNotificationListener`, own-package filter). Debug builds must let posts whose tag starts with `d85:` through; until that lands the poster only fills the shade.

**Command**
```bash
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind <kind> [--ei count N] [--es pkgTag X]
```
- `-p` is required: without a package the broadcast is implicit and never reaches a manifest receiver.
- `count`: number of separate posts 250 ms apart (max 20); for `messaging*` the number of messages in the one conversation; for `burst`/`flood` the number of posts.
- `pkgTag`: label that stands in for a source app; it goes into the tag and the sub text.
- Watch it: `a logcat -s D85Poster` (posts, failures, action taps with reply length only).

| Kind | Shape |
|---|---|
| `bigtext` | BigTextStyle |
| `bigpicture` | BigPictureStyle with a generated 1024x512 bitmap, large icon |
| `inbox` | InboxStyle, 5 lines, `number=5`, category email |
| `messaging` | MessagingStyle 1:1 (Person with icon on API 28+), Reply action |
| `messaging_group` | MessagingStyle, `EXTRA_IS_GROUP_CONVERSATION`, title "Family", 3 senders with icons, reply choices |
| `messaging_image` | MessagingStyle, last message carries `image/png` data via `D85FileProvider` |
| `media` | MediaStyle bound to a live `MediaSession` (play/pause works), prev/pause/next |
| `call_incoming` / `call_ongoing` / `call_screening` | CallStyle on API 31+ (full-screen intent so Android accepts it); below 31 or if rejected, category call with Answer/Decline/Hang up actions |
| `progress` | Determinate 0-100 %, update every 500 ms, ONLY_ALERT_ONCE, then "Download complete" |
| `progress_indeterminate` | Indeterminate ongoing progress |
| `custom_remoteviews` | DecoratedCustomViewStyle with a custom layout and no title/text extras |
| `secret` | VISIBILITY_SECRET |
| `private_public_version` | VISIBILITY_PRIVATE + publicVersion "Messages / New message" |
| `low_importance` | IMPORTANCE_LOW channel |
| `foreground_service_like` | Ongoing LOW, category service (no real FLAG_FOREGROUND_SERVICE: only `startForeground` sets it) |
| `actions3` | Message with Reply (choices) + Mark read + Archive (semantic actions, API 28+) |
| `actions5` | Reply, Mark read, Archive, Snooze, Delete |
| `otp` | "Your code is 482913" |
| `chat_false_payment` | Chat "see you in 2 hours, sent to mom" (must not classify as payment) |
| `long_text` | 2000 chars, Arabic/Hebrew/Devanagari + emoji, BigText |
| `burst` | N posts (default 8) within 5 s from 3 channels: Family group and Alex 1:1 re-post the same key with more messages, promos are new keys |
| `flood` | N LOW posts (default 50), 220 ms apart (Android sheds > ~5 posts/s and caps an app at 50 live notifications) |
| `cancel_all` | Stops pending posts, releases the media session, cancels every `d85:` notification |

Action buttons go to `DebugActionReceiver`, which logs and cancels that post (media buttons do not cancel). Scenario scripts: [D85_SCENARIO_QA](../03-parity-and-qa/D85_SCENARIO_QA.md).

**Examples**
```bash
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind bigtext
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind bigpicture
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind inbox
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind messaging --ei count 3
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind messaging_group
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind messaging_image
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind media
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind call_incoming
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind call_ongoing
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind call_screening
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind progress
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind progress_indeterminate
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind custom_remoteviews
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind secret
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind private_public_version
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind low_importance
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind foreground_service_like
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind actions3
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind actions5
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind otp
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind chat_false_payment
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind long_text
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind burst --ei count 8
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind flood --ei count 50
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind bigtext --ei count 5 --es pkgTag mail
a shell am broadcast -a com.blur.notch.DEBUG_POST -p com.blur.notch.notificationbar --es kind cancel_all
```

## Don't

- Don't log titles/bodies (privacy); the recorder is debug-only by design.
- Don't commit pulled `notifications.jsonl` from a personal device.
