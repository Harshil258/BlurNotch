# Handoff - 2026-12-31

Read `AGENTS.md`, `docs/README.md`, and [ANTIGRAVITY_HANDOVER.md](../agent/ANTIGRAVITY_HANDOVER.md).

Active local branch: `port/dnb-engagement` (not pushed, not merged to `main`).
Latest major changes:
- Opt-in engagement engine (`A1`–`A6`), FCM auto-init disabled until opt-in, token deleted on opt-out, D-86 safe default (`islandTipsEnabled = false` — notification-only), unresolved entitlement treated as Pro for sales, localized `strings_engagement.xml` in `values`, `values-es`, `values-gu`, `values-hi`, `values-in`, `values-pt-rBR` (29 strings each), one-time inline opt-in card on Home after setup (`default NO`).
- Live `B2` signal wiring (`inGame` via `ApplicationInfo.CATEGORY_GAME`, `cameraBusy` via `PrivacyIndicatorMonitor` independent of privacy-dot pref).
- Reactive/persisted `B3` `homeReached` gate for the Welcome island.
- Real D-156 side-margin test (`B8`), paused Clock metric parser + fixture tests (`C1`), and `scripts/send_engagement_campaign.py` (`A6`).
- Roborazzi renders for nudge card and trial paywall headline (light & dark) recorded under `app/build/outputs/roborazzi/engagement/`.
- Minified R8 build (`:app:minifyReleaseWithR8`) succeeded (`BUILD SUCCESSFUL in 1m 26s`).

## Open / Not verified
- `ActivityGlanceCollapseTest` passes standalone (`BUILD SUCCESSFUL in 28s`) and in clean worktrees, but raced in full combined `:app:testDebugUnitTest :app:assembleDebug` (`924` tests, `2` failed).
- Real device checks still open: live FCM send to `nx_test`, real incoming call (`B4`), live paused stopwatch (`C1`), live `+1 min` timer (`B6`), real game/camera transitions (`B2`), and signed release APK install.
- Owner decisions pending: original `AndroidManifest.xml` uncommitted edit check, D-86 island tips approval, Q1–Q4 (A8–A11, B1), and push/merge approval.

## Folders
- `.claude/skills`, `.agents/skills`: the same UI design skill, for different agents.
- `.scratch`: Play policy scan of 2026-12-10. Some findings may be out of date.
