---
title: Emulator and device testing
summary: Exact adb commands for the Fold emulator - install, permissions, light mode, notifications, timers, charging, ringer, fold, screenshots, recordings, playground states. Never automate on the owner's phone.
tags: [workflow, emulator, adb, testing, device]
---
# Emulator and device testing

**TL;DR:** Use `emulator-5556` (AVD `Pixel_10_Pro_Fold`). NEVER automate on the owner's phone `1A291FDEE004WJ`; install there only when the owner asks. Grant accessibility + listener + overlay, then trigger states with the commands below. States the emulator cannot produce -> debug playground.

## 0. Shell setup (Git Bash)

```bash
export MSYS_NO_PATHCONV=1                      # stops Git Bash mangling /sdcard paths
ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
S=emulator-5556                                 # never 1A291FDEE004WJ for automation
P=com.blur.notch.notificationbar
a(){ "$ADB" -s $S "$@"; }
```
PowerShell: `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s emulator-5556 <args>`.

## 1. Install and grant

```bash
a install -r app/build/outputs/apk/debug/app-debug.apk
a shell settings put secure enabled_accessibility_services $P/com.blur.notch.notificationbar.service.IslandOverlayService
a shell settings put secure accessibility_enabled 1
a shell cmd notification allow_listener $P/com.blur.notch.notificationbar.service.IslandNotificationListener
a shell appops set $P SYSTEM_ALERT_WINDOW allow
a shell cmd uimode night no                     # light mode = clean island edges for measuring
```
If the island does not appear: check `a shell settings get secure enabled_accessibility_services` contains the service, then `a logcat -s IslandEngine`.

## 2. Trigger states

| State | Command |
|---|---|
| Notification | `a shell cmd notification post -t "Title" tag1 "Body"` (new tag = new item) |
| Running timer (90 s) | `a shell am start -a android.intent.action.SET_TIMER --ei android.intent.extra.alarm.LENGTH 90 --ez android.intent.extra.alarm.SKIP_UI true` |
| Firing timer / alarm | Let a short timer run out (e.g. LENGTH 5) |
| Charging alert | `a shell dumpsys battery set level 53; a shell dumpsys battery unplug; sleep 3; a shell dumpsys battery set ac 1` then `a shell dumpsys battery reset` |
| Silent / Ring alert | `a shell cmd audio set-ringer-mode SILENT` then `... NORMAL` |
| Fold / unfold | `a emu fold` / `a emu unfold` |
| Hotspot, Bluetooth | Toggle in emulator settings by hand (system setting change; ask the owner first) |
| Face ID, torch card, large ringer, AirPods, music | Not reliable on emulator -> playground (section 4) or the in-app Live tab |

## 3. Capture

| What | Command |
|---|---|
| Screenshot (phone) | `a exec-out screencap -p > shot.png` |
| Screenshot (Fold: pick the active display) | `a shell dumpsys SurfaceFlinger --display-id` to list ids, then `a exec-out screencap -d <id> -p > shot.png` (id used in past sessions: 4619827551948147201, unverified elsewhere) |
| Burst for a transient alert | 6 screenshots 250 ms apart; keep the widest island frame |
| Screen recording | `a shell screenrecord --bit-rate 20000000 --time-limit 8 /sdcard/x.mp4` then `a pull /sdcard/x.mp4 .` |
| Size log from a recording | `python tools/island_parity/meas.py x.mp4 out_prefix fold|unfold` |
| Notification payloads | see [DEBUG_NOTIFICATION_PAYLOAD](DEBUG_NOTIFICATION_PAYLOAD.md) |

## 4. Debug playground (any IslandDemoState)

```bash
a shell am start -n $P/com.blur.notch.notificationbar.playground.DynamicIslandPlaygroundActivity --es gallery_state TimerExpanded
a shell am start -n $P/com.blur.notch.notificationbar.playground.DynamicIslandPlaygroundActivity --ez scenario_sheet true
a shell am start -n $P/com.blur.notch.notificationbar.playground.DynamicIslandPlaygroundActivity --ez start_overlay true
```
`gallery_state` takes any name from the `IslandDemoState` enum ([STATE_CATALOG](../STATE_CATALOG.md)); unknown names fall back to `Idle`. The gallery forces reduced motion (static frames). Debug builds only.

## 5. Rules

- Never use the owner's phone for automation. Never use it at all unless asked; then `"$ADB" -s 1A291FDEE004WJ install -r app/build/outputs/apk/debug/app-debug.apk` only.
- No device re-check unless the owner asks.
- Put captures in your scratchpad, not the repo. Copy only small, final evidence (sheets, CSVs) to `docs/02-design-reference/evidence/`.
- A device check is the only thing that turns "code done" into PASS.
