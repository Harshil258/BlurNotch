#!/usr/bin/env bash
set -euo pipefail

for name in ANDROID_KEYSTORE_BASE64 ANDROID_KEYSTORE_PASSWORD ANDROID_KEY_ALIAS ANDROID_KEY_PASSWORD; do
  if [[ -z "${!name:-}" ]]; then
    printf '::error::Missing signing secret %s.\n' "$name" >&2
    exit 1
  fi
done

umask 077
ANDROID_KEYSTORE_PATH=$(mktemp "${RUNNER_TEMP:?}/blur-notch-upload.XXXXXXXX")
export ANDROID_KEYSTORE_PATH
trap 'rm -f "$ANDROID_KEYSTORE_PATH"' EXIT
printf '%s' "$ANDROID_KEYSTORE_BASE64" | base64 --decode > "$ANDROID_KEYSTORE_PATH"
unset ANDROID_KEYSTORE_BASE64

bash gradlew --no-daemon :app:assembleRelease :app:bundleRelease

apk=app/build/outputs/apk/release/app-release.apk
bundle=app/build/outputs/bundle/release/app-release.aab
build_tools="${ANDROID_HOME:?}/build-tools/36.0.0"
version_name=$("$build_tools/aapt" dump badging "$apk" | awk -F"'" '/^package:/ { print $6 }')
if [[ "v$version_name" != "${GITHUB_REF_NAME%-hotfix}" ]]; then
  printf '::error::Release tag %s must match versionName %s.\n' "$GITHUB_REF_NAME" "$version_name" >&2
  exit 1
fi
"$build_tools/apksigner" verify --verbose "$apk"
LC_ALL=C jarsigner -verify "$bundle" | tee "$RUNNER_TEMP/blur-notch-bundle-verification.log"
grep -Fxq 'jar verified.' "$RUNNER_TEMP/blur-notch-bundle-verification.log"

mkdir -p release-artifacts
cp "$apk" release-artifacts/BlurNotch.apk
cp "$bundle" release-artifacts/BlurNotch.aab
(
  cd release-artifacts
  sha256sum BlurNotch.apk BlurNotch.aab > SHA256SUMS
)
