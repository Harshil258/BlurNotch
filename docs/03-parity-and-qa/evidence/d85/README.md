# D-85 / D-86 device pass — 2026-12-10

Build: release (R8 on), signed with the debug key. Device: emulator-5556 Pixel_10_Pro_Fold, folded (outer display 1080x2364).
The host was at about 95% CPU with two emulators running, so timings and frame stats are not representative.

| # | Scenario | Expected (D-85) | Result |
|---|----------|-----------------|--------|
| 1 | New notification | Preview 3.5 s, then compact with count, centred on the camera | PASS (`01`) |
| 2 | Long press on compact stack | Expanded pager card | PASS (`02`, frame 2) |
| 3 | Long press on user-expanded card | Card menu: Hide this / Don't show <app> / Island settings | PASS (`02`, frame 3) |
| 4 | Back with the card menu open | Menu closes, card stays | PASS (`02`, frame 4) |
| 5 | Tap on compact stack | Pager opens at the newest item | PASS (`02`, frame 5) |
| 6 | Back on user-expanded card | Collapses | PASS (`03`, frame 1) |
| 7 | MessagingStyle post | Preview with sender and text | PASS (`03`, frame 2) |
| 8 | Swipe up on card | Collapses to compact with count | PASS (`03`, frame 3) |
| 9 | Long press on idle, then Back | Quick Controls open, then close | PASS (`04`; Back took about 2-3 s on the loaded emulator) |
| 10 | Rate limit: 2nd post from the same app within 6 s | Stays compact, count rises, no second expansion | PASS (engine log `presentation=TRANSIENT`) |

Bug found and fixed during the pass: an open paywall sheet (`isPaywallActive`) hid the island system-wide even after the user left the app.
`HideIslandWhileVisible()` now holds the flag only while the paywall's lifecycle is STARTED, and the flag is reference-counted.

Not covered here: live activities (timer, download, Live Updates), calls, music, lock screen, landscape and the inner display.
The release build has no debug poster for these. The debug build is too slow on this host because the HotSwan compiler plugin interprets composables in debug.
