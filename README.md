# Rapport

Android app that turns your activities from **Health Connect** (gym, walking, cycling, running, ...) into a clear overview and a shareable report as PDF or CSV, for any period you choose.

> Status: v0.1, feature complete for a first release. See [CHANGELOG.md](CHANGELOG.md) and [docs/CONCEPT.md](docs/CONCEPT.md).

<p>
  <img src="app/src/test/screenshots/overview_light.png" width="240" alt="Overview of a week">
  <img src="app/src/test/screenshots/detail_strength.png" width="240" alt="Detail of a strength training">
  <img src="app/src/test/screenshots/pdf_standard_1.png" width="240" alt="First page of a PDF report">
</p>

## Features

- **Overview** of a period (this week, last week, last 30 days or a custom range): activities, active time, distance, calories, a chart per day and a breakdown by activity type. Filter by activity type and recording app.
- **Activity details** with heart rate curve and zones, exercises with sets and repetitions, laps and notes. Side by side with the list on tablets and foldables.
- **Export** as PDF in three detail levels (compact, standard, detailed) or as CSV for spreadsheets. Preview, then share or save.
- **Private by design:** read-only access to Health Connect, no internet permission, no analytics.
- **German and English UI**, following the system language.

## Requirements

| | Version |
|---|---|
| Android on the device | 9 (API 28) or later, with Health Connect |
| JDK for building | 17 or later |
| Android SDK | platform `android-37.2` |

The Gradle wrapper downloads everything else.

## Build and install

```bash
sdkmanager "platforms;android-37.2"   # once, if the platform is missing

./gradlew spotlessCheck lintDebug verifyRoborazziDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Tests

- JVM unit tests in `app/src/test`.
- Screenshot tests with [Roborazzi](https://github.com/takahirom/roborazzi) on Robolectric. References live in `app/src/test/screenshots/`. Run `./gradlew recordRoborazziDebug` to update them after an intended UI change.

## CI and releases (GitHub Actions)

| Workflow | Trigger | What happens |
|---|---|---|
| [CI](.github/workflows/ci.yml) | push to `main`, pull requests, manual | Spotless, lint (warnings are errors), unit and screenshot tests, debug APK as an artifact |
| [Release](.github/workflows/release.yml) | tag `vX.Y.Z` | lint, tests, signed release APK and AAB (R8), signature check, GitHub release with SHA-256 checksums |
| [Dependabot](.github/dependabot.yml) | weekly | grouped update PRs for Gradle dependencies and actions |

### Set up releases (once)

1. Create an upload keystore and **keep it safe**:
   ```bash
   keytool -genkeypair -keystore release.jks -alias rapport \
     -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Under *Settings → Secrets and variables → Actions*, add the repository secrets `SIGNING_KEYSTORE_BASE64` (output of `base64 -i release.jks`), `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.
3. Tag a release: `git tag v0.1.0 && git push origin v0.1.0`. Each part is 0 to 99; `versionCode` becomes `X*10000 + Y*100 + Z`.

The AAB is ready for Google Play (with Play App Signing, this keystore is the upload key). With the secret `ANDROID_PUBLISHER_CREDENTIALS` in the environment `google-play`, a tag also uploads it to the internal track and updates the store listing. The steps in the Play Console, with all form answers, are in [docs/PLAY_CONSOLE.md](docs/PLAY_CONSOLE.md).

## Documentation

- [docs/CONCEPT.md](docs/CONCEPT.md): product concept and decisions.
- [docs/PRIVACY.md](docs/PRIVACY.md): what the app reads and where data goes; also the privacy policy for Google Play.
- [CHANGELOG.md](CHANGELOG.md): changes per version.
- [AGENTS.md](AGENTS.md): conventions for coding agents and contributors.

## License

[MIT](LICENSE)
