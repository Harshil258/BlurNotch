import json
import os

ARTIFACT_DIR = r"C:\Users\PC\.gemini\antigravity\brain\c9a63d8e-8b91-4385-9fa1-50f5c5b38eb9"

def generate_master_navigation_tree():
    md = """# Goal 5 — Master Application Navigation Tree

## 1. Top-Level Architectural Overview

The Reference Application (`com.dynamicisland.notchscreenview`) implements a hierarchical, multi-activity flow centered around `MainActivity` (hosting a `DrawerLayout`), preceded by a 5-stage first-run onboarding funnel and flanked by 50+ dedicated configuration, modal, and promotional activities.

```
Application Entry (Cold Start / Launcher)
  │
  ├── [SplashActivity]
  │     ├── (First Run & No Language Selected) ────────► [LanguageActivity] (wantNext=true)
  │     │                                                    │
  │     │                                                    ▼
  │     │                                              [DynamicInfoActivity] (Intro Slides / Showcase)
  │     │                                                    │
  │     │                                                    ▼
  │     │                                              [BeginPermissionActivity] / [PermissionActivity]
  │     │                                                    │
  │     │                                                    ▼
  │     │                                              [QuickSetupActivity] (Island Alignment & Calibration)
  │     │                                                    │
  │     │                                                    ▼
  │     ├── (First Run & Permissions Missing) ─────────► [BeginPermissionActivity]
  │     │
  │     └── (Standard Launch / All Granted) ───────────► [MainActivity] (DrawerLayout + Home Hub)
```

---

## 2. Exhaustive Destination & Navigation Directory

### 2.1 First-Launch & Onboarding Funnel
1. **SplashActivity**
   - Transitions to:
     - `LanguageActivity`: when `mbe.selected_language` is empty.
     - `DynamicInfoActivity`: intro slides when language is already set but intro is pending.
     - `BeginPermissionActivity`: when core accessibility or overlay permissions are missing.
     - `MainActivity`: standard cold start when setup is already completed.
   - Dialogs:
     - `dialog_connection_network`: displayed if remote configuration fails or mandatory assets cannot load.
   - Back Behavior:
     - Finishes task immediately; cannot go back.

2. **LanguageActivity**
   - Parameters: `wantNext: Boolean`
   - Destinations:
     - If `wantNext == true`: Navigates to `DynamicInfoActivity` (or `BeginPermissionActivity`).
     - If `wantNext == false` (opened from Settings): Updates locale and calls `finish()`.
   - Back Behavior:
     - If from onboarding: Exits app or remains on splash.
     - If from Settings: Returns to Settings.

3. **DynamicInfoActivity**
   - Role: Multi-card product introduction showcasing notifications, music gestures, call alerts, charging HUD, and battery indicators.
   - Destinations:
     - "Get Started" / "Continue" -> `BeginPermissionActivity` (or `PermissionActivity`).
   - Back Behavior:
     - If `wantBack == true`: Returns to `LanguageActivity`.
     - Otherwise: Exits application.

4. **BeginPermissionActivity / PermissionActivity**
   - Role: Core system permission intake gateway.
   - Permissions Requested:
     - `SYSTEM_ALERT_WINDOW` (Overlay): Via `android.settings.action.MANAGE_OVERLAY_PERMISSION` or `APPLICATION_DETAILS_SETTINGS`.
     - `BIND_ACCESSIBILITY_SERVICE`: Launches `android.settings.ACCESSIBILITY_SETTINGS` (Samsung direct: `com.samsung.accessibility.installed_service`).
     - `BIND_NOTIFICATION_LISTENER_SERVICE`: Launches `android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`.
     - `ROLE_CALL_SCREENING`: Launches `RoleManager.createRequestRoleIntent("android.app.role.CALL_SCREENING")`.
     - Battery Optimization: Intent `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
   - Dialogs:
     - `dialog_privacy_respect`: Privacy and zero-PII assurance explanation before permissions.
     - `dialog_setting_deny`: Instruction dialog when user returns without granting permission.
     - `dialog_all_set`: Celebratory confirmation upon completing all permissions.
     - `dialog_lets_quick_setup`: Prompt to proceed into notch calibration.
   - Destinations:
     - "Next" -> `QuickSetupActivity` (or `MainActivity` if calibration already saved).
   - Back Behavior:
     - Trapped until core permissions granted, or exits app.

5. **QuickSetupActivity**
   - Role: Live island alignment and notch calibration sandbox.
   - Controls: Slider for X position, Y position, width, height, and corner radius.
   - Destinations:
     - "Done" / "Save" -> `MainActivity` (with flags `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`).

---

### 2.2 Main Dashboard & Navigation Drawer (`MainActivity`)

`MainActivity` acts as the master dispatch hub with a scrollable content area, quick feature toggles, and a side `NavigationView` (`nav_view`).

#### A. Island & Geometry Customization Destinations
- `llDisplaySettings` ────────► **DisplayActivity** (Island dimensions, margins, roundness, auto-hide idle).
- `llNotchByAppColor` ────────► **NotchByAppColorActivity** (App brand color extraction and island edge glow).
- `llOtherNotchSettings` ────► **OtherNotchSettingsActivity** (Camera cutout position, punch hole, dual island).
- `llFlashyBorder` ──────────► **BorderAnimationActivity** (Rainbow, neon, pulsing aura borders around the pill).
- `linSmallNotchChargingAnim`► **SmallChargingNotchAnimActivity** (6 small notch charging animations).
- `llWaveThemePreview` ──────► **WaveThemePreviewActivity** / **WaveThemeMore** (Audio wave visualizers).

#### B. System Features & Integrations
- `llNotification` ──────────► **NotificationActivity** (Heads-up preview, actions, swipe rules).
  - Sub-screen: `BlockedNotificationAppsActivity` (App notification blacklist).
- `llMusicPlayer` ───────────► **MusicActivity** (Media player HUD, scrub bar, visualizer).
  - Sub-screen: `MusicBlockAppsActivity` (Media apps exclusion list).
- `llCalls` ─────────────────► **CallActivity** (In-call HUD, caller ID, lockscreen answer/decline).
  - Sub-screen: `CallHistoryScreen` / `UserCallHistoryActivity` / `CallEndSummaryScreen`.
- `llBluetooth` ─────────────► **BluetoothActivity** (Earbuds HUD, battery indicators for L/R/Case).
  - Sub-screen: `AdjustBluetoothImgActivity` (Custom earbud models & skins).
- `llBatteryInfo` ───────────► **BatteryInfoActivity** (Battery HUD, charging animation, low battery alarm).
- `llWeatherView` ───────────► **WeatherActivity** (Temperature, condition icon, location preferences).
- `llSingleLongPressGesture` ─► **MultiActionActivity** (Tap, double tap, hold, swipe actions).
- `llQuickSettings` ─────────► **QuickSettingsActivity** (Island quick action toggles / shortcuts).
- `llFoodDeliveryTrack` ─────► **OrderTrackingActivity** (Swiggy, Zomato, UberEats, Amazon live delivery status).
- `llSystemAlerts` ──────────► **LiveAlertsActivity** (Timers, stopwatches, calendar events, flight tracking).
- `llHideNotchApps` ─────────► **HideNotchAppActivity** (Whitelist/blacklist apps to auto-hide island).
- `llVivoPermissionLay` ─────► **NotchAutoKillActivity** (OEM battery whitelist guides: Xiaomi, Huawei, Samsung, Vivo, Oppo).

#### C. Navigation Drawer Menu (`nav_header_main.xml`)
- `nav_charging` ────────────► `SmallChargingNotchAnimActivity`
- `nav_lang` ────────────────► `LanguageActivity` (with `wantNext=false`)
- `nav_testimonial` ─────────► `TestimonialActivity` / `TestimonialRecordActivity`
- `nav_treat_us` ────────────► `GiveUsTreatActivity` (Tip Jar / Support Developer)
- `nav_info` ────────────────► `DynamicInfoActivity` (Interactive guide)
- `nav_faq` ─────────────────► `FAQActivity` / `PremiumFAQActivity`
- `nav_help` ────────────────► `HelpActivity` / `WhatsUseActivity` / `ShowImageWhatsUseActivity`
- `nav_refer` ───────────────► `ReferToGetPremiumActivity` (Referral codes)
- `nav_discover_apps` ───────► `DiscoverMoreAppsActivity` (Cross-promotional apps)
- `nav_feedback` ────────────► `FeedbackActivity`
- `nav_share` ───────────────► `Intent.ACTION_SEND` (Share APK link)
- `nav_rate` ────────────────► `rating_bottom` (In-app rating bottom sheet) or Google Play Store
- `nav_privacy_policy` ──────► External Browser (`Intent.ACTION_VIEW` to privacy policy URL)

#### D. Monetization & Promotional Deals
- `layoutPremium` / `btnBuyPremium` ──► **PremiumActivity**
- Seasonal Deal Banners:
  - `DiscountFridayPlansActivity` / `DiscountFridayScratchActivity`
  - `DiscountValentineDayDealActivity`
  - `DiscountChristmasDealActivity`
  - `DiscountNewyearDealActivity`
  - `Discount70PercentDealActivity`
  - `DiscountWelcomeGiftActivity`
"""
    out_file = os.path.join(ARTIFACT_DIR, "goal_5_master_navigation_tree.md")
    with open(out_file, "w", encoding="utf-8") as f:
        f.write(md)
    print("Generated:", out_file)

if __name__ == "__main__":
    generate_master_navigation_tree()
