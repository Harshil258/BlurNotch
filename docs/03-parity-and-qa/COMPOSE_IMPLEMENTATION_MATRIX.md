---
title: Compose implementation matrix (2026-11-16)
summary: Per-transition code audit: our composable/animation vs reference source, ranked gaps, playground vs production.
tags: [parity, compose, motion, audit]
---
# Compose Implementation Matrix (code audit, 2026-11-16)

**TL;DR:** Snapshot code audit; several ranked gaps were addressed in PHASE_LOG_2026-11-18 Phase 3/4. Line refs (DIP:xxx) are stale.

Paths: DIP = ui/components/DynamicIslandPill.kt, OS = service/IslandOverlayService.kt, AM = ui/motion/AppMotion.kt, REF = referenceapp/decompiled/sources.

| State / transition | Our composable | Our animation | Reference source | Gap |
|---|---|---|---|---|
| Show / hide | AnimatedVisibility, OS:629, IslandVisibilityTransitions.kt:9 | expandVertically + spring 0.73/460, fade 180/140 ms | alpha 550 ms in / 50 ms out + blur 10→0 over 500 ms (om:2645, om:2838) | blur, timings |
| Compact → expanded | DIP:656-668, DIP:941 | size spring 0.82/380; content cross-fade + scale; subtree recreated | instant LayoutParams (om:3396) + fade + blur | content continuity, blur |
| Expanded → compact | same | same; drag < -36 px dismisses | swipe up 150 px or 1000 px/s, translateY -h over 300 ms (nj:6469) | thresholds |
| Corner | DIP:637 | spring 0.74/460, read in composition | drawable, not animated | per-frame recomposition |
| Switch activity | — | none (onSwipeLeft/Right declared at DIP:442 but unwired) | ±width over 300 ms, snap back 200 ms (nj:9467, nj:6948) | missing |
| Split bubble | DIP:1503-1620 | split 0.62/380, merge 0.82/500, scale 0.82 | separate round window (MyAccesibilityService:2679) | composition reads; ring hardcoded 0.72 (DIP:1579) |
| Notification children | LayeredMiniIslands.kt:66-320 | islandSpring, stagger, up to 3 | ViewPager2 card swipe (nj$z0): scale 1-0.2f, alpha 1-0.5f, rot 15; dismiss 250 ms Accelerate 1.5; snap 150 ms Overshoot 1.5 | card physics |
| Press | DIP:458 | 0.96 pressSpring | 0.95 over 80 ms, back over 80 ms (ha:21089) | values |
| Error | — | none | shake 0,20,-20,15,-15,10,-10,5,-5,0 over 600 ms Decelerate (nj:9273) | missing |
| Timeouts | IslandStateManager:835-1128 | 2.0-4.5 s per kind | key_expanded_popup_duration default 5000 ms (mb/e:8417) | not unified |
| Welcome | ExpandedPromoCard.kt WelcomeIslandCard | shared container | layout_notch_big_welcome | PASS (0d325ae) |

## Ranked gaps
1. AnimatedContent keyed on the whole state enum: compact↔expanded disposes the subtree (music art reload, chronometer restart, call duration reset). Key on family with `contentKey`; use shared elements for art, timer, avatar. (DIP:941)
2. Corner radius read in composition (DIP:644/651): move to a draw-phase shape in `graphicsLayer`.
3. `Log.d("ISLANDDBG")` in composition body (DIP:626).
4. Bubble gap/size read in composition (DIP:1503-1515).
5. Horizontal swipe to switch activities unwired (150 px, slop 10 px, 1000 px/s; tween 300 / snap 200).
6. No multi-activity pager in the compact pill (reference DynamicNotchScroller).
7. Swipe-up dismiss thresholds differ from the reference.
8. No blur-in on entering content.
9. Notification card swipe physics differ.
10. Press feedback values differ.
11. Auto-collapse not unified (5000 ms default).
12. Window width uses a different demoState mapping than the renderer (OS:1519 vs ~657).
13. First-frame height jump from per-state measuredHeights (DIP:590-623).
14. Bubble timer ring hardcoded 0.72 (DIP:1579).
15. Allocations / stability in the hot path: per-recomposition setOf, text measure, brushes, pointerInput keyed on state (DIP:480-540, 765, 833).

## Playground vs production
Both render `DynamicIslandPill`. Playground skips LayeredMiniIslands, visibility transition and window; it builds state by hand (PlaygroundScreen.kt:175) and PlaygroundGallery forces reduced motion (PlaygroundGallery.kt:536).
