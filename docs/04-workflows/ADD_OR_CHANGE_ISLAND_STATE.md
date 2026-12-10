---
title: Add or change an island state
summary: Checklist for adding a new island design or runtime trigger end to end - model, producer, mapper, renderer, geometry, motion, playground, tests, docs.
tags: [workflow, states, renderer, geometry, live-activity]
---
# Add or change an island state

**TL;DR:** A visible state needs 5 links: producer -> `IslandState` (or `LiveActivityKind`) -> mapper -> `IslandDemoState` -> composable + geometry. Missing any link = it never shows or shows the wrong design. Paths are relative to `app/src/main/java/com/blur/notch/notificationbar/`.

## Decide first

| Question | If yes | If no |
|---|---|---|
| Is it an ongoing task (timer-like, notification-backed)? | Add a `LiveActivityKind` (data/model/LiveActivityModels.kt) and map it in `NotificationLiveActivityMapper` | Use/extend an `IslandState` variant (data/model/IslandState.kt) |
| Does an existing `IslandDemoState` already look right? | Reuse it in the mapper; skip steps 4-6 | Add a new `IslandDemoState` |
| Is there a real Android signal for it? | Wire the producer (step 2) | Playground-only; never fake data in production (D-15, D-29) |

## Steps

1. **Model** - add the variant/kind. If `LiveActivityKind`: set `displayPriority` and, if needed, `lingerMillis`.
2. **Producer** - post it from the right place: notification -> `NotificationLiveActivityMapper` / listener; system signal -> a `service/*Monitor` or receiver calling `IslandStateManager.post*` (add a `post*` API there if none fits).
3. **Precedence** - check `LiveActivityPrioritizer`, `LiveActivitySurfacePolicy`, `NotificationInterruptionPolicy` decide correctly against notifications/calls ([UX flow §7.4](../01-product/DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md)).
4. **Design enum** - add the `IslandDemoState` entry (enum in `ui/components/DynamicIslandPill.kt`); if compact, add it to `isCompactPresentation()`.
5. **Mapper** - map it in `resolveOverlayDemoState` (`ui/components/IslandPresentationMapper.kt`).
6. **Renderer** - write the composable in `ui/island/compact/` or `ui/island/expanded/` using only kit elements (`ui/island/kit/IslandKit.kt`, `IslandExpandedScaffold`), then add the branch to the `when` dispatch in `DynamicIslandPill.kt` (~L1295-1680).
7. **Geometry** - add a `targets` entry in `IslandFamilyGeometry.kt`; if measured from iOS, add an `AppleIslandSpec` token and a branch in `target()`. Set `cornerSmoothing` (pills 0). If the composable owns its padding, add it to `compactContentInset` (~L555).
8. **Motion** - check `morphDomain()` / `isFixedHeightPill()` / `usesIslandScaffold()` in `IslandMorph.kt` include it where needed.
9. **Interaction** - tap/long press behaviour in `data/model/IslandInteractionPolicy.kt`.
10. **Playground** - it is reachable via `gallery_state=<NewState>` automatically; add fixtures in `playground/` if it needs data.
11. **Tests** - add/extend a unit test (mapper, geometry) - do not run unless asked.
12. **Build once** ([BUILD_AND_VERIFY](BUILD_AND_VERIFY.md)).
13. **Docs** - regenerate or edit [STATE_CATALOG](../STATE_CATALOG.md) (row + parity), [FACTS](../FACTS.md) for measured sizes, [DECISIONS](../01-product/DECISIONS.md) for deviations, tracker rows in [03-parity-and-qa](../03-parity-and-qa/).

## Changing an existing state

- Size -> [FIX_ISLAND_LAYOUT_PARITY](FIX_ISLAND_LAYOUT_PARITY.md). Motion -> [TUNE_ANIMATION](TUNE_ANIMATION.md). Trigger -> [DEBUG_NOTIFICATION_PAYLOAD](DEBUG_NOTIFICATION_PAYLOAD.md).
- Find its composable/file in [STATE_CATALOG](../STATE_CATALOG.md) first.

## Don't

- Don't add placeholder data (names, %, cities) to production renderers.
- Don't add a second renderer path for the playground.
- Don't change a shared geometry token for one state.
