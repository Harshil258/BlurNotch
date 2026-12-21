#!/usr/bin/env bash
# Fails when app-chrome screens bypass the design system (ui/kit + AppTheme tokens).
# The paywall hero phone mock is exempt. Island renderers get a ratchet check (below).
set -u
root="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/java/com/blur/notch/notificationbar/ui"
dirs=("$root/screens" "$root/dialogs")
patterns=(
  'Color\(0x'
  'RoundedCornerShape\([0-9]+(\.[0-9]+)?\.dp\)'
  '[0-9]\.?[0-9]*\.sp\b'
  'Brush\.(linear|horizontal|vertical)Gradient'
  'accent = (AppTheme\.)?colors\.accent\b'
)
# Allowlist: device mocks (Premium, Live + its LiveStage split, charging, border) draw a phone; OrderTracking shows real third-party brand colours.
allow='OrderTrackingSettingsScreen.kt|PremiumScreen.kt|LiveActivitiesScreen.kt|LiveStage.kt|SmallChargingNotchAnimScreen.kt|BorderAnimationScreen.kt'
fail=0
for p in "${patterns[@]}"; do
  hits=$(grep -rnE "$p" "${dirs[@]}" --include=*.kt | grep -vE "$allow")
  if [ -n "$hits" ]; then
    echo "== $p"
    echo "$hits" | sed "s#$root/##"
    fail=1
  fi
done
# Island renderers: raw colour / font-size literals may only shrink (ratchet). Token homes are exempt.
# `scripts/ui_guard.sh --update-baseline` rewrites the baseline after literals move into tokens.
island_dirs=("$root/components" "$root/island")
island_allow='/island/tokens/|IslandKit\.kt'
baseline="$(dirname "$0")/ui_guard_island_baseline.txt"
island_counts() {
  for entry in 'color=Color\(0x' 'fontSize=fontSize *= *[0-9]'; do
    grep -rcE "${entry#*=}" "${island_dirs[@]}" --include=*.kt | grep -vE "$island_allow" | grep -v ':0$' |
      sed -E "s#$root/##; s#^(.*):([0-9]+)\$#${entry%%=*} \1 \2#"
  done | sort
}
if [ "${1:-}" = "--update-baseline" ]; then
  island_counts > "$baseline"
  echo "ui_guard: island baseline updated"
  exit 0
fi
while read -r kind file count; do
  allowed=$(awk -v k="$kind" -v f="$file" '$1 == k && $2 == f { print $3 }' "$baseline" 2>/dev/null)
  if [ "$count" -gt "${allowed:-0}" ]; then
    echo "== island $kind literals grew in $file: $count > ${allowed:-0}"
    fail=1
  fi
done < <(island_counts)
[ $fail -eq 0 ] && echo "ui_guard: clean"
exit $fail
