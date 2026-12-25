---
title: In-app UI rules
summary: Binding rules and the one-component-per-job contract for every settings-app screen, plus the loop log.
tags: [design, app-ui, rules, components]
---
# In-app UI rules (binding)

**TL;DR:** Applies to the settings app (not the island). Use the listed App* components and AppTheme tokens; no raw literals; 44 dp touch targets.

Check every in-app screen against this list on emulator-5556 (Pixel_7a, 1080x2400 @420, same sdp bucket as Pixel 10) before marking it done. Each loop logs rule → violation → fix → evidence below.

## Design system v2 — Graphite + Indigo (binding, 2026-11-25, D-70)
- **Colour (D-147):** one accent (cobalt) for the primary action, selection and on-state only. Gold (`pro`) only for Pro marks. Green/amber/red only for real state. Everything else is a tinted neutral.
- **Icons:** `AppGlyphBadge` is a neutral 30 dp tile with a `textPrimary` glyph. Pass `tint`/`accent` only when the colour carries meaning (status, selection, Pro).
- **Surfaces:** dark = tone separation (no borders, no shadows); light = soft 1 dp shadow. Cards radius 16, buttons/inputs 12, tiles 10, dialogs and sheets 28 (D-91). Hairlines 0.5 dp.
- **Buttons:** only `AppButton` — Primary (solid accent), Secondary (fill), Plain (accent text), Destructive, Pro (Primary + sparkle; purchase only). Large 52 / Medium 44 / Small 34 dp. Inline text links use `AppTextButton`.
- **Dialogs:** only `AppDialog`/`AppSheet` with `AppDialogActions` in their `actions` slot (D-91: two short actions side by side, secondary left, primary right; stacked when a label wraps or a third exists). No close X on alerts; no X or grey tile as a leading glyph. No hand-built `Dialog { Column(...) }`.
- **Glass:** `appGlass()` (Haze) only on the tab dock, the scrolled top bar and the bottom action bar. Never on cards, rows or inside scroll content. Dialog backdrops use native window blur.
- **Pager dots:** `AppPageIndicator`. **Lists of benefits:** `AppCheckList`.
- **Guard:** `bash scripts/ui_guard.sh` must print `ui_guard: clean`.

## Rules
1. **No clipping.** Containers that host the island grow with their content (`heightIn(min)`, never a fixed `height` sized for raw dp). Island content is scaled ×sdp, so fixed preview heights break.
2. **One card shape.** Cards and stages round all four corners; no half-rounded floating boxes.
3. **Alignment.** Header text aligns with the page gutter. Never reserve space for a control that isn't shown.
4. **Type.** Sentence-case captions use near-zero tracking (0.1sp). Wide tracking (≥1sp) only for UPPERCASE section titles.
5. **No repeated copy.** A card's title, subtitle and badge must not repeat the same words. Subtitles get 2 lines before ellipsis.
6. **Tokens only.** Colors, spacing, radius and type come from `AppTheme`; no raw literals in screens.
7. **Touch targets** ≥ 44dp; every icon-only button has a contentDescription.
8. **Compose performance.**
   - Read animated values inside `graphicsLayer {}` or draw lambdas, not in composition.
   - `remember` must be keyed by its inputs.
   - Don't allocate lists or brushes per frame.
   - Use stable params, and no unkeyed lambdas created in loops.
9. **Startup.** The splash leaves as soon as prefs load; no blocking work on the main thread.
10. **Privacy.** Consent prompts default to the least-sharing option in testing.

## Component contract (binding — one element per job, every screen)
| Job | Use | Never |
|---|---|---|
| Screen scaffold | `AppScreen` + `AppLargeTitle` (tabs) or `AppTopBar(title, subtitle?, onBack)` (sub-screens) | custom headers, extra horizontal padding (AppScreen owns the gutter) |
| Section heading | `AppSectionTitle("Sentence case")` (it uppercases itself) | literal UPPERCASE strings, counts in titles |
| Grouped settings | `AppListCard { rows separated by AppRowDivider() }` | one `AppCard` per row, cards with a single row and custom padding |
| Navigate row | `AppNavRow(title, subtitle?, value?, glyph, accent?)` | hand-built Row + chevron |
| On/off row | `AppToggleRow(title, subtitle?, glyph, accent?)` | Row + `AppSwitch` |
| Installed app row | `AppInstalledAppRow` inside `AppListCard` | per-app cards |
| Static value | `AppInfoRow` | Text pairs |
| Choice of 2–4 | `AppSegmented` (labels ≤ 1 short word each) | custom button grids |
| Filter / many choices | `AppScrollableTabs` or `AppChip` | outlined pills |
| Adjust number | `AppSlider` (or `PrecisePixelControl` for ±1 steps) | custom sliders |
| Search | `AppSearchField` | BasicTextField/OutlinedTextField in screens |
| Primary / secondary action | `AppButton(style = Primary/Secondary)` full width | custom gradient boxes |
| Island preview | `AppStage(caption?)` | custom preview cards |
| Explanation | `AppFootnote` under the card | paragraphs inside cards |
| Status | `AppStatusPill` | custom badges |
| Loading | skeleton/placeholder rows | centered `CircularProgressIndicator` |
| Text | `AppText` with `AppTheme.typography.*` | `Text(`, `.sp` literals, `fontSize =` |
| Colour / radius / spacing | `AppTheme.colors/radius/spacing` | `Color(0x…)`, `RoundedCornerShape(12.dp)`, raw dp spacing |

Copy: sentence case titles; one-line row descriptions; no jargon (HUD, API, sandbox, partition, A2DP); no invented data or claims.

## Loop log
| # | Rule | Violation | Fix | Evidence |
|---|---|---|---|---|
| 1 | 1, 2 | Home live preview cut off the expanded music controls; stage rounded only at the bottom | `AppStage`: `heightIn(min)`, 11dp bottom padding, all corners 32dp, bloom `matchParentSize` | emulator-5556, 2026-11-16: full controls visible |
| 1 | 3 | Language (first run) title indented 44dp with no back button | `AppTopBar`: spacer only when `showBack` | emulator-5556 |
| 1 | 4 | Captions tracked 1.0sp ("7 days remaining", "Tap the island…") | caption letterSpacing 0.1sp; section titles keep 1.1sp | emulator-5556 |
| 1 | 5 | Setup card says "Setup required" ×3, subtitle cut off | Owned by the fork session (`IslandActivationPolicy`, `IslandActivationCard`); sent to it | open |
| 1 | — | Launcher icon opens the playground activity, not `MainActivity` | open: check manifest launcher entries | open |
| 2 | 1 | `AppSegmented` used `heightIn(min)` inside a scroll column, so `fillMaxHeight` children got no bound: labels sat top-left and the selection indicator was 0dp tall (Live tab) | fixed `height(48.dp)` | compiles; device check pending (emulator overloaded) |
| 2 | 5 | Live tab preview showed an empty "Music 0:00/0:00" while Details showed "Starboy 1:36" | pass the same `MusicTrack` + play state + slider position to the preview island | compiles; device check pending |
| 2 | — | Features tab: section title sits directly under the page subtitle; Live tab filter chips oversized | open | — |
| 4 | user | User rejected the dark redesign: keep white, make components richer | reverted f7249e7 (0d87de6) | — |
| 4 | 6 | Home Compact/Expanded was a one-off `AppPillToggle` (white on near-white, invisible) | replaced with shared `AppSegmented`; indicator gets 3dp lift | compiles; device check pending (emulator frozen) |
| 4 | layout A | Home "Customize" was a 7-row settings list | 2-column feature tile grid: tinted gradient tile, 40dp solid icon disc, title + 2-line caption, coloured soft shadow | compiles; device check pending |
| 4 | — | Selected chips were flat black | accent→info gradient, white label | compiles; device check pending |
| 5 | 2 | Feature tiles showed a pale inner rectangle: translucent gradient top let the elevation shadow show through | tint `compositeOver(surfaceElevated)` so tile fill is opaque | emulator-5556 PASS |
| 5 | layout A | Tile grid, shared segmented control, gradient chips (ea050b6) | — | emulator-5556 PASS |
| 5 | env | Crash on boot `ClassNotFoundException: BootCompletedReceiver` from a broken APK (two sessions running Gradle concurrently) | rebuild; check the dex for the class before installing | emulator-5556 PASS |
| 6 | 6 | List rows across Features, Settings and Live used pale 14%-tint icon badges and grey value text | Shared `AppGlyphBadge`: solid tint gradient, white glyph, tinted soft shadow. `AppNavRow` value becomes a tinted pill in the row's accent | emulator-5556 PASS (Features, Settings) |
| 6 | open | Settings "Island style" row has no badge (separate value-row component); the page subtitle sits tight on the first section title on every tab | next loop | — |
| 7 | HIG settings | Features was one 13-row list with invented statuses ("Syncing", "Calibrated", "Protected") and wrapping descriptions | Six short groups (Alerts, Live activities, Power, Look & feel, Position, Exceptions); one-line descriptions; status pills removed since no real state backs them | emulator-5556 PASS |
| 7 | 5, 6 | Settings "Island style: Classic" was a static, non-interactive value; footnote repeated the Theme subtitle | removed both | emulator-5556 PASS |
| 7 | 3 | Page subtitle sat tight on the first section title | `AppLargeTitle` bottom padding sm → lg | emulator-5556 PASS |
| 7 | HIG | Live filter chips were 48dp outlined Material-style pills | compact 36dp filled pills, selected = dark fill; "Preview Presentation" → "Preview" | emulator-5556 PASS |
| 8 | HIG | Home header gear duplicated the Settings tab | removed | emulator-5556 PASS |
| 8 | HIG onboarding | Trial/upsell card sat above the live preview, before people had used the app | moved to the end of Home, after Customize | emulator-5556 PASS |
| 8 | HIG plain language | Live badges used jargon ("Platform Event · Always Live", "Interactive Preview Sandbox"); "N reference states" caption | "Works automatically", "Works when the app posts it", "Preview only", "Not available on Android"; caption removed | emulator-5556 PASS |
| 8 | 6 | Home chips were large gradient pills, unlike Live | `AppChip` matches the compact dark-fill filter style | emulator-5556 PASS |
| 9 | 6 | Toggle rows used grey icon badges while nav rows were coloured | `AppToggleRow` badge defaults to accent (optional `accent` param) | emulator-5556 PASS |
| 9 | 5 | Notification toggles all ended "…notifications in the island" | short one-line descriptions | emulator-5556 PASS |
| 9 | 1 | 4-option indicator segmented clipped "Sender icon" into "Number" | Icon / Count / Arrow / App | emulator-5556 PASS |
| 9 | 2, 5 | Calls preview stage left a large empty box; Music preview showed "Music 0:00/0:00" | call stage min 116dp (grows with content); Music preview gets a sample track | emulator-5556 PASS |
| 10 | 1, 2 | Every preview stage reserved a fixed min height larger than the island (big empty box on Battery, Bluetooth, Calls) | `AppStage` wraps its content with `animateContentSize()` instead of `heightIn(min)` | emulator-5556 PASS |
| 10 | root | `AppText` ignored a colour set in `style`, so white preview text rendered near-black (Order tracking, Charging animations) | colour falls back to `style.color` before `textPrimary` | emulator-5556 PASS |
| 10 | no mock data | Weather showed a train-route island and an invented "Cupertino 24°C · Live Sync" card | real `WeatherExpanded` island; fake card removed | emulator-5556 PASS |
| 10 | HIG lists | Delivery apps and charging styles were one card per row with paragraph descriptions | one grouped list each; one-line descriptions; checkmark for the selected style | emulator-5556 PASS |
| 11 | HIG settings | "Auto-hide when idle" existed on both Gestures and Notch options (same pref) | kept only in Notch options | emulator-5556 PASS |
| 11 | 4 | Gestures used Title Case labels and jargon ("Split Long Press Partition") | sentence case, plain descriptions | emulator-5556 PASS |
| 11 | 6 | Vibrate indicator used a phone icon | waveform icon | compiles |
| 11 | open | Action Island preview clips its right-hand controls; Notch options mixes `AppCard` rows (inset) with list rows | sent to fork / next loop | — |
| 12 | 5 | Notch alignment precision controls printed each title twice (row label + inner slider header) | `AppSlider(showHeader = false)` inside `PrecisePixelControl` | emulator-5556 PASS |
| 12 | HIG lists | Blocked-app lists used one card per app; Hide in apps had a double gutter | one grouped list; single gutter | emulator-5556 PASS |
| 12 | 4, plain language | Title Case screen titles and jargon ("Flashy Border Animation", "GPU-accelerated Compose shaders for zero battery drain") | sentence case matching Features names; honest plain copy | emulator-5556 PASS |
| 12 | — | Quick controls preview clipped (fork 03e8b8c) | verified | emulator-5556 PASS |
| 13 | contract | Each screen built its own lists, search fields, headers, previews and buttons | Component contract added; all 35 screens migrated to it (per-row cards → AppListCard, AppSearchField, AppInstalledAppRow, AppStage, AppFootnote, sentence-case copy, no invented data) | compiles; tabs + Settings, Treat, About, Gestures guide, rating dialog checked on emulator-5556 |
| 13 | open | About hero shows a blank app icon; Gestures guide "Swipe up" uses a left chevron; Give-us-a-treat and Referral are not wired to payment/backend (product decision) | next loop / user | — |
| 14 | D-70 | Generic AI look: Tailwind slate, 6 accents, rainbow icons, three different primary buttons (onboarding slide 3 differed), hand-built dialogs | Graphite + Indigo tokens, single AppButton/AppDialog/AppPageIndicator/AppCheckList, neutral icon tiles, Haze glass dock + top bar, ui_guard.sh | compiles; device check below |
