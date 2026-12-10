import json
import os

ARTIFACT_DIR = r"C:\Users\PC\.gemini\antigravity\brain\c9a63d8e-8b91-4385-9fa1-50f5c5b38eb9"

def generate_mermaid_diagram():
    md = """# Goal 5 — Screen-to-Screen Flow Diagram (Mermaid)

The following Mermaid diagram maps the end-to-end execution flow of the reference application, covering every conditional branch, permission escalation path, sub-screen transition, modal dialog, and recovery fallback.

```mermaid
flowchart TD
    %% 1. Application Launch & Onboarding
    Start([App Cold Start]) --> Splash[SplashActivity]
    Splash -->|First Launch: No Lang| Lang[LanguageActivity]
    Splash -->|First Launch: Lang Set| Info[DynamicInfoActivity]
    Splash -->|Permissions Missing| Perm[BeginPermissionActivity / PermissionActivity]
    Splash -->|Ready & Perms OK| Main[MainActivity]
    Splash -.->|No Network Error| DlgNet[dialog_connection_network]

    Lang -->|Language Selected| Info
    Info -->|Continue / Get Started| Perm

    %% 2. Permission Gate & Quick Setup
    Perm -->|Privacy Rationale| DlgPriv[dialog_privacy_respect]
    DlgPriv -->|Proceed| ReqOverlay[Request SYSTEM_ALERT_WINDOW]
    ReqOverlay --> ReqAcc[Request BIND_ACCESSIBILITY_SERVICE]
    ReqAcc --> ReqNotif[Request BIND_NOTIFICATION_LISTENER]
    ReqNotif --> ReqCall[Request ROLE_CALL_SCREENING]
    ReqCall --> ReqBatt[Request IGNORE_BATTERY_OPTIMIZATION]
    ReqBatt -->|Denied / Recovery| DlgDeny[dialog_setting_deny]
    DlgDeny -.->|Retry| ReqOverlay
    ReqBatt -->|All Granted| DlgAllSet[dialog_all_set]
    DlgAllSet --> QuickSetup[QuickSetupActivity - Notch Calibration]
    QuickSetup -->|Save Calibration| Main

    %% 3. Main Dashboard & Hub
    Main -->|Menu Drawer| Drawer[Navigation Drawer]
    Main -->|Status Card / Toggle| Service[Floating Overlay Service Start/Stop]

    %% 4. Customization Modules
    Main -->|Display Settings| Display[DisplayActivity]
    Main -->|App Colors| NotchColor[NotchByAppColorActivity]
    Main -->|Cutouts & Holes| OtherNotch[OtherNotchSettingsActivity]
    Main -->|Border Glow| BorderAnim[BorderAnimationActivity]
    Main -->|Small Charging Notch| SmallCharge[SmallChargingNotchAnimActivity]
    Main -->|Audio Wave Preview| WavePreview[WaveThemePreviewActivity]
    WavePreview -->|Edit Custom Theme| WaveEdit[WaveThemeEditActivity]
    WavePreview -->|More Wave Styles| WaveMore[WaveThemeMore]

    %% 5. System Features
    Main -->|Notifications| Notif[NotificationActivity]
    Notif -->|App Blacklist| NotifBlack[BlockedNotificationAppsActivity]
    Notif -.->|Reset Confirmation| DlgNotifReset[dialog_notif_reset]
    Notif -.->|Sensitive Content Info| DlgSens[dialog_sensitive_cont_show]

    Main -->|Music Player| Music[MusicActivity]
    Music -->|Music Blacklist| MusicBlack[MusicBlockAppsActivity]

    Main -->|Call Controls| Call[CallActivity]
    Call -->|Call History| CallHist[CallHistoryScreen / UserCallHistoryActivity]
    Call -->|End Call Summary| CallSummary[CallEndSummaryScreen]

    Main -->|Bluetooth & Buds| BT[BluetoothActivity]
    BT -->|Custom Skins| BTImg[AdjustBluetoothImgActivity]

    Main -->|Battery Info| Batt[BatteryInfoActivity]
    Main -->|Gestures & Shortcuts| Gestures[MultiActionActivity]
    Main -->|Quick Controls| QuickSet[QuickSettingsActivity]
    Main -->|Food & Delivery| Orders[OrderTrackingActivity]
    Main -->|Live Alerts & Timers| Alerts[LiveAlertsActivity]
    Main -->|Weather Conditions| Weather[WeatherActivity]
    Main -->|Hide In Apps| HideApps[HideNotchAppActivity]
    Main -->|Auto-Kill Whitelist| AutoKill[NotchAutoKillActivity]
    AutoKill -.->|OEM Guide Dialog| DlgBattGuide[dialog_background_battery_usage]

    %% 6. Navigation Drawer Items
    Drawer -->|FAQ & Solutions| FAQ[FAQActivity / PremiumFAQActivity]
    Drawer -->|How To Use Guide| Help[HelpActivity / WhatsUseActivity]
    Help -->|Image Tutorials| HelpImg[ShowImageWhatsUseActivity]
    Drawer -->|Tip Jar / Support| Treat[GiveUsTreatActivity]
    Drawer -->|Referral Code| Refer[ReferToGetPremiumActivity]
    Drawer -->|Feedback Form| Feed[FeedbackActivity]
    Feed -.->|Feedback Sent| DlgFeed[dialog_thanks_feedback]
    Drawer -->|Testimonials| Testim[TestimonialActivity]
    Testim -->|Record Video| TestimRec[TestimonialRecordActivity]
    Drawer -->|More Apps| MoreApps[DiscoverMoreAppsActivity]
    Drawer -->|Rate App| SheetRate[rating_bottom]
    Drawer -->|Language Change| LangReturn[LanguageActivity: wantNext=false]

    %% 7. Premium & Monetization
    Main -->|Unlock Pro / Premium| Prem[PremiumActivity]
    Prem -.->|Discount Deals| Deals[DiscountFridayPlansActivity / Deals]
    Main -->|Exit App Back Pressed| DlgExit[ExitConfirmationDialog / ExitOfferDialog]
```
"""
    out_file = os.path.join(ARTIFACT_DIR, "goal_5_screen_flow_diagram.md")
    with open(out_file, "w", encoding="utf-8") as f:
        f.write(md)
    print("Generated:", out_file)

if __name__ == "__main__":
    generate_mermaid_diagram()
