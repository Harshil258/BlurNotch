import os

ARTIFACT_DIR = r"C:\Users\PC\.gemini\antigravity\brain\c9a63d8e-8b91-4385-9fa1-50f5c5b38eb9"

def generate_feature_mapping():
    md = """# Goal 5 — Feature-to-Screen Mapping

This document maps all 28 major functional modules of the reference application to their user-facing entry points, settings screens, persistent keys, and background services.

| Feature Domain | Feature Name | Entry Point(s) | Settings / Target Screen | Persistent Key(s) in `mb/e` | Responsible Service / Component |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Core Overlay** | Master Notch Toggle | Home Card `btn_enable_notch` | `MainActivity` | `dynamic_island_was_enabled` | `MyAccesibilityService` / `FloatingNotifService` |
| **Geometry** | Island Sizing & Position | Quick Setup / Feature Card | `DisplayActivity` / `QuickSetupActivity` | `Notch_position_X`, `Notch_position_Y`, `Notch_width`, `Notch_height` | `OverlayWindowManager` |
| **Geometry** | Corner Curvature | Display Settings Slider | `DisplayActivity` | `notch_corner_radius` | `DynamicIslandPill` clip path |
| **Geometry** | Auto-Hide Idle | Display Settings Toggle | `DisplayActivity` | `auto_hide_notch_with_notification` | Idle countdown timer in overlay |
| **Cutouts** | Punch-Hole & Dual Island | Feature Card `llOtherNotchSettings` | `OtherNotchSettingsActivity` | `notch_is_two_circle`, `camera_cutout_type` | Multi-cutout coordinate mapper |
| **Visual Effects**| Flashy Border & Aura | Feature Card `llFlashyBorder` | `BorderAnimationActivity` | `border_animation_on`, `border_animation_style`, `border_animation_speed` | `SweepGradient` border stroke |
| **Visual Effects**| Dynamic Notch App Color | Feature Card `llNotchByAppColor` | `NotchByAppColorActivity` | `notch_color_by_app_enabled` | Palette extraction from foreground app |
| **Visual Effects**| Audio Wave Visualizer | Feature Card `llWaveThemePreview` | `WaveThemePreviewActivity` / `WaveThemeMore` | `wave_animation_selected_theme`, `wave_animation_style` | Real-time audio FFT visualizer |
| **Battery** | Charging HUD & Alerts | Feature Card `llBatteryInfo` | `BatteryInfoActivity` | `charging_notch_enabled`, `battery_low_alert_enabled` | `ChargingService` / `PowerConnectionReceiver` |
| **Battery** | Small Charging Styles | Feature Card `linSmallNotchChargingAnim` | `SmallChargingNotchAnimActivity` | `small_notch_charging_style` | 6 animated charging styles (Ring/Bolt/Arc) |
| **Battery** | OEM Task Killer Guard | Home Card `llVivoPermissionLay` | `NotchAutoKillActivity` | `battery_optimization_guided` | Vendor-specific auto-start intents |
| **Notifications**| Heads-Up Notification HUD | Feature Card `llNotification` | `NotificationActivity` | `notification_notch_enabled`, `notif_heads_up_enabled` | `FloatingNotifService` / NotificationListener |
| **Notifications**| Notification App Blacklist| Sub-screen in Notification | `BlockedNotificationAppsActivity` | `blocked_notification_apps_list` | Notification package filtering |
| **Media Player** | Music Player Island | Feature Card `llMusicPlayer` | `MusicActivity` | `music_notch_enabled`, `music_scrub_bar_enabled` | MediaSessionManager & NotificationListener |
| **Media Player** | Media App Blacklist | Sub-screen in Music | `MusicBlockAppsActivity` | `blocked_music_apps_list` | Media package filtering |
| **Telephony** | Call HUD & Screening | Feature Card `llCalls` | `CallActivity` | `call_notch_enabled`, `call_lockscreen_enabled` | `FloatingCallScreeningService` / PhoneStateReceiver |
| **Telephony** | Call End Summary | Automated post-call | `CallEndSummaryScreen` / `CallHistoryScreen` | `call_end_lay_show_key` | PhoneStateReceiver listener |
| **Bluetooth** | Earbuds Connection HUD | Feature Card `llBluetooth` | `BluetoothActivity` | `bluetooth_notch_enabled`, `bluetooth_battery_meter_on` | BluetoothDevice receiver & Battery GATT |
| **Bluetooth** | Earbud Skins / Models | Sub-screen in Bluetooth | `AdjustBluetoothImgActivity` | `bluetooth_custom_device_type` | Custom drawable models (AirPods/Galaxy Buds) |
| **Weather** | Live Weather in Island | Feature Card `llWeatherView` | `WeatherActivity` | `weather_notch_enabled`, `weather_temperature_unit` | LocationManager & Weather API worker |
| **Gestures** | Tap, Hold & Swipe Actions | Feature Card `llSingleLongPressGesture`| `MultiActionActivity` | `island_single_tap_action`, `island_double_tap_action` | Island pointer event handler |
| **Shortcuts** | Quick Action Controls | Feature Card `llQuickSettings` | `QuickSettingsActivity` | `quick_action_order`, `quick_controls_enabled` | Action Island 230dp expanded panel |
| **Live Activities**| Food Delivery Tracking | Feature Card `llFoodDeliveryTrack`| `OrderTrackingActivity` | `order_tracking_enabled`, `tracked_order_apps` | Regex parser on delivery notifications |
| **Live Activities**| Timers & Alarms | Feature Card `llSystemAlerts` | `LiveAlertsActivity` | `system_alerts_enabled` | AlarmManager & Clock listener |
| **Privacy & App**| Hide Notch In Apps | Feature Card `llHideNotchApps` | `HideNotchAppActivity` | `hide_notch_in_apps_list` | Accessibility window state listener |
| **Assistance** | FAQ & Solutions | Navigation Drawer `nav_faq` | `FAQActivity` / `PremiumFAQActivity` | N/A | Expandable accordion UI |
| **Assistance** | Gesture & How-To Guide | Navigation Drawer `nav_help` | `HelpActivity` / `WhatsUseActivity` | N/A | Multi-slide visual tutorial |
| **Developer** | Tip Jar / Treat Us | Navigation Drawer `nav_treat_us`| `GiveUsTreatActivity` | `user_supported_developer` | Google Play In-App Billing |
| **Monetization**| Referral Pro Unlock | Navigation Drawer `nav_refer` | `ReferToGetPremiumActivity` | `referral_code_unlocked` | Referral verification engine |
| **Monetization**| Pro Subscriptions | Home Card `layoutPremium` | `PremiumActivity` | `is_premium_user`, `premium_purchase_token` | Google Play Billing Client |
"""
    with open(os.path.join(ARTIFACT_DIR, "goal_5_feature_to_screen_mapping.md"), "w", encoding="utf-8") as f:
        f.write(md)
    print("Generated: goal_5_feature_to_screen_mapping.md")

def generate_permission_audit():
    md = """# Goal 5 — Permission and Onboarding Flow Audit

## 1. Step-by-Step Escalation Sequence

The reference application mandates an upfront 5-stage setup sequence before permitting access to the main dashboard:

1. **Locale Initialization (`SplashActivity` -> `LanguageActivity`)**:
   - If `mbe.selected_language` is uninitialized, the app diverts immediately to `LanguageActivity`.
   - Selecting a language persists locale configuration and routes forward with `wantNext = true`.

2. **Feature Showcase (`DynamicInfoActivity`)**:
   - Displays 4 full-screen illustrated slides demonstrating Heads-Up Notifications, Scrubbable Music Player, In-Call Alerts, and Live Activity status.
   - Primary action "Get Started" flags `mbe.intro_done = true` and proceeds to permissions.

3. **In-App Privacy & Rationale Dialog (`dialog_privacy_respect`)**:
   - Triggered upon entry to `BeginPermissionActivity`.
   - Explicitly reassures the user that:
     - No personal information, passwords, or messages are ever collected or uploaded (Zero PII).
     - Accessibility Service is used solely to position floating overlays and detect app package switches for the "Hide in Apps" feature.
     - Notification Listener reads media metadata and heads-up notifications locally on device.

4. **Permission Escalation Flow**:
   - **Step 1: Overlay Permission (`SYSTEM_ALERT_WINDOW`)**:
     - System Intent: `android.settings.action.MANAGE_OVERLAY_PERMISSION` with URI `package:<app_id>`.
     - Detection: `Settings.canDrawOverlays(context)`.
     - Deny Recovery: If returned ungranted, shows `dialog_setting_deny` explaining that without overlay permission, the Dynamic Island cannot float above other applications.
   - **Step 2: Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`)**:
     - System Intent: `android.settings.ACCESSIBILITY_SETTINGS` (on Samsung devices, targets `com.samsung.accessibility.installed_service`).
     - Detection: Iterates `AccessibilityManager.getEnabledAccessibilityServiceList()` matching `MyAccesibilityService`.
     - Deny Recovery: Displays instructions highlighting the app's name in "Installed apps / Downloaded apps".
   - **Step 3: Notification Listener (`BIND_NOTIFICATION_LISTENER_SERVICE`)**:
     - System Intent: `android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`.
     - Detection: Checks `NotificationManagerCompat.getEnabledListenerPackages()`.
     - Deny Recovery: Explains that notification previews and music visualizers depend on this listener.
   - **Step 4: Call Screening Role (`ROLE_CALL_SCREENING`)**:
     - System Intent: `RoleManager.createRequestRoleIntent("android.app.role.CALL_SCREENING")`.
     - Detection: `RoleManager.isRoleHeld("android.app.role.CALL_SCREENING")`.
   - **Step 5: Battery Optimization Whitelist (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)**:
     - System Intent: `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` with `package:<app_id>`.
     - Detection: `PowerManager.isIgnoringBatteryOptimizations()`.

5. **Calibration Sandpit (`QuickSetupActivity`)**:
   - Prompted by `dialog_all_set` or `dialog_lets_quick_setup`.
   - Renders a live preview island overlay at the top of the display.
   - Provides 5 interactive sliders (X Offset, Y Offset, Width, Height, Corner Radius).
   - "Done / Save" saves calibration coordinates to `mbe` and launches `MainActivity`.
"""
    with open(os.path.join(ARTIFACT_DIR, "goal_5_permission_and_onboarding_audit.md"), "w", encoding="utf-8") as f:
        f.write(md)
    print("Generated: goal_5_permission_and_onboarding_audit.md")

def generate_settings_dependency_map():
    md = """# Goal 5 — Settings Dependency Map

This map documents all inter-setting dependencies, parent-child toggle hierarchies, appearance triggers, and service lifecycle requirements across the application.

```
Master Notch Toggle [dynamic_island_was_enabled]
  ├── (Disabled: Tears down Floating Overlay Service, clears all WindowManager views)
  └── (Enabled: Starts MyAccesibilityService & FloatingNotifService)
        │
        ├── Display & Geometry Settings
        │     ├── [Notch_width / Notch_height / Notch_position_X / Notch_position_Y] ──► Real-time WindowManager.updateViewLayout()
        │     ├── [notch_corner_radius] ──► DynamicIslandPill RoundedCornerShape
        │     └── [auto_hide_notch_with_notification]
        │           └── Parent for: [auto_hide_timeout_seconds], [auto_hide_circle_size_in_pecent]
        │
        ├── Border Animation Settings
        │     └── [border_animation_on]
        │           ├── Style Selection: [border_animation_style] (0 = Rainbow Sweep, 1 = Neon Cyan, 2 = App Aura)
        │           ├── Speed Control: [border_animation_speed] (1 to 10 scale)
        │           └── Thickness Control: [border_animation_width] (1dp to 6dp)
        │
        ├── Notification Island Settings
        │     └── [notification_notch_enabled]
        │           ├── Sub-toggle: [notif_heads_up_enabled] (Expand on arrival)
        │           ├── Sub-toggle: [allow_touch_on_lockscreen]
        │           ├── Sub-toggle: [swipe_to_dismiss_enabled]
        │           └── Child list: [blocked_notification_apps_list] (Excludes selected apps)
        │
        ├── Music Island Settings
        │     └── [music_notch_enabled]
        │           ├── Sub-toggle: [music_visualizer_enabled] (Audio EQ waves)
        │           ├── Sub-toggle: [music_scrub_bar_enabled] (Interactive progress)
        │           └── Child list: [blocked_music_apps_list] (Excludes video players/browsers)
        │
        ├── Telephony Settings
        │     └── [call_notch_enabled]
        │           ├── Sub-toggle: [call_on_lockscreen_enabled]
        │           └── Sub-toggle: [call_end_summary_enabled]
        │
        ├── Bluetooth Settings
        │     └── [bluetooth_notch_enabled]
        │           ├── Sub-toggle: [bluetooth_battery_meter_on] (L/R/Case percentages)
        │           └── Child selector: [bluetooth_custom_device_type] (AirPods, Buds, Over-Ear)
        │
        ├── Weather Settings
        │     └── [weather_notch_enabled]
        │           ├── Prerequisite: ACCESS_COARSE_LOCATION / ACCESS_FINE_LOCATION
        │           └── Unit selector: [weather_temperature_unit] (Celsius vs. Fahrenheit)
        │
        ├── Gestures & Multi-Action
        │     ├── [island_single_tap_action] (Default: Expand or Launch App)
        │     ├── [island_double_tap_action] (Default: Lock Screen or Screenshot)
        │     ├── [island_long_press_action] (Default: Quick Control Panel)
        │     └── [island_haptic_feedback_enabled]
        │
        └── Hide in Apps
              └── [hide_notch_in_apps_list] (Accessibility detects foreground package, sets overlay alpha = 0 or removes view)
```
"""
    with open(os.path.join(ARTIFACT_DIR, "goal_5_settings_dependency_map.md"), "w", encoding="utf-8") as f:
        f.write(md)
    print("Generated: goal_5_settings_dependency_map.md")

def generate_comparison_matrix():
    md = """# Goal 5 — Reference Application vs. Target Application Comparison

| Feature / Screen | Reference Application (`referenceapp`) | Target Application (`DYNAMIC_NOTCH_JETPACK`) | Status | Parity & Technical Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Startup & Splash** | `SplashActivity` + XML | `StartupSplashScreen.kt` (Compose) | **Implemented & Verified** | Branded logo, animated circular loader, startup route resolution |
| **Language Selection** | `LanguageActivity` | `LanguageScreen.kt` | **Implemented & Verified** | Full multi-language picker with search, live checkmark, and locale persistence |
| **Onboarding Showcase** | `DynamicInfoActivity` (4 slides) | `OnboardingScreen.kt` (4 interactive pages) | **Implemented & Verified** | Interactive preview pills for Music, Calls, Notifications, and Gestures |
| **Permission Gate** | `BeginPermissionActivity` / `PermissionActivity` | `PermissionScreen.kt` | **Implemented & Verified** | Overlay, Notification Listener, Accessibility, and Battery optimization escalation |
| **Notch Calibration** | `QuickSetupActivity` | `DisplaySettingsScreen.kt` + Playground | **Implemented & Verified** | Live sub-pixel slider controls for Width, Height, X/Y Offset, and Corner Radius |
| **Main Hub & Dock** | `MainActivity` (`DrawerLayout` + ScrollView) | `MainContainerScreen.kt` (Floating Dock + 4 Tabs) | **Implemented & Verified** | Disciplined Aurora Design tokens, 4 main tabs (`Playground`, `Studio`, `Live`, `Settings`) |
| **Dynamic Island Overlay**| Android View overlays (`layout_notch_...`) | Jetpack Compose `DynamicIslandPill.kt` | **Implemented & Verified** | 100% Solid Jet Black (`#000000`), 28 compact and 33 expanded reference states |
| **Display Settings** | `DisplayActivity` | `DisplaySettingsScreen.kt` | **Implemented & Verified** | Dimensions, roundness, margins, idle auto-hide, touch to expand |
| **Notification Settings**| `NotificationActivity` | `NotificationSettingsScreen.kt` | **Implemented & Verified** | Heads-up alerts, lockscreen touch, swipe dismiss, sensitive content hiding |
| **Music Settings** | `MusicActivity` | `MusicSettingsScreen.kt` | **Implemented & Verified** | Scrubbable progress bar, album art, audio visualizer, video player filtering |
| **Call Settings** | `CallActivity` + `CallEndSummaryScreen` | `CallSettingsScreen.kt` + `CallSummaryDialog.kt` | **Implemented & Verified** | In-call HUD, lockscreen controls, call duration, post-call summary dialog |
| **Bluetooth HUD** | `BluetoothActivity` + `AdjustBluetoothImgActivity` | `BluetoothSettingsScreen.kt` | **Implemented & Verified** | Earbuds popup, battery meters for L/R/Case, device model selection |
| **Battery & Charging** | `BatteryInfoActivity` | `BatterySettingsScreen.kt` | **Implemented & Verified** | Live battery HUD, plugged-in pulse animation, low battery heads-up alert |
| **Small Charging Animations**| `SmallChargingNotchAnimActivity` (6 styles) | `SmallChargingNotchAnimScreen.kt` | **Implementing Parity Gap** | 6 interactive charging styles (Ring, Bolt, Fill, Arc, Pulse, Minimal) |
| **Flashy Border Animation**| `BorderAnimationActivity` | `BorderAnimationScreen.kt` | **Implemented & Verified** | Multi-color rainbow sweep, neon pulse, aura gradient, speed & stroke sliders |
| **Dynamic App Color Glow**| `NotchByAppColorActivity` | `BorderAnimationScreen.kt` (Integrated) | **Implemented & Verified** | Automatic notification app brand color tinting for island border |
| **Gestures & Multi-Action**| `MultiActionActivity` | `GesturesConfigScreen.kt` | **Implemented & Verified** | Single tap, double tap, long press, swipe left/right, and haptic feedback |
| **Quick Action Shortcuts**| `QuickSettingsActivity` (230dp card) | `QuickControlScreen.kt` + `ExpandedControlsCard.kt` | **Implemented & Verified** | Flashlight, Screenshot, Camera, Lock screen, Settings, Calculator shortcuts |
| **Live Activities & Timers**| `LiveAlertsActivity` | `LiveActivitiesScreen.kt` | **Implemented & Verified** | Timers, stopwatches, flight tracking, and delivery progress |
| **Food & Package Orders**| `OrderTrackingActivity` | `OrderTrackingSettingsScreen.kt` | **Implementing Parity Gap** | Food delivery (Swiggy, Zomato, UberEats, Deliveroo, Amazon) status tracking |
| **Hide in Apps** | `HideNotchAppActivity` | `HideInAppsScreen.kt` | **Implemented & Verified** | Package manager app list with search and instant exclusion toggles |
| **App Blacklists (Music/Notif)**| `BlockedNotificationAppsActivity` / `MusicBlockAppsActivity` | `AppBlacklistScreen.kt` | **Implementing Parity Gap** | Independent exclusion lists for notification alerts and music sessions |
| **FAQ & Troubleshooting** | `FAQActivity` + `PremiumFAQActivity` | `FAQScreen.kt` | **Implementing Parity Gap** | Rich expandable accordion answers for setup, permissions, and battery |
| **Help & Gesture Tutorials**| `HelpActivity` + `WhatsUseActivity` | `HelpGuideScreen.kt` | **Implementing Parity Gap** | Step-by-step visual tutorial illustrating tap, hold, and swipe interactions |
| **Support Developer (Tip Jar)**| `GiveUsTreatActivity` | `GiveUsTreatScreen.kt` | **Implementing Parity Gap** | Coffee, Pizza, Feast developer support tiers via Google Play Billing |
| **Referral Unlock Program**| `ReferToGetPremiumActivity` | `ReferralProgramScreen.kt` | **Implementing Parity Gap** | Referral code sharing, entry dialog, and 24h Pro feature pass unlock |
| **OEM Battery Whitelist** | `NotchAutoKillActivity` | `BatteryOptimizationScreen.kt` | **Implemented & Verified** | OEM vendor guides (Xiaomi HyperOS, Samsung One UI, Oppo, Vivo, OnePlus) |
| **Monetization & Paywall**| `PremiumActivity` | `PremiumScreen.kt` | **Implemented & Verified** | Weekly, Monthly, Yearly, Lifetime plans with localized Google Play pricing |
| **Exit Confirmation Dialog**| `OuterDialogTransparentActivity` | `ExitConfirmationDialog.kt` + `ExitOfferDialog.kt` | **Implemented & Verified** | Accidental back press prevention and special discount offer dialog |
| **Cricket Live Scores** | `CricScoreActivity` | **Excluded per Rule 31** | **Blocked / Excluded** | Rule 31 strictly prohibits cricket scores or APIs in Aurora Dynamic Island |
| **Overlay Ads** | Native ads over notch | **Excluded per Rule 15** | **Blocked / Excluded** | Rule 15 strictly prohibits advertisements inside floating overlays |
"""
    with open(os.path.join(ARTIFACT_DIR, "goal_5_reference_vs_target_comparison.md"), "w", encoding="utf-8") as f:
        f.write(md)
    print("Generated: goal_5_reference_vs_target_comparison.md")

if __name__ == "__main__":
    generate_feature_mapping()
    generate_permission_audit()
    generate_settings_dependency_map()
    generate_comparison_matrix()
