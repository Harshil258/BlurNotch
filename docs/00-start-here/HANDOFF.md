# Handoff - 2026-12-31

Read `AGENTS.md`, then `docs/README.md`, and [ANTIGRAVITY_HANDOVER.md](../agent/ANTIGRAVITY_HANDOVER.md).
Last big changes: commit `4bf12c7` (island motion, gestures, centring, previews, app-wide UI fixes; D-143 to D-151) and branch `port/dnb-engagement` (opt-in engagement engine, D-161, D-162).

## Not verified
- Earlier base note (`4bf12c7`): `CameraAlignmentPolicyTest.aWideIslandStaysOnTheCentre` (1 px rounding) assertion was relaxed; `IslandContinuousShapeTest`, `IslandPresentationMapperTest`, and notification data tests were previously unrun.
- `ActivityGlanceCollapseTest` (lines 104 & 125) passes standalone (`0` failed) on both `3a5cfbc` and `port/dnb-engagement`, but fails in full combined unit-test runs on both base and head.
- Not tried on a physical phone: real calls, real music, alarms, lock screen, live FCM server send to `nx_test`, signed release APK install.
- The GitHub CI result for pushes was not checked.
- `B5` (notification card source row and actions) and Q1–Q4 (`A8`–`A11`, `B1`) remain open.

## Known tool faults
- Roborazzi `AllScreens` crashed previously with `Class not found: java/nio/FloatBuffer` (test tool, not the app).
- The debug build stays unoptimised on device (about 60 ms per frame), so judge animation smoothness on a release build.
- `scripts/ui_guard.sh` has CRLF line endings; run with `tr -d '\r' < scripts/ui_guard.sh | bash`.

## Folders
- `.claude/skills`, `.agents/skills`: the same UI design skill, for different agents.
- `.scratch`: Play policy scan of 2026-12-10. Some findings may be out of date.
