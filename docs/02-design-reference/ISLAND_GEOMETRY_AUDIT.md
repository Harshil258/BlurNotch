# Dynamic Island geometry rules and audit

## Design evidence

Apple describes compact leading and trailing regions as one readable unit, with concentric margins and a narrow shell. Expanded content adds information or essential controls while preserving the relationship of the leading and trailing elements. Android uses available display space and reports display cutouts separately. Apply those principles to Android geometry and use settled captures for numeric parity.

- [Apple Live Activities design guidance](https://developer.apple.com/design/human-interface-guidelines/live-activities)
- [WWDC23 Dynamic Island design](https://developer.apple.com/videos/play/wwdc2023/10194/)
- [ActivityKit presentation guidance](https://developer.apple.com/documentation/activitykit/displaying-live-data-with-live-activities)
- [Android Compose cutouts](https://developer.android.com/develop/ui/compose/system/cutouts)
- [Android adaptive layouts](https://developer.android.com/develop/adaptive-apps/guides/support-different-display-sizes)

The local reference app's XML and resolved sdp tags provide structural evidence. Its runtime can modify those dimensions. The repo's settled iOS frames provide measured targets for the documented states. See [reference measurements](ISLAND_REFERENCE_LAYOUT_SPECS.md), [state catalog](../STATE_CATALOG.md), and [reference parity tracker](../03-parity-and-qa/REFERENCE_PARITY_TRACKER.md).

## Shared sizing rules

| Profile | Width and height | Examples |
|---|---|---|
| Minimal | Idle baseline or measured device cutout in cutout mode. Capsule height and radius are bounded by the physical shell. | Idle, Minimal, detached companion |
| Compact | Fixed family width for a single glance. Live activity baseline is 218 on the reference canvas. The notification and download icon pair uses its approved 189 dp target. Height is the shared capsule height, and radius is half that height. | Media, call, navigation, stopwatch, timer, download, notification |
| Extended compact | Borrow additional width when a HUD has a wider control or readout. One-row alerts keep the standard capsule height. Reference-measured ringer and charging variants retain their own widths. | Charging, low battery, volume, ringer |
| Expanded | Use the shared expanded width, bounded by screen clearance, with measured exceptions for the clock control card, Face Unlock, and flashlight. The card height follows the content or the measured variant. | Notifications, calls, media, controls, tracking |

The final solver reserves each display edge and the companion footprint before applying any width, including explicit minimums. D-53 treats the approved native Pixel 9 capture at 411 dp as the maximum design scale. Smaller displays reduce shell and content scale. Available width still constrains the shell, and text still honors Android font scaling. Changing a live value does not resize the compact sports shell. The layout still constrains long content to the available slots.

Compact slots have one inset owner and center their contents vertically. The notification/download icon pair uses 7/9 dp edge insets and 22/18 dp visual bounds. Timer and stopwatch preserve the measured outline icon profiles and right-side digits. The expanded scaffold uses common content insets, typography, and action spacing from IslandLayout and IslandType. Keep documented optical or content-specific exceptions in the profile or renderer that owns them.

## Measurement and verification limits

The instrumentation matrix uses synchronized Compose frames and reports shell bounds in pixels and nominal policy geometry in dp. Shell bounds exclude the detached companion. Radius values are configured targets and not a curve fit to the pixels. Height differences from nominal targets are expected for content-driven cards. Fixture rows that lack source data demonstrate shell behavior only. Both the Playground and production overlay invoke DynamicIslandPill.

PASS for a render requires a captured, present shell within the tested width. Apple or reference-app parity also requires a comparable settled frame with the same content, display configuration, and source state. Without that evidence, mark reference and production parity pending. Never infer exact internal padding or icon sizes from the cropped attachment.

## Findings from the Pixel 9 runs

- Timer and stopwatch share both the authored control row and its 86 dp shell height. The row consumes the same space at native and narrow sizes. The shared width still follows the device budget.
- Music, connected call, and navigation use the live compact profile. Voice Memo retains the measured waveform profile. Charging and Low Battery use the same extended compact width. Download and Notification share the icon-pair width. Screen Recording retains a shorter measured indicator profile.
- Expanded notifications and calls share a width. Notifications can be taller because queue details, body text, paging, and actions require more vertical space.
- The reference APK was installed. Its startup did not reach a comparable active app-owned Island during this run. The matrix records available local XML tags and catalog measurements. Matched reference pixels and per-provider production captures remain pending where missing.

Both fixture passes captured all 86 states. All shells had nonzero dimensions and fit horizontally at 1080 px native width and 840 px override width with the double-cutout overlay. At 420 dpi, the narrow timer shell increased from 184 px to 226 px tall after the clock height fix, matching the stopwatch. The test renderer uses the same geometry policy as the production overlay.

## Approved baseline recheck (D-52)

All 86 native fixture states matched the preceding Pixel 9 width and height measurements pixel for pixel. All 86 shells also fit the 320 dp configuration with the simulated double cutout. The matrix compares shell dimensions and horizontal fit. It does not establish per-provider interaction parity.
