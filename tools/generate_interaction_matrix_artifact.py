import json
import os

ARTIFACT_DIR = r"C:\Users\PC\.gemini\antigravity\brain\c9a63d8e-8b91-4385-9fa1-50f5c5b38eb9"

def generate_interaction_matrix():
    md = """# Goal 5 — Complete Button and Interaction Matrix

This matrix documents the user-facing interactable controls, handlers, conditions, destinations, and system consequences across the reference application.

## 1. Master Matrix

| Screen | Element / ID | Trigger | Handler / Method | Condition / Prerequisite | Action | Destination / Dialog | Expected Result |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **SplashActivity** | `btn_retry` | Click | `checkNetworkAndProceed()` | Offline dialog visible | Retries network ping & config fetch | In-place / `MainActivity` | Dismisses dialog if online, advances |
| **LanguageActivity** | `rvLanguages[item]` | Click | `onLanguageSelected(lang)` | None | Saves `mbe.selected_language` | Next stage or `finish()` | Sets locale, navigates forward or pops |
| **DynamicInfoActivity**| `btn_continue` | Click | `onIntroFinished()` | None | Sets `mbe.intro_done = true` | `BeginPermissionActivity` | Completes showcase, enters permissions |
| **BeginPermissionActivity**| `btn_accessibility` | Click | `requestAccessibility()` | Not yet granted | Starts Samsung/AOSP Intent | Accessibility Settings | Opens system accessibility service list |
| **BeginPermissionActivity**| `btn_overlay` | Click | `requestOverlay()` | Not yet granted | Starts Manage Overlay Intent | Overlay Settings | Opens "Draw over other apps" toggle |
| **BeginPermissionActivity**| `btn_notification` | Click | `requestNotificationListener()`| Not yet granted | Starts Notification Listener Intent | Notification Listener Settings | Opens notification access toggle |
| **BeginPermissionActivity**| `btn_call_screening`| Click | `requestCallScreeningRole()` | Android 10+ | Launches RoleManager Intent | System Role Dialog | Prompts user to set Call Screening role |
| **BeginPermissionActivity**| `btn_continue` | Click | `verifyPermissionsAndProceed()`| Mandatory perms granted | Shows `dialog_lets_quick_setup` | `QuickSetupActivity` | Launches notch calibration sandpit |
| **QuickSetupActivity** | `slider_x` | Drag | `onPositionXChanged(val)` | None | Updates `mbe.Notch_position_X` | Overlay live update | Shifts notch horizontally |
| **QuickSetupActivity** | `slider_y` | Drag | `onPositionYChanged(val)` | None | Updates `mbe.Notch_position_Y` | Overlay live update | Shifts notch vertically |
| **QuickSetupActivity** | `slider_width` | Drag | `onWidthChanged(val)` | None | Updates `mbe.Notch_width` | Overlay live update | Resizes island width |
| **QuickSetupActivity** | `slider_height` | Drag | `onHeightChanged(val)` | None | Updates `mbe.Notch_height` | Overlay live update | Resizes island height |
| **QuickSetupActivity** | `btn_save_done` | Click | `onQuickSetupCompleted()` | None | Sets `mbe.quick_setup_done = true` | `MainActivity` | Persists calibration, opens Home |
| **MainActivity** | `imgMenu` | Click | `openDrawer()` | None | Opens `drawer_layout` | Navigation Drawer | Reveals sidebar navigation items |
| **MainActivity** | `btn_enable_notch` | Toggle | `onNotchToggle(enabled)` | Overlay + Acc granted | Starts/Stops `MyAccesibilityService` | Overlay Service | Shows or hides the dynamic island |
| **MainActivity** | `llDisplaySettings` | Click | `startActivity(DisplayActivity)`| None | Launches display customization | `DisplayActivity` | Opens notch sizing & margin options |
| **MainActivity** | `llNotification` | Click | `startActivity(NotificationActivity)`| None | Launches notification settings | `NotificationActivity` | Opens notification alerts config |
| **MainActivity** | `llMusicPlayer` | Click | `startActivity(MusicActivity)` | None | Launches music player settings | `MusicActivity` | Opens media player HUD config |
| **MainActivity** | `llCalls` | Click | `startActivity(CallActivity)` | None | Launches call settings | `CallActivity` | Opens call alerts & history config |
| **MainActivity** | `llBluetooth` | Click | `startActivity(BluetoothActivity)`| None | Launches bluetooth settings | `BluetoothActivity` | Opens earbud connection HUD config |
| **MainActivity** | `llFlashyBorder` | Click | `startActivity(BorderAnimationActivity)`| None | Launches border settings | `BorderAnimationActivity` | Opens aura border animation config |
| **MainActivity** | `llSingleLongPressGesture`| Click | `startActivity(MultiActionActivity)`| None | Launches gesture shortcuts | `MultiActionActivity` | Opens tap, double-tap & hold config |
| **MainActivity** | `llFoodDeliveryTrack`| Click | `startActivity(OrderTrackingActivity)`| None | Launches order tracking | `OrderTrackingActivity` | Opens food delivery live activity |
| **MainActivity** | `llSystemAlerts` | Click | `startActivity(LiveAlertsActivity)` | None | Launches live alerts | `LiveAlertsActivity` | Opens timers & system alerts config |
| **MainActivity** | `llWeatherView` | Click | `startActivity(WeatherActivity)` | None | Launches weather settings | `WeatherActivity` | Opens temperature & forecast config |
| **MainActivity** | `llOtherNotchSettings`| Click | `startActivity(OtherNotchSettingsActivity)`| None | Launches cutouts settings | `OtherNotchSettingsActivity`| Opens punch-hole & cutout offset config |
| **MainActivity** | `llHideNotchApps` | Click | `startActivity(HideNotchAppActivity)` | None | Launches hide in apps | `HideNotchAppActivity` | Opens app exclusion list |
| **MainActivity** | `llVivoPermissionLay`| Click | `startActivity(NotchAutoKillActivity)`| None | Launches OEM whitelist guide | `NotchAutoKillActivity` | Opens Xiaomi/Samsung/Vivo guides |
| **MainActivity** | `linSmallNotchChargingAnim`| Click | `startActivity(SmallChargingNotchAnimActivity)`| None | Launches small charging styles | `SmallChargingNotchAnimActivity`| Opens 6 charging animation styles |
| **MainActivity** | `layoutPremium` | Click | `startActivity(PremiumActivity)` | Non-Pro user | Launches paywall / subscription | `PremiumActivity` | Opens plans and lifetime purchase |
| **MainActivity** | `Back Press` | Tap Back | `onBackPressed()` | Drawer closed | Shows exit confirmation dialog | `dialog_exit` / `ExitOfferDialog`| Prevents accidental exit, offers Pro |
| **DisplayActivity** | `switch_auto_hide` | Toggle | `onAutoHideToggled(checked)` | None | Updates `mbe.auto_hide_notch` | Overlay live update | Enables/disables idle collapse |
| **DisplayActivity** | `slider_radius` | Drag | `onCornerRadiusChanged(val)` | None | Updates `mbe.notch_corner_radius`| Overlay live update | Adjusts pill curvature |
| **DisplayActivity** | `switch_touch_expand`| Toggle | `onTouchExpandToggled(checked)`| None | Updates `mbe.touch_to_expand` | Overlay live update | Enables/disables tap expansion |
| **BorderAnimationActivity**| `switch_border_enable`| Toggle | `onBorderToggled(checked)` | None | Updates `mbe.border_animation_on`| Overlay live update | Shows/hides animated border glow |
| **BorderAnimationActivity**| `radio_multi_color` | Select | `onStyleSelected(0)` | Border enabled | Sets sweep rainbow gradient | Overlay live update | Applies multi-color border glow |
| **BorderAnimationActivity**| `radio_neon_glow` | Select | `onStyleSelected(1)` | Border enabled | Sets dual neon cyan pulse | Overlay live update | Applies neon glow border |
| **BorderAnimationActivity**| `slider_speed` | Drag | `onSpeedChanged(speed)` | Border enabled | Updates animation period | Overlay live update | Accelerates/decelerates border sweep |
| **BorderAnimationActivity**| `slider_thickness`| Drag | `onThicknessChanged(val)` | Border enabled | Updates stroke width | Overlay live update | Thickens/thins border stroke |
| **NotificationActivity**| `switch_heads_up` | Toggle | `onHeadsUpToggled(checked)` | Notif permission granted | Updates `mbe.notif_heads_up` | Overlay live update | Enables/disables floating popups |
| **NotificationActivity**| `btn_blacklist_apps`| Click | `startActivity(BlockedNotificationAppsActivity)`| None | Launches app exclusion list | `BlockedNotificationAppsActivity`| Excludes selected apps from island |
| **NotificationActivity**| `btn_reset` | Click | `showResetDialog()` | None | Shows confirmation dialog | `dialog_notif_reset` | Restores default notification settings |
| **MusicActivity** | `switch_visualizer` | Toggle | `onVisualizerToggled(checked)` | Media permission granted | Updates `mbe.music_visualizer` | Overlay live update | Shows/hides audio equalizer waves |
| **MusicActivity** | `switch_scrub_bar` | Toggle | `onScrubBarToggled(checked)` | None | Updates `mbe.music_scrub_bar` | Overlay live update | Shows/hides interactive progress bar |
| **MusicActivity** | `btn_block_media_apps`| Click | `startActivity(MusicBlockAppsActivity)`| None | Launches music blacklist | `MusicBlockAppsActivity` | Prevents selected apps from taking over |
| **CallActivity** | `switch_call_alerts`| Toggle | `onCallAlertsToggled(checked)` | Phone permission granted | Updates `mbe.call_alerts_enabled`| Overlay live update | Shows/hides incoming call HUD |
| **CallActivity** | `switch_lockscreen` | Toggle | `onLockscreenToggled(checked)` | None | Updates `mbe.call_on_lockscreen`| Overlay live update | Enables full answer/decline on lock |
| **CallActivity** | `btn_call_history` | Click | `startActivity(CallHistoryScreen)` | None | Opens call log | `CallHistoryScreen` | Displays incoming/outgoing log |
| **BluetoothActivity** | `switch_bt_hud` | Toggle | `onBtHudToggled(checked)` | Bluetooth perm granted | Updates `mbe.bluetooth_hud_enabled`| Overlay live update | Shows/hides earbud connection HUD |
| **BluetoothActivity** | `btn_customize_device`| Click| `startActivity(AdjustBluetoothImgActivity)`| None | Opens device model picker | `AdjustBluetoothImgActivity` | Selects AirPods, Buds, Headset skins |
| **SmallChargingNotchAnimActivity**| `styleCard[1..6]`| Click | `onStyleSelected(styleId)` | None | Updates `mbe.small_notch_charging_style`| Live preview / Overlay | Selects capsule, ring, bolt, fill, arc |
| **OrderTrackingActivity**| `switch_order_tracking`| Toggle| `onOrderTrackingToggled(on)` | None | Updates `mbe.order_tracking_enabled`| Live preview / Overlay | Activates delivery live activities |
| **OrderTrackingActivity**| `appItem[Swiggy/Zomato]`| Click | `toggleAppTracking(pkg)` | None | Updates tracked package set | Live preview | Filters delivery notifications |
| **WeatherActivity** | `switch_weather_notch`| Toggle | `onWeatherToggled(enabled)` | Location perm granted | Updates `mbe.weather_notch_enabled`| Overlay live update | Shows/hides live temp & weather icon |
| **WeatherActivity** | `radio_unit_celsius` | Select | `onUnitChanged(Metric)` | Weather enabled | Updates `mbe.weather_temperature_unit`| Overlay live update | Displays °C |
| **WeatherActivity** | `radio_unit_fahrenheit`| Select| `onUnitChanged(Imperial)` | Weather enabled | Updates `mbe.weather_temperature_unit`| Overlay live update | Displays °F |
| **MultiActionActivity**| `item_single_tap` | Click | `openActionPicker(SingleTap)` | None | Opens bottom sheet actions | Action Picker Sheet | Assigns Screenshot, Flashlight, etc. |
| **MultiActionActivity**| `item_double_tap` | Click | `openActionPicker(DoubleTap)` | None | Opens bottom sheet actions | Action Picker Sheet | Assigns Lock Screen, Camera, etc. |
| **MultiActionActivity**| `item_long_press` | Click | `openActionPicker(LongPress)` | None | Opens bottom sheet actions | Action Picker Sheet | Assigns Action Island / Quick Controls |
| **QuickSettingsActivity**| `drag_handle[item]`| Drag | `onReorderItems(list)` | None | Updates `mbe.quick_action_order`| Quick Action Panel | Rearranges toggle buttons |
| **FAQActivity** | `faq_header[q]` | Click | `toggleFaqExpansion(q)` | None | Toggles expanded state | In-place accordion | Reveals answer text and solutions |
| **HelpActivity** | `tutorial_tab[tab]`| Click | `selectTutorialTab(tab)` | None | Changes instruction slide | In-place view pager | Demonstrates gestures & interactions |
| **GiveUsTreatActivity**| `treat_card[Coffee/Pizza]`| Click | `initiateTreatPurchase(sku)` | Play Billing available | Launches Google Play Billing | Google Play Purchase Flow | Supports developer via in-app tip |
| **ReferToGetPremiumActivity**| `btn_share_code`| Click | `shareReferralCode(code)` | None | Launches `Intent.ACTION_SEND` | System Share Sheet | Shares invitation link & promo code |
| **ReferToGetPremiumActivity**| `btn_enter_code`| Click | `showReferralDialog()` | None | Opens code input modal | `dialog_referrals` | Grants 24h Pro upon valid code entry |
| **FeedbackActivity** | `btn_submit` | Click | `submitFeedback(text, email)`| Text not empty | Dispatches feedback | `dialog_thanks_feedback` | Sends diagnostic report to developer |
"""
    out_file = os.path.join(ARTIFACT_DIR, "goal_5_button_interaction_matrix.md")
    with open(out_file, "w", encoding="utf-8") as f:
        f.write(md)
    print("Generated:", out_file)

if __name__ == "__main__":
    generate_interaction_matrix()
