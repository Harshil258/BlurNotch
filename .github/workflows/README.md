# BlurNotch CI/CD

| Workflow | Trigger | Output |
| --- | --- | --- |
| [Android CI](android-ci-cd.yml) | Pull request, push to `main`, or manual run | Debug APK in Actions |
| [Signed Android release](build-and-release.yml) | Version tag push or manual run on an existing tag | Verified signed APK, AAB, and SHA-256 checksums in Actions and a draft GitHub release |
| [Upload to Google Play internal testing](deploy-to-play-store.yml) | Manual run from `main` with the signed release run ID | The existing signed AAB uploaded to the internal track |

The shared [Android setup action](actions/android/action.yml) installs JDK 21 and Android SDK 36. Keep its SDK and build-tools versions aligned with the app and [release script](scripts/build-release.sh).

## GitHub setup

Create these environments under **Settings → Environments**. Restrict `android-signing` to release tags such as `v*` and `google-play-internal` to the `main` branch.

| Environment | Secret | Value |
| --- | --- | --- |
| `android-signing` | `ANDROID_KEYSTORE_BASE64` | Base64 of the original upload keystore file, such as `blurnotificationjks` |
| `android-signing` | `ANDROID_KEYSTORE_PASSWORD` | Upload keystore password |
| `android-signing` | `ANDROID_KEY_ALIAS` | Upload key alias |
| `android-signing` | `ANDROID_KEY_PASSWORD` | Upload key password |
| `google-play-internal` | `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` | Play service-account JSON with release access for `com.blur.notch.notificationbar` |

On macOS, the keystore can be streamed directly into the GitHub secret with authenticated GitHub CLI access:

```bash
base64 < /absolute/path/to/blurnotificationjks | gh secret set ANDROID_KEYSTORE_BASE64 --env android-signing
```

Use a keystore whose certificate matches the upload certificate in Play Console under **App integrity**. The workflow decodes it into a temporary runner file and removes it when the build exits. For local signed builds, Gradle accepts `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. Use an absolute keystore path.

Set the `ADMOB_APP_ID` variable on the signing environment for releases using real ads. An empty value uses the app's existing sample AdMob ID. CI uses the Firebase client configuration already in the project. The Play service-account JSON belongs in the environment secret.

Enable the Google Play Android Developer API for the service account's project, grant the account access to this app and its testing track in Play Console, and complete any first-release setup required in Play Console before using automated uploads.

## Release procedure

1. Update `versionName` and increment `versionCode` in `app/build.gradle.kts`. The version code must be higher than previous Play uploads.
2. Push the version change to `main` and check Android CI. Create and push a tag matching the version name, such as `v1.0` or `v1.2.3`. A same-version GitHub rebuild may use `v1.5-hotfix` for version 1.5. To dispatch manually, select that existing tag in **Actions → Signed Android release**.
3. Review the draft release and its APK, AAB, and checksum file. If a draft already exists for this tag, the workflow fails without replacing its assets.
4. For Play internal testing, copy the numeric run ID from the successful signed release URL ending in `/actions/runs/<id>`. Dispatch **Upload to Google Play internal testing** from `main` with that ID within the signed artifact's 30-day retention period.
5. Confirm the upload in the Play Console internal track. Production promotion is a separate action in Play Console.

To check the configuration locally, run `actionlint` and `bash -n .github/workflows/scripts/build-release.sh`.
