<p align="center">
  <img src="docs/logo.svg" width="112" height="112" alt="Rapport logo">
</p>

<h1 align="center">Rapport</h1>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=gdn.stieglitz.rapport">Get it on Google Play</a>
  ·
  <a href="https://kvn-stgl.github.io/rapport/">Website</a>
</p>

Android app that turns your activities from **Health Connect** (gym, walking, cycling, running, ...) into a clear overview and a shareable report as PDF or CSV, for any period you choose.

<p>
  <img src="app/src/test/screenshots/overview_light.png" width="240" alt="Overview of a week">
  <img src="app/src/test/screenshots/detail_strength.png" width="240" alt="Detail of a strength training">
  <img src="app/src/test/screenshots/pdf_standard_1.png" width="240" alt="First page of a PDF report">
</p>

## Features

- **Overview** of a period (this week, last week, last 30 days or a custom range): activities, active time, distance, calories, each compared with the period before, a chart per day and a breakdown by activity type. Filter by activity type and recording app.
- **Activity details** with heart rate curve and zones, exercises with sets and repetitions, laps and notes. Side by side with the list on tablets and foldables.
- **Export** as PDF in three detail levels (compact, standard, detailed) or as CSV for spreadsheets. Choose whether it contains active time, distance and calories and whether the PDF chart shows dates next to the weekdays, and leave out single activities (also with a long press in the overview or in the details). Preview, then share or save.
- **Weekly reminder** (optional): a notification on a day and time you pick; a tap creates the report for last week.
- **Widget "This week"** for the home screen, with the numbers from the last time the app was open.
- **Developer mode** (tap the version in the settings seven times): log of the calls to Health Connect, state of the app, raw data and hidden duplicates of each activity.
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
| [CI](.github/workflows/ci.yml) | push to `main`, pull requests, manual | Spotless, lint (warnings are errors), unit and screenshot tests, debug APK (as an artifact only for manual runs: `gh workflow run ci.yml --ref <branch>`) |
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

### Google Play

The app is [on Google Play](https://play.google.com/store/apps/details?id=gdn.stieglitz.rapport); with Play App Signing, the keystore above is the upload key. The `Google Play internal track` job of the release workflow uploads the signed AAB to the internal track and updates the store listing:

- Credentials: the secret `ANDROID_PUBLISHER_CREDENTIALS` (JSON key of a service account that may release to testing tracks and manage the store presence) in the environment `google-play`, which only tags `v*` may use. Without it the job is skipped.
- Store texts, release notes and graphics: `app/src/main/play/` ([Gradle Play Publisher](https://github.com/Triple-T/gradle-play-publisher) layout). The graphics are rendered by `StoreListingTest`.
- Before each tag, update `app/src/main/play/release-notes/{de-DE,en-US}/default.txt`; the workflow refuses unchanged notes.
- Contact details, category and the app content forms (health apps declaration, data safety) are kept in the Play Console. When the Health Connect permissions change, update the health apps declaration and [docs/PRIVACY.md](docs/PRIVACY.md) together.
- Promotion from the internal track to closed testing and production is done by hand in the Play Console.

## Documentation

- [Website](https://kvn-stgl.github.io/rapport/) (German, English): built from `docs/`. Texts live in `scripts/site.py` (run it to regenerate `docs/index.html` and `docs/en/index.html`); images come from the store graphics via `scripts/site-images.sh`.
- [docs/CONCEPT.md](docs/CONCEPT.md): product concept and decisions.
- [docs/PRIVACY.md](docs/PRIVACY.md): what the app reads and where data goes; also the privacy policy for Google Play, published at https://kvn-stgl.github.io/rapport/privacy/ ([German](docs/PRIVACY.de.md)).
- [CHANGELOG.md](CHANGELOG.md): changes per version.
- [AGENTS.md](AGENTS.md): conventions for coding agents and contributors.

## License

[MIT](LICENSE)
