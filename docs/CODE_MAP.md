---
title: Code map
summary: Every important Kotlin file -> responsibility, key symbols, cross-package deps, and when to edit it. Machine copy in code_map.json.
tags: [code, architecture, files, routing]
---
# Code map

**TL;DR:** Source root = `app/src/main/java/com/blur/notch/notificationbar/` (paths below are relative to it). Producers in `service/` -> rules in `data/` -> `IslandStateManager.currentState` -> `IslandPresentationMapper` -> `DynamicIslandPill` (renderer) using `IslandFamilyGeometry` (size) + `IslandMorph` (motion). Generated 2026-11-18 from source; every path verified to exist. Machine-readable twin: [code_map.json](code_map.json).

## data/liveactivity/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `data/liveactivity/NotificationLiveActivityMapper.kt` | 616 | Maps authoritative ongoing notifications (timer, alarm, stopwatch, delivery, flight, sports, navigation, recording, download, satellite, mirroring) to LiveActivityInfo. | `NotificationLiveActivityMapper` | a live activity is not detected or is mis-mapped |
| `data/liveactivity/LiveActivitySurfacePolicy.kt` | 17 | When a notification-backed activity owns the surface; firing alarm outranks queued notifications. | `LiveActivitySurfacePolicy` | activity vs notification precedence |
| `data/liveactivity/LiveActivityPrioritizer.kt` | 17 | Picks the single activity shown on the island. | `LiveActivityPrioritizer` | which of several activities is shown |
| `data/liveactivity/LiveActivityAlertSettings.kt` | 30 | Per-family user toggles (maps, alarm, timer, stopwatch, recording). | `LiveActivityAlertSettings`, `LiveActivityAlertPolicy` | live alert settings |
| `data/liveactivity/ReferenceRecordingNotificationCatalog.kt` | 103 | Recorder package/channel rules from the reference app. | `ReferenceRecordingNotificationCatalog` | screen/voice recorder detection |

## data/model/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `data/model/IslandState.kt` | 233 | Sealed IslandState (Hidden, Minimal, Music, OngoingCall, CallSummary, IncomingCall, Notification, NotificationWithMusic, Charging, RingerMode, RingerVolume, MediaVolume, BluetoothDevice, ActionControl, PremiumExpiry, Welcome, LiveActivity) + NotificationInfo/MusicTrack/ContactInfo + presentationMode/isOngoing. | `MusicTrack`, `ContactInfo`, `NotificationMessageInfo`, `NotificationActionKind`, `NotificationInfo` | adding a new runtime state or a field the renderer needs |
| `data/model/LiveActivityModels.kt` | 163 | LiveActivityKind (27 kinds), LiveActivityInfo, displayPriority, lingerMillis. | `LiveActivityKind`, `LiveActivityInfo`, `LiveCapabilityStatus`, `LiveActivityInfo.lingerMillis` | new live-activity kind, priority, linger after finish |
| `data/model/IslandInteractionPolicy.kt` | 102 | Gesture -> IslandInteractionAction mapping (tap, long press, swipe) and ActionCollapsePolicy (D-33). | `IslandInteractionAction`, `IslandInteractionPolicy`, `ActionCollapsePolicy` | what a tap/long press/swipe does |
| `data/model/ActionIslandModels.kt` | 149 | Action Island (Quick Controls) tiles, utility actions, custom shortcuts. | `ActionSystemTile`, `ActionTileExecutionPath`, `ActionTileExecutionPolicy`, `ActionUtilityAction`, `ActionCustomPreset` | adding a Quick Controls tile |
| `data/model/IslandPlacementPolicy.kt` | 32 | Places the island from display-cutout rects. | `IslandCutout`, `IslandPlacement`, `IslandPlacementPolicy` | island position/centering on a device |
| `data/model/OverlayDisplayPolicy.kt` | 29 | Pure visibility contract for the overlay (when to show/hide). | `OverlayDisplayPolicy` | hide in landscape/fullscreen/apps |
| `data/model/IslandRules.kt` | 61 | Pure visibility rules + runtime signal/game-category helpers (`inGame`, `cameraBusy`, `callsOnLock`, `keepInLandscape`). | `IslandVisibilityRules`, `IslandRuntimeSignals`, `IslandRules` | when-to-show rules |
| `data/engagement/EngagementPolicy.kt` | 175 | Pure engagement rules, hard caps, quiet hours, `engagement_config` parsing (incl. D-86 `islandTipsEnabled` default `false`), FCM campaign & topic logic. | `EngagementConfig`, `EngagementPolicy`, `IslandNudge`, `UserFacts` | nudge caps, rules, topics, RC config |
| `data/model/LockScreenPrivacyPolicy.kt` | 76 | Lock-screen/sensitive redaction. | `LockScreenPrivacyPolicy` | privacy/redaction |
| `data/model/IslandPresentationPhase.kt` | 19 | Derives presentation phase from IslandState. | `IslandPresentationPhase`, `IslandState.presentationPhase` | phase logic used by engine traces |

## data/notification/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `data/notification/IslandBehaviorEngine.kt` | 1202 | Pure reducer for notification UX: reduce(state, event) -> decision + effects (preview timers, compact idle-out D-32, mini-island children, tap/close/promote). Owner decisions UX-C01..C15 live here. | `IslandInteractionOwnership`, `IslandPresentationTarget`, `IslandDomainAction`, `ChildLifecycle`, `ChildPrivacyPolicy` | any notification interaction rule (tap, pager, children, idle-out, resurfacing) |
| `data/notification/NotificationReducer.kt` | 254 | Immutable notification queue (NotificationQueueState) and queue events. | `NotificationQueueState`, `NotificationEvent`, `NotificationReducer` | queue ordering, selection after removal |
| `data/notification/NotificationEventPolicy.kt` | 51 | Classifies a posted notification (IGNORED/TRANSIENT/...) | `NotificationEventKind`, `NotificationEventDecision`, `NotificationEventPolicy` | whether a notification reaches the island at all |
| `data/notification/NotificationInterruptionPolicy.kt` | 86 | Decides how a queue change may affect the surface the user is reading. | `NotificationPresentationDecision`, `NotificationInterruptionPolicy` | preview vs child vs silent update |
| `data/notification/NotificationPriorityPolicy.kt` | 94 | Which notifications get the live-activity compact treatment. | `NotificationPriorityPolicy` | priority classification |
| `data/notification/IslandSuppressionTombstoneRegistry.kt` | 234 | Island-only dismiss tombstones + delivery milestone resurfacing (UX-C08/C09). | `IslandTombstone`, `DeliveryMilestone`, `MilestoneEvaluation`, `IslandSuppressionTombstoneRegistry` | dismissed item reappearing |
| `data/notification/ClockNotificationClassifier.kt` | 59 | Detects Android Clock timer/alarm/stopwatch notification families. | `ClockNotificationKind`, `classifyClockNotification` | Clock app payload changes |
| `data/notification/NotificationLayoutPolicy.kt` | 173 | Layout recipes + action presentation for the adaptive notification card. | `NotificationLayoutRecipe`, `NotificationActionPresentation`, `NotificationActionVisual`, `NotificationActionGlyph`, `NotificationLayoutPolicy` | expanded notification layout/actions |
| `data/notification/NotificationReplayGuard.kt` | 21 | Signatures that stop an expired preview replaying unchanged copy. | `NotificationReplayGuard` | duplicate previews |
| `data/notification/NotificationArtworkRepository.kt` | 270 | Async artwork extraction/downscale/cache. | `NotificationArtworkRepository` | notification images |

## data/preferences/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `data/preferences/AuroraPreferences.kt` | 1067 | DataStore preferences (all settings keys/flows) + billing record. | `BillingEntitlementRecord`, `AuroraPreferences` | a new setting |

## service/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `service/IslandOverlayService.kt` | 2067 | AccessibilityService that owns the overlay window (TYPE_ACCESSIBILITY_OVERLAY), collects IslandStateManager.currentState, maps it to IslandDemoState and renders DynamicIslandPill + LayeredMiniIslands; registers system receivers (power, ringer, USER_PRESENT, hotspot, Bluetooth) and runs gesture side effects. | `IslandOverlayService` | window size/touch region, gesture side effects, a new system broadcast trigger, Quick Controls actions |
| `service/IslandNotificationListener.kt` | 1011 | NotificationListenerService: normalises StatusBarNotification -> NotificationInfo, maps live activities (NotificationLiveActivityMapper), evaluates NotificationEventPolicy, tracks media sessions, posts to IslandStateManager; calls NotificationDebugRecorder in debug. | `IslandNotificationListener` | a notification is classified/parsed wrong, a new app/payload must be recognised, media/call notifications |
| `service/IslandStateManager.kt` | 1971 | Singleton coordinator: holds currentState: StateFlow<IslandState>, the notification queue and active live activities, runs IslandBehaviorEngine effects (timers, previews, idle-out), and exposes post*/clear* APIs for every producer. | `IslandStateManager` | which state wins, hold/linger durations, adding a post* API for a new producer |
| `service/ActionSystemController.kt` | 378 | Safe command boundary for Action Island (Quick Controls) system tiles; owns the torch callback (onTorchModeChanged) that drives the FLASHLIGHT activity. | `ActionSystemController` | Quick Controls tile behaviour, torch on/off |
| `service/AudioVolumeObserver.kt` | 104 | ContentObserver for media/ringer volume -> IslandStateManager.postVolumeLevel (volume HUD). | `AudioVolumeObserver` | volume HUD trigger |
| `service/VolumeStreamPolicy.kt` | 21 | Maps a volume stream to RINGER/MEDIA kind for the HUD. | `VolumeStreamPolicy` | which stream shows which HUD |
| `service/BatteryStateReceiver.kt` | 58 | Charging/battery broadcasts -> IslandStateManager.postCharging. | `BatteryStateReceiver` | charging alert trigger |
| `service/BluetoothAccessoryMonitor.kt` | 121 | Audio-profile observer; promotes known AirPods-style devices to a LiveActivity(AIRPODS). | `BluetoothAccessoryMonitor` | earbuds detection |
| `service/SystemLiveActivityMonitor.kt` | 237 | Network connectivity -> AIRPLANE_ALERT / MOBILE_DATA_ALERT live activities. | `SystemLiveActivityMonitor` | airplane / mobile-data alerts |
| `service/MediaRouteActivityMonitor.kt` | 94 | Live-video route selection -> screen-mirroring activity. | `MediaRouteActivityMonitor` | screen mirroring |
| `service/SatelliteActivityMonitor.kt` | 73 | Optional Android 16 satellite signal -> SATELLITE activity. | `SatelliteActivityMonitor` | satellite |
| `service/CallSessionCoordinator.kt` | 502 | Phone call session lifecycle (ringing/offhook/idle) feeding incoming/ongoing/summary states. | `CallSessionState`, `ActiveCallSession`, `CallSessionCoordinator` | call states and call summary |
| `service/TelephonyStateReceiver.kt` | 35 | PHONE_STATE broadcast receiver for call lifecycle. | `TelephonyStateReceiver` | telephony trigger |
| `service/CallScreeningCoordinator.kt` | 78 | Caller identity bridge via IslandCallScreeningService. | `CallScreeningCoordinator`, `CallScreeningRole`, `IslandCallScreeningService` | caller name/number on incoming call |
| `service/MediaPlaybackRegistry.kt` | 272 | Active media session snapshot + media commands used by the music island. | `MediaPlaybackSnapshot`, `MediaPlaybackRegistry` | music controls |
| `service/NotificationActionRegistry.kt` | 87 | Keeps notification PendingIntents/actions outside Compose; the listener registers, the overlay fires. | `NotificationActionRegistry` | notification action buttons / reply |
| `service/NotificationDebugRecorder.kt` | 89 | Debug-only (BuildConfig.DEBUG) JSONL recorder of every posted/removed notification with extras -> files/island_debug/notifications.jsonl. | `NotificationDebugRecorder` | never in release; extend fields when debugging a payload |
| `service/NotificationDiagnostics.kt` | 27 | PII-free metadata logging; TAG = "IslandEngine". | `NotificationDiagnostics` | log format |
| `service/PermissionUtils.kt` | 202 | Checks accessibility / listener / overlay permissions. | `PermissionUtils` | setup and permission checks |
| `service/engagement/Engagement.kt` | 420 | Opt-in engagement engine, `EngagementJobService` (6h periodic, ID `47201`), `EngagementMessagingService`, `EngagementDismissReceiver`; Mutex-guarded delivery, `AppLocaleContext` strings, FCM auto-init & token deletion on opt-out. | `Engagement`, `EngagementJobService`, `EngagementMessagingService`, `EngagementDismissReceiver` | nudge delivery, FCM opt-in/out, analytics events |

## ui/components/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/components/DynamicIslandPill.kt` | 3714 | The renderer (3.7k lines): IslandDemoState enum, IslandControlAction, the per-state content dispatch (when(state) ~L1295-1680), compact layout, gestures, companion bubble, morph layers. | `IslandDemoState`, `IslandControlAction`, `IslandDemoState.isCompactPresentation`, `IslandDemoState.usesCompanionBubble`, `IslandDemoState.resolvedHeight` | which composable a state draws, gestures on the pill, zero-shell-inset list |
| `ui/components/IslandFamilyGeometry.kt` | 236 | AppleIslandSpec (measured pt tokens x contentScale) + IslandFamilyGeometry.targets/target()/resolve()/cornerSmoothing() per IslandDemoState. | `IslandGeometryFamily`, `IslandGeometryTarget`, `IslandSurfaceGeometry`, `AppleIslandSpec`, `IslandFamilyGeometry` | any island width/height/radius/smoothing |
| `ui/components/IslandMorph.kt` | 362 | IslandMorphSpec springs (grow/shrink/waist/reflate/large ringer), planIslandMorph, IslandMorphController, bud neck drawing. | `IslandMorphKind`, `IslandDemoState.morphDomain`, `IslandDemoState.isLargeRinger`, `IslandDemoState.isFixedHeightPill`, `IslandDemoState.isAppleMeasured` | shape animation between states |
| `ui/components/IslandPresentationMapper.kt` | 85 | resolveOverlayDemoState(IslandState) -> IslandDemoState (used by service and debug fixtures). | `resolveOverlayDemoState` | a runtime state shows the wrong design |
| `ui/components/IslandContinuousShape.kt` | 71 | Continuous (squircle) corner path islandContinuousPath (figma-squircle port). | `IslandCornerCurve`, `islandCornerCurve`, `continuousIslandShape`, `islandContinuousPath` | corner curve shape |
| `ui/components/ReferenceSdpScale.kt` | 37 | Reference-app sdp scaling for expanded content slots. | `referenceSdpFactor`, `ReferenceSdpScale` | expanded content too big/small vs reference |
| `ui/components/IslandVisibilityTransitions.kt` | 32 | Show/hide enter/exit (alpha 550/50 ms). | `islandVisibilityEnter`, `islandVisibilityExit` | appear/disappear animation |
| `ui/components/LayeredMiniIslands.kt` | 304 | Child mini-islands under the main island (UX-C11..C15) - projection of engine state. | `ChildStackPresentation`, `IslandBehaviorState.childPresentation`, `ChildVisualPhase`, `LayeredMiniIslands`, `MiniNotificationIsland` | mini-island stack visuals |
| `ui/components/NotificationIsland.kt` | 563 | Expanded notification pager, inline reply, chronometer text. | `InlineReplyBox`, `NotificationIslandExpanded`, `NotificationChronometerText`, `IslandActionChip`, `resolveNotificationTemplate` | notification pager/reply UI |
| `ui/components/NotificationCard.kt` | 291 | AdaptiveNotificationCard - the one expanded notification card (D-25/D-28). | `AdaptiveNotificationCard` | expanded notification card |
| `ui/components/ActionControlIsland.kt` | 333 | Quick Controls expanded content + compact pill. | `ActionControlExpandedContent`, `ActionUtilitySlider`, `ActionSystemTile.toGlyph`, `ActionCustomShortcut.toGlyph`, `QuickControlChip` | Quick Controls island UI |
| `ui/components/SystemAlertsIsland.kt` | 611 | Reference/system alert contents (airplane, mirroring, mobile data, transit, shortcut, focus, AirDrop, satellite, Find My, moved-to-iPhone). | `AirplaneAlertContent`, `ScreenMirroringContent`, `MobileDataContent`, `TransitRouteContent`, `TurnByTurnNavigationContent` | those alert designs |
| `ui/components/StandByWeatherIslands.kt` | 628 | StandBy clock, weather, Ask AI, flashlight (legacy) islands. | `StandByDigitalClockExpanded`, `StandByAnalogClockExpanded`, `WeatherIslandExpanded`, `WeatherIslandCompact`, `FlashlightIslandExpanded` | those designs |
| `ui/components/RecordingIslands.kt` | 362 | Voice/screen recording compact + expanded composables. | `ScreenRecordingIslandExpanded`, `ScreenRecordingIslandCompact`, `VoiceRecordingIslandExpanded`, `VoiceRecordingIslandCompact`, `RecordingWaveformMini` | recording UI |

## ui/components/live/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/components/live/` | 398 | Delivery, Flight, Sports, Basketball, Cricket, Navigation compact/expanded composables. | `BasketballIsland`, `CricketIsland`, `DeliveryIsland`, `FlightIsland`, `LiveIslandComponents` | those live-activity designs |

## ui/island/compact/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/island/compact/AppleCompactPills.kt` | 326 | Apple-measured compact pills: AppleCallCompact, AppleMusicCompact, AppleChargingCompact, AppleAirPodsCompact, AppleRingerCompact, AppleRingerLarge, AppleRecordingDot. | `AppleCallCompact`, `AppleMusicCompact`, `AppleChargingCompact`, `AppleAirPodsCompact`, `AppleRingerCompact` | Apple compact pill content/padding |
| `ui/island/compact/CompactLiveActivityPills.kt` | 252 | CompactTimerPill, CompactStopwatchPill, CompactAlarmPill and generic live-activity compact. | `CompactTimerPill`, `CompactStopwatchPill`, `CompactAlarmPill`, `rememberChronometerSeconds`, `formatClockSeconds` | timer/alarm/stopwatch compact |
| `ui/island/compact/CompactNotificationPill.kt` | 87 | Compact notification (icon + count label). | `stackCountLabel`, `CompactNotificationPill` | compact notification look |
| `ui/island/compact/CompactSystemPills.kt` | 274 | Battery, Bluetooth, ringer, hotspot, privacy compact pills. | `CompactBatteryPill`, `CompactBluetoothPill`, `CompactRingerModePill`, `CompactHotspotPill`, `CompactPrivacyIndicatorPill` | those compact pills |

## ui/island/expanded/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/island/expanded/AppleTimerExpanded.kt` | 166 | Timer/stopwatch expanded (pause/reset + orange time), IslandAlarmExpanded. | `AppleTimerSecondary`, `AppleTimerExpanded`, `IslandAlarmExpanded`, `rememberStopwatchMillis`, `formatStopwatch` | timer expanded layout |
| `ui/island/expanded/AppleSystemCards.kt` | 163 | AppleAlarmExpanded, AppleFaceUnlockCompact (Face ID card), AppleFlashlightCompact, AppleFlashlightCard. | `AppleAlarmExpanded`, `AppleFaceUnlockCompact`, `AppleFlashlightCompact`, `AppleFlashlightCard` | alarm / Face ID / flashlight |
| `ui/island/expanded/IslandExpandedScaffold.kt` | 138 | The one expanded layout (D-25): header row, close button, round controls. | `IslandExpandedScaffold`, `IslandLine`, `IslandCloseButton`, `IslandRoundControl` | shared expanded padding/structure |
| `ui/island/expanded/ExpandedMusicCard.kt` | 241 | Expanded music card. | `ExpandedMusicCard` | music expanded |
| `ui/island/expanded/ExpandedCallCard.kt` | 161 | Incoming and ongoing call cards. | `ExpandedIncomingCallCard`, `IncomingCallControls`, `ExpandedOngoingCallCard` | call expanded |
| `ui/island/expanded/ExpandedLiveActivityCards.kt` | 163 | Earbuds, map navigation, recording (voice memo / screen recording) expanded cards. | `ExpandedEarbudsCard`, `earbudBatteries`, `ExpandedMapNavigationCard`, `ExpandedRecordingCard`, `IslandStopButton` | those cards |
| `ui/island/expanded/ExpandedBatteryCard.kt` | 127 | Charging / low battery / volume alert cards. | `ExpandedChargingCard`, `VolumeAlertMode`, `ExpandedVolumeAlertCard`, `ExpandedLowBatteryCard` | battery alert |
| `ui/island/expanded/ExpandedRingerCard.kt` | 135 | ReferenceRingerBanner (Silent/Ring one-row alert). | `ReferenceRingerBanner`, `ReferenceRingerCompactPill` | ringer banner |

## ui/island/kit/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/island/kit/IslandKit.kt` | 243 | The only allowed in-island elements: IslandAccent colours, IslandButton, IslandTextButton, IslandBadge, IslandGlyphTile, progress, etc. (D-28). | `IslandAccent`, `IslandButtonStyle`, `IslandButton`, `IslandTextButton`, `IslandBadge` | a button/colour inside the island |

## ui/island/model/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/island/model/IslandStateInventory.kt` | 546 | Inventory of reference layout states (categories, specs). | `IslandCategory`, `ReferenceIslandStateSpec`, `IslandStateInventory` | state inventory / QA catalog |

## ui/island/tokens/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/island/tokens/IslandLayout.kt` | 54 | IslandLayout/IslandType tokens (D-25): insets, gaps, control sizes, type scale. | `IslandLayout`, `IslandType` | padding/type tokens inside expanded islands |
| `ui/island/tokens/IslandReferenceTokens.kt` | 145 | Tokens extracted from reference-app layout resources (e.g. CompactHorizontalPadding). | `IslandReferenceTokens` | reference-derived spacing |
| `ui/island/tokens/IslandMotionTokens.kt` | 33 | Older motion tokens (StandardStiffness 450, PressScale 0.96). | `IslandMotionTokens` | legacy; prefer IslandMorphSpec/AppMotion |

## ui/kit/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/kit/AppKit.kt` | 1001 | Settings-app components: AppScreen, AppLargeTitle, AppTopBar, AppListCard, rows... (UI_RULES component contract). | `AppBackground`, `AppScreen`, `AppLargeTitle`, `AppTopBar`, `AppIconButton` | settings-app building blocks |
| `ui/kit/AppControls.kt` | 586 | AppSwitch, AppButton, AppSegmented, AppSlider, tabs. | `AppSwitch`, `AppButtonStyle`, `AppButton`, `AppScrollableTabs`, `AppSegmented` | settings-app controls |

## ui/motion/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/motion/AppMotion.kt` | 341 | App + island spring tokens: islandSpring, bubbleSplit/Merge, swipeSnapBack, content, press/toggle/layout/settle/selection; pressScale, reveal, breathing. | `AppMotion`, `rememberPressScale`, `Modifier.pressScale`, `Modifier.appReveal`, `revealOffset` | any non-morph animation timing |

## ui/navigation/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/navigation/AppKey.kt` | 87 | Nav3 keys for every screen, startup stack, analytics names, stack helpers. | `AppKey`, `startupStack`, `screenName`, `openOrBringForward`, `resetTo`, `pop` | adding a screen |
| `ui/navigation/AppNavHost.kt` | 166 | NavDisplay + one entry per key (screen wiring, back = pop). | `AppNavHost` | app navigation |
| `ui/navigation/StackScene.kt` | 275 | Stack scene ported from AIMESS (D-40): push/pop motion, predictive back card, parent kept composed. | `StackSceneStrategy`, `StackScene`, `NavMotion`, `LocalIsKeptWarmBehindChild` | back gesture / screen transition look |

## ui/screens/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/screens/MainContainerScreen.kt` | 577 | Main hub (Nav3 root entry): tabs kept composed once visited + floating dock; opens screens via `onOpen(AppKey)`. | `MainContainerScreen`, `TabLayer` | hub tabs, dock, exit dialog |
| `ui/screens/PlaygroundScreen.kt` | 718 | Island tab: live preview hub inside the app. | `PlaygroundScreen` | in-app island preview |
| `ui/screens/LiveActivitiesScreen.kt` | 1708 | Live Activities tab; can post demo activities to IslandStateManager. | `LiveCapabilityBadge`, `LiveActivitiesScreen` | live activity settings/demos |
| `ui/screens/OnboardingScreen.kt` | 598 | First-run onboarding. | `OnboardingScreen` | onboarding |
| `ui/screens/PermissionScreen.kt` | 608 | Permission setup flow. | `PermissionItemData`, `PermissionScreen` | permission UX |
| `ui/screens/QuickControlScreen.kt` | 742 | Quick Controls customisation. | `QuickControlScreen` | Action Island settings |

## ui/theme/

| File | Lines | Responsibility | Key symbols | Edit here when |
|---|---|---|---|---|
| `ui/theme/AppTheme.kt` | 794 | App theme tokens (colours, fonts, spacing, radius) for the settings app. | `AppWindowSize`, `AppThemeMode`, `AppColorTokens`, `AppFontTokens`, `AppColorTokens.surfaceGradient` | settings-app look |
| `ui/theme/IslandColors.kt` | 105 | Island colour half of the design system. | `IslandColors` | island colours |

## Island Style Studio + freemium (D-87 / D-88)

Report: [PRODUCT_AUDIT_D87](01-product/PRODUCT_AUDIT_D87.md). Rows marked * did not exist yet on 2026-12-10 (being written); confirm the file before relying on a symbol.

| File | Responsibility | Key symbols | Edit here when |
|---|---|---|---|
| `data/style/IslandStyle.kt` | Style model: sparse `IslandStyle` (null = inherit), resolved per-family sheet, presets, trial, document. | `StyleFamily`, `IslandMaterial`, `IslandTextWeight`, `MotionPreset`, `IslandFill`, `IslandBorder`, `IslandStyle`, `ResolvedIslandStyle`, `IslandStyleSheet`, `StylePreset`, `StyleTrial`, `StyleDocument` | a style field, its range, merge or sanitize |
| `data/style/IslandStyleRepository.kt` | `StyleDocument` JSON under DataStore key `island_style_doc`; legacy-key migration; effective sheet = doc + trial + entitlements (locked fields stripped, kept in `lockedDraft`); apply, presets, 60 s trial (5/day). | `IslandStyleRepository`, `ApplyResult`, `TrialResult`, `SaveResult`, `TRIAL_MILLIS`, `TRIALS_PER_DAY` | persistence, migration, trial, apply result |
| `data/style/BuiltInPresets.kt` | Built-in presets, stable ids, free / Pro / seasonal. | `BuiltInPresets`, `BuiltInPreset`, `DEFAULT_ID` | add or retune a preset |
| `data/style/StyleCodec.kt` | `BNSTYLE1:` base64url-deflate share text + JSON; 16 KB cap; sanitize on import. | `StyleCodec.encode`, `StyleCodec.decode`, `StyleCodec.toJson` | import / export format |
| `ui/components/IslandStyleFamilies.kt` | Exhaustive `IslandDemoState` → `StyleFamily` map (a new state does not compile until mapped). | `IslandDemoState.styleFamily` | a new state, or a state changes family |
| `ui/components/IslandStyleLocal.kt` * | Composition local the renderer reads; provided by `IslandOverlayService` (live) and the editor stage (draft). | `LocalIslandStyle` | how the style reaches the pill |
| `ui/screens/style/StyleStudioScreen.kt` * | Studio: live stage per family, preset gallery (Built-in / Mine / Pro + Try), family list, import / export. | `StyleStudioScreen` | studio layout / entry points |
| `ui/screens/style/StyleEditorScreen.kt` * | Editor: sticky live preview, Appearance / Layout / Motion / Behaviour tabs, inherited chips, reset, save preset, apply. | `StyleEditorScreen` | editor controls |
| `data/premium/Entitlements.kt` | The one premium gate: `Feature` catalog + Remote Config per-feature overrides over `EntitlementManager`. | `Feature`, `Entitlements.isPro`, `Entitlements.canUse`, `canUseFlow`, `canUseResolved` | a feature moves between free and Pro |
| `data/premium/StyleGate.kt` | Pro features a style or document needs (checked at apply); strip to free fallbacks; preset quotas. | `StyleGate.required`, `StyleGate.strip`, `FREE_USER_PRESETS`, `PRO_USER_PRESETS` | a new Pro style field or quota |
| `data/analytics/StyleAnalytics.kt` | Studio / editor / preset / trial / gate events with low-cardinality params. | `StyleAnalytics` (`studioOpened`, `editorOpened`, `fieldCommitted`, `applied`, `presetApplied`, ...) | a new style event |
| `ui/dialogs/ContextualPaywallSheet.kt` * | Paywall sheet opened from a locked control: trigger + feature, mini stage of the locked look, Try 60 s, Upgrade. | `ContextualPaywallSheet` | contextual upsell copy / layout |

## Debug / playground

| File | Responsibility | Edit here when |
|---|---|---|
| `app/src/debug/java/com/blur/notch/notificationbar/playground/DynamicIslandPlaygroundActivity.kt` | Debug-only exported activity (Island Lab). Extras: gallery_state=<IslandDemoState name> renders that state; scenario_sheet=true; start_overlay=true; run_benchmark=true. | previewing states the emulator cannot trigger |
| `app/src/debug/java/com/blur/notch/notificationbar/playground/PlaygroundModel.kt` | Playground state model / scripted sequences. | playground scenarios |
| `app/src/main/java/com/blur/notch/notificationbar/playground/PlaygroundGallery.kt` | Gallery renderer used by gallery_state (forces reduced motion). | gallery screenshots |

## Other files in these packages (symbols only)

| File | Key symbols |
|---|---|
| `service/AutoStartManager.kt` | `AutoStartManager` |
| `service/AutoStartSettings.kt` | `AutoStartOem`, `AutoStartSettings` |
| `service/BackButtonManager.kt` | `BackButtonManager` |
| `service/BootCompletedReceiver.kt` | `BootCompletedReceiver` |
| `service/CallActionLauncher.kt` | `CallActionLauncher` |
| `service/CallSummaryNotifier.kt` | `CallSummaryNotifier` |
| `service/CallSystemController.kt` | `CallSystemController` |
| `service/PhoneActionLauncher.kt` | `PhoneActionLauncher` |
| `data/model/AccessibilityForegroundPackagePolicy.kt` | `AccessibilityForegroundPackagePolicy` |
| `data/model/ActionIslandReconciliation.kt` | `reconcilePinnedApps` |
| `data/model/AppLanguage.kt` | `AppLanguage`, `AppLanguages` |
| `data/model/CallRecord.kt` | `CallDirection`, `DurationAccuracy`, `CallRecord` |
| `data/model/DummyData.kt` | `DummyData` |
| `data/model/IslandActivationPolicy.kt` | `IslandActivationStatus`, `IslandActivationSnapshot`, `IslandActivationPolicy` |
| `data/model/IslandGeometryConstraints.kt` | `IslandGeometryConstraints` |
| `data/model/IslandPresentationOwnershipPolicy.kt` | `IslandPresentationOwnershipPolicy` |
| `data/model/OverlaySystemSurfacePolicy.kt` | `OverlaySystemSurfacePolicy` |
| `data/model/SetupCompletionPolicy.kt` | `requiredSetupIsComplete` |
| `data/model/SetupReadiness.kt` | `SetupAction`, `SetupReadiness` |
| `data/model/StartupRoutePolicy.kt` | `StartupRoute`, `initialStartupRoute`, `startupRouteForIntent` |
| `data/notification/CallNotificationPolicy.kt` | `CallNotificationPolicy` |
| `data/notification/IslandEventTrace.kt` | `IslandTraceRecord`, `IslandEventTrace` |
| `data/notification/NotificationActionDispatch.kt` | `NotificationDispatchOutcome`, `NotificationActionDispatch` |
| `data/notification/NotificationChronometerPolicy.kt` | `NotificationChronometerPolicy` |
| `data/notification/NotificationContentResolver.kt` | `ResolvedNotificationContent`, `resolveNotificationContent` |
| `data/notification/NotificationDisplayDurationPolicy.kt` | `NotificationDisplayDurationPolicy` |
| `data/notification/NotificationPagerSelectionPolicy.kt` | `NotificationPagerSelectionPolicy` |
| `data/notification/NotificationPresentationPolicy.kt` | `NotificationPresentationType`, `NotificationPresentationPolicy`, `NotificationSensitiveContentPolicy` |
| `data/notification/NotificationReplyLifecyclePolicy.kt` | `NotificationReplyLifecyclePolicy` |
| `data/notification/NotificationSourceEpochs.kt` | `NotificationSourceEpochs` |
| `data/notification/NotificationVisibilityState.kt` | `NotificationVisibilityState` |
| `data/notification/ReplyDraftStore.kt` | `ReplyDraftStore`, `ReplyDraftMemory` |
| `data/liveactivity/LiveActivitySourceActionPolicy.kt` | `LiveActivitySourceActionPolicy` |
| `data/liveactivity/SatelliteSurfacePolicy.kt` | `satelliteActivityFor` |
| `data/liveactivity/ScreenMirroringRouteMapper.kt` | `mapScreenMirroringRoute` |
| `ui/components/AdaptiveBannerAdSlot.kt` | `AdaptiveBannerAdSlot` |
| `ui/components/AppleIcons.kt` | `AppleGlyph`, `AppleIcon`, `DrawScope.drawAppleGlyph`, `AppleGlyph.figmaInkSize` |
| `ui/components/AppText.kt` | `AppText` |
| `ui/components/CallSummaryIsland.kt` | `CallSummaryExpandedContent`, `callSummaryElapsedLabel`, `CallSummaryActionButton`, `formatCallDuration` |
| `ui/components/ChargingIsland.kt` | `batteryColorFor`, `ChargingIslandMain`, `BatteryIcon`, `MiniBatteryCapsule` |
| `ui/components/CompactMusicIsland.kt` | `CompactMusicIslandMain`, `AlbumArtThumb`, `CompactMusicIslandSide`, `artworkPalette` |
| `ui/components/ContactAvatar.kt` | `ContactAvatar` |
| `ui/components/DownloadProgressIsland.kt` | `DownloadProgressExpandedContent`, `DownloadScaffold`, `DownloadProgressCompactContent`, `CircularProgressRing` |
| `ui/components/DynamicNotchParent.kt` | `DynamicNotchParent`, `mapIslandStateToDemoState` |
| `ui/components/HomePremiumStatusCard.kt` | `HomePremiumStatusCard` |
| `ui/components/IncomingCallIsland.kt` | `IncomingCallIsland` |
| `ui/components/IslandActionSystem.kt` | `IslandActionStyle`, `IslandSemanticAccent`, `IslandActionPill`, `IslandIconAction` |
| `ui/components/IslandActivationCard.kt` | `IslandActivationCard` |
| `ui/components/IslandAnimations.kt` | `IslandAnimations`, `Modifier.islandEntranceAnimation` |
| `ui/components/IslandColorPicker.kt` | `IslandColorPicker` |
| `ui/components/IslandContentViewport.kt` | `IslandContentViewport` |
| `ui/components/IslandControlAvailability.kt` |  |
| `ui/components/IslandGeometryObserver.kt` | `IslandGeometryObserver`, `Modifier.islandInspectableRegion` |
| `ui/components/IslandLayoutPreviews.kt` |  |
| `ui/components/IslandPillAction.kt` | `IslandPillAction` |
| `ui/components/IslandRenderSettings.kt` | `IslandRenderSettings`, `IslandMotionCurve`, `IslandMotionSettings` |
| `ui/components/LiveActivityControlPolicy.kt` | `LiveActivityControlPolicy` |
| `ui/components/metaball/MetaballShader.kt` |  |
| `ui/components/metaball/MetaContainer.kt` | `MetaContainer` |
| `ui/components/metaball/MetaEntity.kt` | `MetaEntity` |
| `ui/components/metaball/Modifiers.kt` | `Modifier.customBlur` |
| `ui/components/MusicPlayerIsland.kt` | `MusicPlayerIsland`, `AppleAudioScrubber` |
| `ui/components/NativeAdCard.kt` | `NativeAdCard` |
| `ui/components/NativeAdShimmer.kt` | `NativeAdSize`, `NativeAdShimmer` |
| `ui/components/NotificationArtwork.kt` | `NotificationArtwork` |
| `ui/components/OngoingCallIsland.kt` | `OngoingCallVariant`, `OngoingCallIslandMain`, `OngoingCallIslandSide`, `OngoingCallIslandBanner` |
| `ui/components/PackageIcon.kt` | `PackageIcon` |
| `ui/components/PrecisePixelControl.kt` | `PrecisePixelControl` |
| `ui/components/ReferenceActivityFamilies.kt` | `TransportReferenceContent`, `GroupCallReferenceContent`, `TimerImageReferenceContent`, `FlightTrackerReferenceContent` |
| `ui/components/RemoveAdsInlineCta.kt` | `RemoveAdsInlineCta` |
| `ui/components/RingerModeIsland.kt` | `RingerModeIsland`, `RingerModeGlyph`, `RingerModeIslandExpanded` |
| `ui/components/TimerIsland.kt` | `TimerProgressRing` |
| `ui/components/UriArtwork.kt` | `UriArtwork` |
| `ui/components/WaveformAnimation.kt` | `WaveformAnimation` |
| `ui/island/compact/CompactCallPill.kt` | `CompactCallPill` |
| `ui/island/compact/CompactMusicPill.kt` | `CompactMusicPill` |
| `ui/island/compact/CompactSportsPill.kt` | `CompactSportsPill` |
| `ui/island/expanded/ExpandedBluetoothCard.kt` | `ExpandedBluetoothCard`, `ExpandedMultiBluetoothCard`, `ExpandedVolumeCard` |
| `ui/island/expanded/ExpandedControlsCard.kt` | `ExpandedControlsCard` |
| `ui/island/expanded/ExpandedPromoCard.kt` | `WelcomeIslandCard` |
| `ui/island/expanded/ExpandedWeatherCard.kt` | `ExpandedWeatherCard`, `ExpandedStandbyClockCard`, `ExpandedSportsCard`, `ExpandedExpiryAlertCard` |
| `ui/island/expanded/IslandScoreboard.kt` | `LiveScoreboardCard`, `ScoreboardBody`, `RowScope.AllMatchesAction`, `RefreshScoreControl` |
| `ui/island/kit/IslandPaywallCard.kt` | `IslandPaywallCard` |
| `ui/island/model/IslandContentModels.kt` | `CompactCallModel`, `CompactMusicModel`, `CompactNotificationModel`, `CompactSystemModel` |
| `ui/island/primitives/ReferenceBorderGlow.kt` | `Modifier.referenceBorderGlow` |
| `ui/island/primitives/ReferenceCircularProgress.kt` | `ReferenceCircularProgress` |
| `ui/island/primitives/ReferenceEqualizerBars.kt` | `ReferenceEqualizerBars` |
| `ui/island/primitives/ReferenceSquircleAvatar.kt` | `ReferenceSquircleAvatar` |
| `ui/island/primitives/ReferenceWaveformView.kt` | `ReferenceWaveformView` |
| `ui/screens/AboutScreen.kt` | `AboutScreen`, `Context.shareAuroraApp` |
| `ui/screens/AppBlacklistScreen.kt` | `BlacklistMode`, `AppBlacklistScreen` |
| `ui/screens/BatteryOptimizationScreen.kt` | `BatteryOptimizationScreen` |
| `ui/screens/BatterySettingsScreen.kt` | `BatteryLiveMetrics`, `BatterySettingsScreen` |
| `ui/screens/BluetoothSettingsScreen.kt` | `BluetoothSettingsScreen` |
| `ui/screens/BorderAnimationScreen.kt` | `BorderAnimationScreen` |
| `ui/screens/CallSettingsScreen.kt` | `CallSettingsScreen` |
| `ui/screens/DisplaySettingsScreen.kt` | `DisplaySettingsScreen` |
| `ui/screens/FAQScreen.kt` | `FAQScreen` |
| `ui/screens/FeedbackScreen.kt` | `FeedbackCategory`, `FeedbackScreen` |
| `ui/screens/GesturesConfigScreen.kt` | `GesturesConfigScreen` |
| `ui/screens/GiveUsTreatScreen.kt` | `GiveUsTreatScreen` |
| `ui/screens/HelpGuideScreen.kt` | `HelpGuideScreen` |
| `ui/screens/HideInAppsScreen.kt` | `HideInAppsScreen` |
| `ui/screens/LanguageScreen.kt` | `LanguageScreen` |
| `ui/screens/MusicSettingsScreen.kt` | `MusicSettingsScreen` |
| `ui/screens/NotificationSettingsScreen.kt` | `NotificationSettingsScreen` |
| `ui/screens/OrderTrackingSettingsScreen.kt` | `OrderTrackingSettingsScreen` |
| `ui/screens/OtherNotchSettingsScreen.kt` | `OtherNotchSettingsScreen` |
| `ui/screens/PlaygroundCatalog.kt` | `PlaygroundStateItem`, `PlaygroundStateItem.experienceCategory` |
| `ui/screens/PremiumScreen.kt` | `PremiumScreen` |
| `ui/screens/ReferralProgramScreen.kt` | `ReferralProgramScreen` |
| `ui/screens/SettingsVaultScreen.kt` | `SettingsVaultScreen` |
| `ui/screens/SmallChargingNotchAnimScreen.kt` | `SmallChargingNotchAnimScreen` |
| `ui/screens/SoundSettingsScreen.kt` | `SoundSettingsScreen` |
| `ui/screens/StartupSplashScreen.kt` | `StartupSplashScreen` |
| `ui/screens/StudioScreen.kt` | `StudioScreen` |
| `ui/screens/ThemeSettingsScreen.kt` | `ThemeSettingsScreen` |
| `ui/screens/WeatherSettingsScreen.kt` | `WeatherSettingsScreen` |
| `ui/kit/AppDialog.kt` | `AppDialog`, `AppSheet` |
| `ui/kit/AppInputs.kt` | `AppSearchField`, `AppInstalledAppRow` |
| `ui/kit/AppPaywallComponents.kt` | `AuroraProHeroCard`, `AuroraBenefitTiles`, `AppPlanSelectorRow`, `AppFreeVsProComparisonCard` |

Ads (full detail: [ADS_MONETIZATION](ADS_MONETIZATION.md)):

| File | Symbols |
|---|---|
| `data/premium/AdsInitializer.kt` | `AdsInitializer` (only MobileAds.initialize) |
| `data/premium/AdPreloadManager.kt` | `AdPreloadManager` (interstitial/app-open/rewarded preloaders) |
| `data/premium/FullscreenAdCoordinator.kt` | `FullscreenAdCoordinator`, `FullscreenAdPolicy`, `FullscreenAdLimits` |
| `data/premium/AdAccess.kt` | `AdRuntime`, `AdFreePolicy`, `AdPlacements` |
| `data/premium/InterstitialAdGateway.kt`, `AppOpenAdGateway.kt` | `InterstitialAds`, `AppOpenAds` |
| `data/analytics/AdAnalytics.kt` | `AdAnalytics`, `AdSkipReason` |
| `ui/components/QuietBannerPlacement.kt` | `QuietBannerPlacement`, `QuietNativePlacement` |

Out of scope here: `data/analytics`, `data/premium`, `data/release`, `ui/dialogs` (ads, billing, analytics, dialogs). Cross-package deps per file: see `depends_on_packages` in code_map.json.
