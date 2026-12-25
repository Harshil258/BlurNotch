# AGENTS.md

Android Dynamic Island overlay app (`com.blur.notch.notificationbar`, applicationId `com.blur.notch.notificationbar`).

**Start at [`docs/README.md`](docs/README.md)** (index + reading order), then route your task with [`docs/TASK_ROUTER.md`](docs/TASK_ROUTER.md). Numbers: `docs/FACTS.md`. Files: `docs/CODE_MAP.md`. States: `docs/STATE_CATALOG.md`. Machine index: `docs/INDEX.json`. Measurement scripts: `tools/island_parity/` (see `docs/05-tools/TOOLS.md`).

Taking over? Current state and open items: [`docs/00-start-here/HANDOFF.md`](docs/00-start-here/HANDOFF.md).

## Golden rules (binding)

1. Plan first for anything non-trivial; after approval execute without stopping.
2. Edit all files for a change in one pass, build ONCE (`./gradlew :app:compileDebugKotlin` or `:app:assembleDebug`). No unit tests unless asked.
3. Never commit, stash, reset or overwrite the owner's uncommitted work - edit on top.
4. Never automate on the owner's phone `1A291FDEE004WJ`; use `emulator-5556` (Pixel_10_Pro_Fold).
5. Measure, don't guess: sizes/timings come from settled iOS frames (`appleexample/`), never from memory.
6. Owner decisions win: UX-C01..C15 + newest D-xx in `docs/01-product/DECISIONS.md`; log every deviation as a new D-xx.
7. No fake data in production renderers; "code done" is not PASS until a device frame exists.
8. Minimal code comments; `referenceapp/` and SmartIsland are for ideas/assets only - never copy their code.

## Fast UI verification

No APK or device for UI checks: `gradle :app:recordRoborazziDebug --tests "com.blur.notch.notificationbar.screenshot.*"` renders the Roborazzi/Robolectric tests in `app/src/test/java/com/blur/notch/notificationbar/screenshot/` to PNGs in `app/build/outputs/roborazzi/` (`island/` = BlurNotchPill states at 393/443 dp with 11 dp inset guides, `screens/` = style studio/editor, paywall, dialogs, camera alignment in dark and light).
