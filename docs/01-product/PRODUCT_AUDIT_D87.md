---
title: Product audit + Island Style Studio + freemium plan (D-87 / D-88)
summary: Owner-requested audit (A-H) of what works, what is dead, the island state inventory by style family, the customization roadmap, free vs Pro matrix, revenue strategy, UX, architecture and the prioritized build plan.
tags: [product, audit, monetization, customization, premium, style]
---
# Product audit — Island Style Studio + freemium (D-87 / D-88)

**Date:** 2026-12-10. **Decisions:** [D-87, D-88](DECISIONS.md). **Paths** are relative to `S = app/src/main/java/com/blur/notch/notificationbar/`.
**Evidence tags:** **V** = verified in source this session · **R** = reported by the 2026-12-10 audit/research agents, not re-read here · **I** = inferred / recommendation.

## TL;DR
- The island engine is strong (86 states, D-85/D-86 interaction contract). The **settings layer is not**: ~55 of 172 stored settings have a UI and no consumer, and the paywall sells features that do not exist.
- Nobody in the market ships **per-state styling**. That is the product: one global style + sparse overrides for 10 families, live preview, presets, share codes, try-before-buy.
- Monetize with an honest **Lifetime-first** paywall, contextual upgrade moments and a 60 s try. Weekly off by default. One gate (`Entitlements`).

---

## A. Existing product audit

### A1. What works (V)
| Area | State |
|---|---|
| Island engine | 17 `IslandState` → 86 `IslandDemoState` (`resolveOverlayDemoState`), measured geometry (`IslandFamilyGeometry`), spring morphs (`IslandMorph`) |
| Interaction | D-85 tap model + scenario playbook; D-86 items 2-17 (shade hide, status-icon guard, Live Updates, sticky swipe, landscape dot, a11y, keep-alive) |
| Producers | Notifications, media sessions, calls, ringer/volume, charging, Bluetooth, hotspot, 30 `LiveActivityKind`s |
| Ads | Next-Gen SDK, consent first, caps + RC switches (D-60..D-66); paid users get no SDK init |
| Billing | One app-scoped `PlayBillingPremiumAccessGateway`, foreground re-check (D-66) |

### A2. Dead settings — UI, no consumer (R, ~55 of 172 keys)
| Group | Keys |
|---|---|
| Shape / layout | `notch_corner_radius_small`, `notch_corner_radius_big`, `notch_max_expanded_width`, `notch_landscape_style`, `notch_auto_expand_active` |
| Motion | `notch_animation_physics` |
| Border | `notch_border_small`, `notch_border_expanded`, `border_animation_speed` (border never animates: static gradient), `border_animation_trigger` |
| Colour / pulse | `notch_by_app_color_enabled`, `pulse_scale`, `pulse_duration` |
| Music | `music_scrubber`, `music_album_blur_bg`, `music_show_10s_skip`, `music_rotating_artwork`, `music_audio_only_filter`, `blocked_music_packages`, `waveform_style` |
| Calls | `call_system_enabled`, `call_voip_enabled`, `call_show_ongoing_notch`, `call_ongoing_has_end_button`, `call_ongoing_width`, `call_lock_screen_incoming`, `call_game_mode_*` |
| Battery | `battery_charging_anim_style`, `battery_charging_anim_timeout`, `battery_wake_on_charge`, `battery_low_threshold` (code hardcodes `< 20`, V: `IslandPresentationMapper.kt:21`), `battery_full_alert_enabled` |
| Bluetooth / weather | all `bluetooth_*`; `weather_*` (4) |
| Other notch | `dual_notch_*`, `camera_hide_notch`, `camera_offset`, `idle_auto_hide_clickable`, `idle_auto_hide_circle_size`, `hide_island_on_lock`, `touch_vibrate_enabled` |
| Order tracking | screen exists, values **not persisted** |

### A3. Hidden / orphan keys — no UI and no consumer (R)
`display_duration`, `active_theme`, `notif_expanded_disappear_seconds`, `notch_width_px`, `notch_height_px`, `call_wave_*_color`, `call_summary_theme`, `live_alert_{silent,vibrate,ring,...}`.

### A4. Incomplete / misleading
| Issue | Evidence | Fix (D-88) |
|---|---|---|
| No themes or presets; customization = 4 width buttons | R | Style Studio |
| Paywall promises "every island style/animation", "custom colours/glow", "All 60 islands", "display duration" — none exist or are gated | R | Copy lists only real gated features |
| Exit offer "See the discount" has no discount; copy says "24h", pass is 168 h | R | Honest copy, hours from config |
| Gates scattered: live `PremiumFeaturePolicy` + dead `FeatureEntitlementPolicy` / `EntitlementManager.canUse` + raw `isProActive` (`IslandOverlayService` ~1456, `MusicSettingsScreen` ~157, `ActionIslandRepository` ~74/110/156) | R | One `Entitlements` gate |
| `ProPaywallSheet` ignores plan flags | R | Respect RC flags |
| No way to fake Pro in debug → free/Pro not QA-able | R | Debug entitlement override |
| `LimitedPremiumActivatedDialog` ("Ads are off") | V (file in `ui/dialogs/`) | Delete |

### A5. Billing and ads (R unless marked)
| Item | State |
|---|---|
| Products | subs weekly / monthly / yearly + in-app lifetime |
| Offer pick | `firstOrNull` offer (no explicit base-plan / offer choice) |
| Verification | none server-side; 7-day offline grace; no expiry / grace / hold handling beyond foreground re-check |
| Ads | off by default in release (`adsEnabled=false` until real unit ids, V: ADS_MONETIZATION); paid-only ad-free, trial / rewarded still see ads (D-60) |

---

## B. Island state inventory (V)

17 `IslandState` variants (`data/model/IslandState.kt`): Hidden, Minimal, Music, OngoingCall, CallSummary, IncomingCall, Notification, NotificationWithMusic, Charging, RingerMode, RingerVolume, MediaVolume, BluetoothDevice, ActionControl, PremiumExpiry, Welcome, LiveActivity.
30 `LiveActivityKind`s (`data/model/LiveActivityModels.kt`). **86** `IslandDemoState`s (`ui/components/BlurNotchPill.kt`; the earlier estimate of 105 was wrong), mapped exhaustively to 10 families in `ui/components/IslandStyleFamilies.kt`.

| Family | # | States | Customization opportunities |
|---|---|---|---|
| IDLE | 5 | Idle, Minimal, IdleWidget, PrivacyDotCompact, StandByClockExpanded | fill (dark clamp default), width, corner, flat top, glow border, idle widget accent |
| MUSIC | 2 | MusicCompact, MusicExpanded | art-tinted fill, glow, equaliser accent, text scale; free override family |
| CALLS | 7 | CallCompact, CallExpanded, CallSummaryExpanded, VideoCallCallExpanded, SharedMediaCallExpanded, OngoingCallBanner, CallAvatars | accent tint, fill; answer/decline colours stay semantic |
| NOTIFICATIONS | 5 | NotificationCompact, NotificationStacked, NotificationWithMusicCompact, NotificationExpanded, NotificationImage | material (Frosted), preview duration 2-8 s, text weight |
| POWER | 4 | ChargingCompact, ChargingExpanded, LowBatteryCompact, LowBatteryExpanded | accent (charge green), glow, motion preset |
| CONNECTIVITY | 10 | BluetoothConnected, BluetoothConnecting, EarbudsConnected, HotspotCompact, AirplaneAlert, MobileDataAlert, SatelliteConnected, ScreenMirroringAlert, NearbyShareActivity, MovedToPhone | accent, fill, compact width |
| TIMERS | 5 | TimerCompact, TimerExpanded, TimerImage, StopwatchCompact, StopwatchExpanded | accent (orange default), fill, text weight |
| LIVE | 24 | Delivery×2, Flight×2, FlightTrackerExpanded, Sports×2, Basketball×2, Cricket×2, Navigation×2, TransportActivity, TransitRouteAlert, DownloadCompact, DownloadExpanded, TransferExpanded, VoiceMemo×2, ScreenRecording×2, RecordingSavedExpanded, WeatherExpanded | material, fill, accent, compact width |
| HUDS | 17 | Silent/Vibrate/Normal compact + large, SilentModeExpanded, RingerModeExpanded, RingerVolumeCompact, MediaVolumeCompact, FaceUnlockCompact, FaceCheckPill, FingerprintUnlockCompact, FlashlightCompact, FlashlightExpanded, FocusModeExpanded, LocatorAlert | motion preset, fill, haptic |
| SYSTEM | 7 | ActionControlCompact, ActionControlExpanded, PremiumExpiryExpanded, WelcomeExpanded, SubscriptionPricing, ShortcutExpanded, SystemEventAlert | inherits global only (no override UI for promo states) |

---

## C. Customization roadmap
| Phase | Scope |
|---|---|
| v1 (D-87) | Global style + sparse per-family overrides; editor with live stage; 12+ built-in presets; 3 / 50 saved user presets; `BNSTYLE1:` share text + `.bnstyle.json` import/export; fake materials Solid / Tinted / Frosted; opt-in animated glow |
| v1 fields | fill (solid / 2-3-stop gradient), material, opacity 0.80-1, border colour/width/glow, cornerScale 0.6-1 + smoothing, flat top, text scale 0.9-1.15 + weight, accent tint, compact widthScale 0.8-1.2, pillHeightScale 0.9-1.15, motion preset + speed 0.8-1.2, preview duration 2-8 s, haptic |
| Dropped | icon packs, padding / alignment, sound (no consumer, intrusive) |
| Later | real backdrop-blur spike behind `isCrossWindowBlurEnabled`; preset packs as in-app SKUs (`blurnotch_pack_*`); per-app × per-state overrides; seasonal preset drops via RC |

---

## D. Free vs Pro matrix (D-88; Remote Config `freeFeatures` can move any row)
| Area | Free | Pro |
|---|---|---|
| Island core, all states, gestures, reliability, privacy, permissions | ✓ | ✓ |
| Global style: solid colour, width, corner, flat top, 3 motion presets (Snappy/Smooth/Calm), preview duration, haptic | ✓ | ✓ |
| Per-family overrides | 1 family (Music) | all 10 |
| Gradient fill, Frosted material, animated glow border, Bouncy/Liquid motion, text weight | preview + 60 s try | ✓ |
| Built-in presets | 4 | 12+ (incl. seasonal) |
| Saved user presets | 3 | 50 |
| Import preset | import + preview free; Pro fields gated at apply | ✓ |
| Compact music controls, Quick Controls limits (3/2/2 → 8/6/4) | as today | ✓ |
| Horizontal offset (camera alignment) | ✓ | ✓ |
| Ads | yes (D-60) | paid = none |

---

## E. Revenue strategy

### E1. Pricing (I; Play Console changes are an owner action)
| Plan | Price | Placement |
|---|---|---|
| **Lifetime** | ₹299 / $4.99 | hero, preselected |
| Yearly | ₹149 / $2.99 | secondary card |
| Monthly | Play price | behind "More plans" |
| Weekly | — | off by default (`premiumWeeklyEnabled=false`) |
| Preset packs | in-app `blurnotch_pack_*` | later, not v1 |

### E2. Competitor benchmarks (R; research agent, sources in COMPETITOR_ISLAND_UX §1.9)
| App | Model / price |
|---|---|
| dynamicSpot | $4.99 one-time (The Verge, 2022); ₹99 in India |
| Material Capsule | £0.99 / 3 mo, £1.59 / 6 mo, £2.19 lifetime (Android Authority, Nov 2025) |
| KWGT Pro | $6.99 one-time |
| Energy Ring | from $2.49 |
| TheNotch | yearly + lifetime, plus a "Ball Pack" add-on |
| Shima | one-time + monthly with a 3-day trial |
| Pattern | island apps sell lifetime $2-8 (₹99-399); weekly plans draw anger in reviews; add-on packs sell |

### E3. Conversion levers (I)
| Lever | Rule |
|---|---|
| Contextual upgrade moments | Pro control tapped in editor, Pro preset tapped, 2nd family override, 4th saved preset, import with Pro fields → `ContextualPaywallSheet` with a mini stage of the locked look |
| Try before buy | 60 s live trial on the real island, ≤ 5 per day, persisted (survives service restart); countdown in app only, never in the island (D-86 §4) |
| Honest copy | Lists only real gated features; no fake discount; pass hours from config |
| Restore | Visible on Premium and Settings; offline-grace message |

### E4. Experiments (I)
| Experiment | Variants | Primary metric |
|---|---|---|
| Paywall trigger | contextual sheet vs full PremiumScreen | paywall CVR per trigger |
| Trial length | 30 s / 60 s / 120 s | trial → purchase |
| Lifetime price | Play pricing experiments (e.g. ₹199 / ₹299 / ₹399) | revenue per visitor, refunds |
| Hero plan | Lifetime vs Yearly preselected | free → Pro conversion |

### E5. Metrics
Free → Pro conversion · paywall CVR per `trigger` / `feature` · trial → purchase · refunds · D1 / D7 / D30 retention · studio engagement (`style_studio_opened`, `style_applied`, `preset_applied`, custom-family count) · `premium_gate_hit` per surface.

### E6. Differentiation and complaints
| Point | Our answer |
|---|---|
| Nobody ships per-state styling (R); Hyper Bridge Widget Studio is Xiaomi-only (R) | Style Studio: global + 10 family overrides, any Android 7+ phone |
| "Island dies silently" (R, top complaint) | D-86 #16 keep-alive + "Island stopped" banner with re-enable path |
| Overlaps status icons (R) | D-86 #3 status-icon guard |
| Intrusive ads (R) | No ads on island / editor / paywalls (D-64); paid = no SDK |
| Purchases stay locked (R) | Foreground re-check (D-66), visible Restore, `lockedDraft` restore on re-buy |
| Banking apps block accessibility (R) | Free QS tile "Pause island" reusing idle-hide (I) |

---

## F. UI / UX
| Surface | Content |
|---|---|
| **Style Studio** (`AppKey.StyleStudio`) | Live `AppStage` cycling one fixture per family; preset gallery Built-in / Mine / Pro with Try; "Customize global"; family list with swatch + Custom / Inherits; import / export. Hero card on the Features tab |
| **Style Editor** (`AppKey.StyleEditor(family?)`) | Sticky live stage (`LocalIslandStyle provides draft`), compact / expanded toggle + Replay morph; tabs Appearance / Layout / Motion / Behaviour; Inherited chip + per-field reset; bottom bar Reset / Save preset / Apply; locked controls usable in preview with a Pro dot |
| **Contextual paywall sheet** | Trigger + feature, mini stage of the locked look, free-vs-Pro lines, Try 60 s, Upgrade; hides the island while visible |
| **Settings reorg** | Appearance moves to the studio; behaviour stays in feature screens with a "Style this island" row; Display keeps position / offsets; `BorderAnimationScreen` and `SmallChargingNotchAnimScreen` deleted → editor; all A2/A3 dead controls and keys removed |
| **Ads** | App-open ad blocked on studio / editor routes |

---

## G. Technical architecture
| Piece | Location | Role |
|---|---|---|
| Style model | `data/style/IslandStyle.kt` (V: exists) | `StyleFamily`, `IslandMaterial`, `IslandTextWeight`, `MotionPreset`, `IslandFill`, `IslandBorder`, sparse all-nullable `IslandStyle`, `ResolvedIslandStyle` (@Immutable, precomputed Brush / Color / spring), `IslandStyleSheet` (per-family), `StylePreset`, `StyleTrial`, `StyleDocument{version, global, overrides, activePresetId, userPresets, trial, lockedDraft}` |
| Family map | `ui/components/IslandStyleFamilies.kt` (V) | exhaustive `IslandDemoState.styleFamily`; a new state fails to compile until mapped |
| Repository | `data/style/IslandStyleRepository.kt` | JSON in DataStore key `island_style_doc` (`aurora_island_preferences`); `effectiveSheet` = doc + trial + entitlements; `apply` → `Applied` / `Locked(set)`; save / reset family; presets; `startTrial` (60 s, 5/day) |
| Migration | same repository | seeds global from `width_scale`, `flat_top`, `background_argb`, `border_*`, `notch_animation_physics`, haptic; removes retired keys in the same `edit{}` |
| Presets / codec | `data/style/BuiltInPresets.kt`, `data/style/StyleCodec.kt` | ~12 presets with stable ids + FREE / PRO tier; `BNSTYLE1:` base64url-deflate share text + SAF `.bnstyle.json`, 16 KB cap, sanitize |
| Render | `ui/components/IslandStyleLocal.kt` | `LocalIslandStyle = staticCompositionLocalOf { IslandStyleSheet.Default }`, provided by `IslandOverlayService` next to `LocalReducedMotion`; one `remember(state, sheet)` lookup in `BlurNotchPill` |
| Motion | `IslandMotionProfile` (in `IslandMorph.kt`) | presets Snappy / Smooth (= today) / Calm / Bouncy / Liquid × speed, each validated ≤ 450 ms |
| Entitlements | `data/premium/Entitlements.kt`, `data/premium/StyleGate.kt` | `enum Feature` catalog, `isPro(f)` / `canUse(f)` folding `EntitlementManager` + RC per-feature overrides; `StyleGate.required(doc)`; gate at apply, strip on loss, `lockedDraft` restore |
| Analytics | `data/analytics/StyleAnalytics.kt` + schema | `style_studio_opened`, `style_editor_opened`, `style_field_committed`, `style_applied`, `style_reset`, `preset_applied/saved/exported/imported`, `style_trial_started/ended`, `premium_gate_hit`; `trigger` / `feature` on `paywall_viewed`; low cardinality only |
| QA | `src/debug` `DebugEntitlementOverride` | Free / Trial / Pro-sub / Lifetime / Expired / Offline |

---

## H. Prioritized implementation plan
| # | Item | User value | Revenue | Complexity | Priority |
|---|---|---|---|---|---|
| 1 | Paywall honesty (copy, exit offer, delete "Ads are off" dialog, plan flags) | trust | protects refunds / ratings | S | P0 |
| 2 | `Entitlements` single gate + debug override | correct locks | enables every gate | M | P0 |
| 3 | Style model + repository + migration | keeps today's look | foundation | M | P0 |
| 4 | Engine reads `LocalIslandStyle` (fill, border, corner, width, motion, text) | visible customization | core Pro value | L | P0 |
| 5 | Style Studio + Editor | headline feature | primary upsell surface | L | P0 |
| 6 | Contextual paywall + 60 s try | fair try-before-buy | main conversion lever | M | P0 |
| 7 | Remove dead controls / keys | less confusion | — | M | P1 |
| 8 | Built-in presets + share codes | fast wins, virality | Pro presets | M | P1 |
| 9 | Style analytics + `paywall_viewed{trigger,feature}` | — | measures everything | S | P1 |
| 10 | Lifetime-hero pricing, weekly hidden | fair pricing | higher LTV (I) | S (code) + owner Play Console | P1 |
| 11 | Reliability: "Island stopped" banner, QS "Pause island", visible Restore | fixes top complaints | retention | S | P1 |
| 12 | Animated glow border (opt-in, compact) | delight | Pro field | M | P2 |
| 13 | Real backdrop-blur spike | look | possible Pro | L, risky | Later |
| 14 | Preset packs in-app, per-app × per-state | depth | new SKU line | M | Later |
| 15 | Server purchase verification + RTDN | fewer stuck purchases | fraud / refunds | L (backend) | Later (owner) |
