import json
import os

with open(r'C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\tools\reference_app_full_matrix.json', 'r', encoding='utf-8') as f:
    data = json.load(f)

print(f"Total reference activities: {len(data)}")

activities_by_category = {
    "Setup & Onboarding": ["SplashActivity", "LanguageActivity", "BeginPermissionActivity", "PermissionActivity", "CallPermissionActivity", "AccessibilityPermissionActivity", "NotificationPermissionActivity", "QuickSetupActivity", "DynamicInfoActivity"],
    "Core Customization": ["MainActivity", "DisplayActivity", "NotchByAppColorActivity", "OtherNotchSettingsActivity", "BorderAnimationActivity", "SmallChargingNotchAnimActivity", "WaveThemeEditActivity", "WaveThemePreviewActivity", "WaveThemeMore", "ShowCustomAnimActivity"],
    "System Features": ["NotificationActivity", "MusicActivity", "CallActivity", "BatteryInfoActivity", "BluetoothActivity", "AdjustBluetoothImgActivity", "WeatherActivity", "MultiActionActivity", "QuickSettingsActivity", "LiveAlertsActivity", "HideNotchAppActivity", "MusicBlockAppsActivity", "BlockedNotificationAppsActivity", "BlocklistActivity", "OrderTrackingActivity", "NotchAutoKillActivity"],
    "Support & Feedback": ["FAQActivity", "PremiumFAQActivity", "HelpActivity", "WhatsUseActivity", "ShowImageWhatsUseActivity", "FeedbackActivity", "GiveUsTreatActivity", "SurveyActivity", "TestimonialActivity", "TestimonialRecordActivity", "TestimonialRecordInspectActivity", "TestimonialViewAllScreen"],
    "Monetization & Deals": ["PremiumActivity", "ReferToGetPremiumActivity", "DiscoverMoreAppsActivity", "DiscountFridayPlansActivity", "DiscountFridayPagerActivity", "DiscountFridayScratchActivity", "DiscountValentineDayDealActivity", "DiscountChristmasDealActivity", "DiscountNewyearDealActivity", "Discount70PercentDealActivity", "DiscountWelcomeGiftActivity", "DiscountExcusiveDealActivity"],
    "Call History / Popups": ["CallHistoryScreen", "UserCallHistoryActivity", "CallEndSummaryScreen", "OuterDialogTransparentActivity", "DrawOverPopupActivity", "DisablePopupsActivity", "FirebaseEmptyActivity"]
}

for cat, acts in activities_by_category.items():
    print(f"\n=== {cat} ({len(acts)}) ===")
    for a in acts:
        info = data.get(a)
        if info:
            print(f"  {a}: layouts={info['layouts']}, clicks={len(info['clicks'])}, destinations={info['explicit_destinations']}")
        else:
            print(f"  {a}: [NOT FOUND IN MATRIX]")
