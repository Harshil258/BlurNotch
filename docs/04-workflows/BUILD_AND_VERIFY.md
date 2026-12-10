---
title: Build and verify
summary: Owner rules for building (build once, no unit tests unless asked, no commits, never overwrite uncommitted work) and the exact commands.
tags: [workflow, build, gradle, git, rules]
---
# Build and verify

**TL;DR:** Edit every file for a change in one pass, then build ONCE with `./gradlew :app:compileDebugKotlin` (fast) or `:app:assembleDebug` (APK). Do not run unit tests, do not commit, do not touch the owner's uncommitted work.

## Do / Don't

| Do | Don't |
|---|---|
| Plan first for anything non-trivial; get approval, then execute without stopping | Start editing a large change without a plan |
| Edit all files of one change, then build once | Build after every small edit |
| `./gradlew :app:compileDebugKotlin` to type-check | Run `testDebugUnitTest` unless the owner asks |
| `./gradlew :app:assembleDebug` when you need an APK | Use `installDebug` on the owner's phone |
| Edit on top of the owner's uncommitted changes | `git commit`, `git stash`, `git reset`, `git checkout -- <file>` |
| One-line `//` comment only for a real gotcha | Large comment blocks / KDoc narration |
| Report what you changed in a short table | Claim PASS without a device frame |

## Steps

1. `cd` to the repo root (`blurdynamicdemo/`).
2. Check the tree: `git status --short`. Every `M`/`??` file you did not create belongs to the owner. Do not revert or reformat it.
3. Make all edits for the change.
4. Build once:
   - Type-check only: `./gradlew :app:compileDebugKotlin`
   - Need an APK: `./gradlew :app:assembleDebug` -> `app/build/outputs/apk/debug/app-debug.apk`
5. If the build fails: read the first error, fix it, build again. If X is "unresolved reference" -> check the import/package. If X is in a file you did not touch -> stop and tell the owner (their uncommitted work may be mid-change).
6. Device check only if asked: follow [EMULATOR_AND_DEVICE_TESTING](EMULATOR_AND_DEVICE_TESTING.md).
7. Update the trackers you affected ([03-parity-and-qa](../03-parity-and-qa/)) and add a `D-xx` row to [DECISIONS](../01-product/DECISIONS.md) for any deliberate deviation.
8. Final report: what changed (file -> change), build result, what is NOT verified.

## When tests are requested

- All JVM tests: `./gradlew :app:testDebugUnitTest`
- One class: `./gradlew :app:testDebugUnitTest --tests "com.blur.notch.notificationbar.ui.components.IslandFamilyGeometryTest"`
- Known red test (pre-existing, owner's call): `IslandMorphCurveTest.silentSwapPassesWaistThenSettlesWithElasticBounce` ([PHASE_LOG](../03-parity-and-qa/PHASE_LOG_2026-11-18.md)).
- Full host script (build + JVM tests + optional device run): `tools/test-island-playground.sh [ADB_SERIAL]`.

## Checklist before you finish

- [ ] Built once, green.
- [ ] No unit tests run unless asked.
- [ ] `git status` shows only your intended files changed in addition to the owner's.
- [ ] No commit, stash or reset.
- [ ] Trackers / DECISIONS updated if behaviour or numbers changed.
