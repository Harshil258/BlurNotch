# Completion plan — remaining gaps after commit 7626e5e

Source: `COMPLETENESS-AUDIT` (2026-12-21, ~85 % of owner requests delivered) + `MOTU_GAP_TRACKER.md`.
Method: the `ui-ux-design-coding` skill — every screen goes through its "How to think" steps
(motive → one question per screen → ≤6 primitives → current value visible → live preview →
control matches choice → colour = meaning → business/trust as UI → self-critique) and must score
**≥ 9/10 on the skill rubric** before it is marked Done.

Execution rules (owner, binding): small tasks, one agent per file group, code only; one compile +
test pass at the end of each wave; progress logged per agent; tracker row updated per item.

---

## Wave 1 — Monetisation leftovers (money + calm)

| # | Item | Decision | Files |
|---|---|---|---|
| M-15 | Retire "Watch an ad for 1 free day" link on the paywall | Remove; rewarded stays only as the per-feature 24 h try (D-103) | `ReleaseRuntimeConfig.kt:90`, `ProPaywallSheet.kt` |
| M-16 | Dormant 7-day rewarded pass (168 h) | Delete the all-Pro pass path and its Settings row; per-feature tries replace it | `ReleaseRuntimeConfig.kt:27`, Settings vault/exit offer |
| M-17 | Quick Controls fully Pro | First 4 slots free, more = Pro (generous free core) | Quick Controls screen, `Entitlements` |
| M-18 | Free saved presets 3 → 5 | Per funnel plan | `StyleGate.kt:13` |
| M-19 | Paywall prices show "—" while loading | Skeleton price rows (skill: skeleton over spinner), disable CTA until price | `ProPaywallSheet.kt` |
| M-20 | Terms/Privacy hidden when URLs blank | Ship default URLs (GitHub Pages privacy page) so links always show | `ReleaseRuntimeConfig`, docs |
| M-21 | Features ad Medium → compact; calendar-day grace (no ads in first 48 h) in addition to 3 sessions | Funnel plan | `QuietBannerPlacement`, `FullscreenAdCoordinator` |

## Wave 2 — Screens below 9/10 (UI + logic together)

**Home (6 → 9).** Motive: "Is my island working?" One status hero ("Your island is live" / "Island is off — Turn on"), state shown once, live preview stage, health row ("Stopped 2× this week → Fix"). Max **one** sales surface per visit (priority: trial card > upsell card > ad); remove duplicate "Notch alignment" (stays in Features). Files: `PlaygroundScreen.kt`, `HomeMonetization.kt`.

**Notifications settings (5.5 → 9).** Split 16 toggles / 9 sections into a summary screen of 4 summary cards (Messages · Live activity · Alerts · Privacy) each with current value ("12 of 14 on"), drilling into focused sub-screens; new toggles (more live updates, hide while app open, DND quiet, calendar) surfaced in the right card. Files: `NotificationSettingsScreen.kt` → split into sub-screens.

**Paywall (7 → 9).** Single primary CTA; no ad link; skeleton prices; visible Terms/Privacy/Restore; intro offer disclosure verified; per-feature header when opened from a locked row. Files: `ProPaywallSheet.kt`, `LockedFeaturePaywall`.

**Live activities tab (7 → 9).** Split the 2,572-line file into per-section composables; move all 82 literals to string resources; add "overlay off" state (banner + Turn on); scenario chips + preview stage kept; "N of M on" counts. Files: `LiveActivitiesScreen.kt` + new `ui/screens/live/*`.

**Settings (7 → 9).** Specific subtitle (version + plan status), remove dormant pass row, gate "Component gallery" to debug builds, add privacy footer ("What we read · What leaves your phone"), membership card first. Files: `SettingsVaultScreen.kt`/settings screen.

**Style Studio / Onboarding.** Extract literals to strings (prerequisite for translations); onboarding keeps ≤3 cards + permission priming + end-of-setup demo.

## Wave 3 — Gap rows with no tracker row yet

- Stop history: 24 h count + "Clear history" (IslandHealthLog + Home row).
- Illustrated option-card primitive in `AppKit` (single-select = border, multi-select = check badge) and migrate ad-hoc option cards to it.
- Per-alert "Only when unlocked" option.
- Pro-badge contrast ≥ 4.5:1 (run `scripts/contrast.py`).
- Unlock animation timing: align to 960 ms (Motu) with reduced-motion fallback.
- Workout + transport live categories (signal-first, D-95).
- Custom-view tappable buttons (up to 3) for P1-2.
- Rapido/Zepto packages only after verifying package names (Play listing) — else Skip with reason.
- Resolve the 6 "Unverified" gap rows (device check list below).
- Renumber/annotate DECISIONS gaps (107–119, 125–129) as "unused".

## Wave 4 — Translations (after Wave 2 literal extraction)

Hindi, Gujarati, Spanish, Portuguese (BR), Indonesian for all string resources; language picker re-enabled; pseudo-locale check for truncation (2-line subtitle rule).

## Wave 5 — Verification

1. One compile + full unit tests + assembleDebug; ui_guard clean.
2. Device checklist on an approved test phone (not the owner's Pixel): hide-while-app-open (Play Store download, dialer, music app), new alerts, gesture actions, rules, timers, calendar countdown, face scan, backup/restore, ads cadence/grace, paywall + trial cards, 200 % font scale, dark mode, reduced motion.
3. Skill rubric re-score per screen (target ≥ 9) and a final adversarial review.
4. Owner actions: Remote Config ad keys, Play Console (accessibility re-declaration, grace/hold, Data safety calendar + lrclib), AdMob rewarded unit.

Tracker: each item above gets a row in `MOTU_GAP_TRACKER.md` (W1-*, W2-*, W3-*, W4, W5-*).
