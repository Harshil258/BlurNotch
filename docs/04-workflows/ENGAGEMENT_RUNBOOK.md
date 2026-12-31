# BlurNotch Engagement Campaign Runbook

For sending optional, opt-in tips and updates via Firebase Cloud Messaging (FCM) to **BlurNotch** (`com.blur.notch.notificationbar`).

## Hard Rules
- **BlurNotch Firebase project only.** Never use any other app's project ID, service account, or credentials.
- **No secrets in git.** Service-account JSON keys live outside every repository (for example `~/.secrets/blurnotch-fcm.json`).
- **Send-only IAM role.** Create a custom role containing only `cloudmessaging.messages.create`.
- **Never send campaigns from the Firebase console.** Use the script/API targeting data messages only so client caps, quiet hours, and opt-in checks stay enforced.
- **Respect caps:** default `1/day`, `3/week` (hard-enforced in `EngagementPolicy`: `2/day`, `5/week`, quiet `21:00–09:00` minimum `22:00–08:00`).
- **Test first:** always send to topic `nx_test` on a debug build before any live topic.
- **Owner approval required** for every live campaign send.
- **Sales messages (`type=offer|reward`)** are delivered as low-importance notifications only, never as an overlay island card over other apps.

## Topics
Users only join topics after turning on **Offers and tips** (OFF by default in Notifications settings).

| Topic | Who joins |
| :--- | :--- |
| `nx_all` | Everyone opted in |
| `nx_free` | Non-Pro users opted in |
| `nx_pro` | Active Pro users opted in (never receives `offer`/`reward`) |
| `nx_setup_pending` | Core permissions/onboarding incomplete |
| `nx_inactive` | 3+ days since last app open |
| `nx_test` | Debug builds opted in |

## FCM Data Payload Schema (data messages only — no `notification` block)
```json
{
  "message": {
    "topic": "nx_test",
    "data": {
      "nx_id": "2027_01_quick_controls_tip",
      "type": "tip",
      "title": "Try Quick Controls",
      "body": "Pin toggles, apps, and contacts one tap away.",
      "button": "Open",
      "dest": "quick_control"
    }
  }
}
```
Allowed `type`: `tip`, `news`, `offer`, `reward`.  
Allowed `dest`: `home`, `premium`, `quick_control`, `call_settings`, `sound_settings`, `music_settings`, `notification_settings`, `style_studio`, `feedback` (anything else falls back to `home`; URLs are never opened).  
Length limits enforced on-device: `nx_id ≤ 40`, `title ≤ 40`, `body ≤ 90`, `button ≤ 18`.

## Remote Config Parameter: `engagement_config`
Optional JSON string; missing = defaults, broken JSON = silent (`enabled = false`):
```json
{
  "enabled": true,
  "dailyCap": 1,
  "weeklyCap": 3,
  "quietStartHour": 21,
  "quietEndHour": 9,
  "rules": [
    { "id": "setup", "condition": "setup_pending", "dest": "home", "minDays": 1, "cooldownDays": 3, "enabled": true },
    { "id": "controls", "condition": "not_visited", "dest": "quick_control", "minDays": 3, "cooldownDays": 7, "enabled": true },
    { "id": "back", "condition": "inactive", "dest": "home", "minDays": 3, "cooldownDays": 5, "enabled": true },
    { "id": "plans", "condition": "offer", "dest": "premium", "minDays": 14, "cooldownDays": 14, "enabled": true }
  ]
}
```

## Test Send Checklist
1. Export `GOOGLE_APPLICATION_CREDENTIALS=/path/outside/repo/blurnotch-fcm.json`.
2. Send once to `nx_test` with a unique `nx_id`.
3. Confirm receipt on debug emulator (with **Offers and tips** enabled).
4. Re-send the same `nx_id` and confirm it is **ignored** (deduplicated).
5. Turn **Offers and tips** OFF and confirm the device unsubscribes and shows nothing.
6. Verify tap opens the exact `dest` screen from a cold start (killed app).

## Privacy Policy / Data Safety Draft (Owner Action)
- **App functionality / Analytics:** Firebase Analytics logs anonymous interaction events (`nx_nudge_shown`, `nx_nudge_opened`, `nx_nudge_dismissed`, `nx_offers_switch`) with no personal content or phone numbers.
- **Push notifications (Optional, opt-in):** When the user turns on "Offers and tips", BlurNotch registers an FCM device token and subscribes to anonymous preference topics (`nx_all`, `nx_free`/`nx_pro`, `nx_setup_pending`, `nx_inactive`). Turning the switch off immediately unsubscribes from all topics and cancels pending campaign messages.
