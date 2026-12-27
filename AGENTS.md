# AGENTS.md

Guide for coding agents (and humans) working on Rapport. For what the app does, see [README.md](README.md); for the product concept and decisions, see [docs/CONCEPT.md](docs/CONCEPT.md).

## Build and verify

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # or any JDK 17+
./gradlew spotlessCheck lintDebug verifyRoborazziDebug assembleDebug
```

- Run all four before you call a change done. CI runs the same tasks.
- `./gradlew spotlessApply` fixes formatting (ktlint, Android Studio style).
- Lint treats **warnings as errors**. Fix the cause; do not add suppressions or baseline entries without a reason in a comment.
- `verifyRoborazziDebug` runs all JVM unit tests and compares the screenshot tests with the references in `app/src/test/screenshots/`. After an intended UI change, run `./gradlew recordRoborazziDebug`, look at the changed PNGs and commit them with the change.
- Robolectric renders on API 36 (`app/src/test/resources/robolectric.properties`) because it does not support 37 yet.
- There are no instrumented tests. Anything that needs a device (Health Connect permission dialogs, sharing) must be checked by hand, and the change description must say so.
- `compileSdk` is 37.2 (`minorApiLevel = 2`), required by Compose 1.13. Do not lower it.

## Language

- **English** for code, comments, KDoc, docs, `AGENTS.md`, CI workflow and step names, scripts and commit messages.
- **UI text** goes into string resources only, never as literals in Kotlin:
  - `app/src/main/res/values/strings.xml`: English, the default.
  - `app/src/main/res/values-de/strings.xml`: German.
  - Every key must exist in both files (lint `MissingTranslation` fails the build). Use `<plurals>` whenever a number is followed by a word.
- Dates, numbers and units are formatted for the system locale. Do not hardcode `Locale.GERMANY` or `Locale.US`.
- Exported reports (PDF, CSV) use the app language at export time. CSV uses ISO dates and a dot as the decimal separator, so spreadsheets can parse it everywhere.
- Do not use en or em dashes (U+2013, U+2014) anywhere in the repo. Use a comma, colon, parentheses or "to".

## Architecture rules

```
gdn.stieglitz.rapport
├── data/      Health Connect access and settings (Android)
├── domain/    models and pure logic (no Android imports)
├── reminder/  alarm and notification of the weekly reminder (Android)
├── widget/    home screen widget "This week" (Android, RemoteViews)
├── report/    report model, CSV (pure) and the PDF renderer (Android canvas)
└── ui/        Compose screens, one package per destination, theme/
```

- **An iOS app is planned.** `domain/` and the pure parts of `report/` must not import `android.*`, `androidx.*` or Java time zone defaults (pass a `ZoneId`/`Clock` in). They will move into a Kotlin Multiplatform module later; only the data source and the PDF renderer are platform specific.
- Health Connect is reached only through the `ActivitySource` interface; tests use a fake. No test may need a real Health Connect.
- Per-session metrics come from the Health Connect aggregate API, never from summing raw records across apps (that double counts).
- No DI framework: `AppContainer` in `RapportApp.kt` wires things by hand.
- Navigation 3: every destination key is a `@Serializable` `Route` in `ui/Navigation.kt`.

## Privacy

- The app reads Health Connect and **never writes** to it.
- The manifest has **no `INTERNET` permission**. Do not add one, and do not add libraries that need it (analytics, crash reporting, remote fonts, map tiles). CI fails when a built APK requests it, also through a library's manifest (`.github/scripts/check_permissions.sh`).
- Request only the Health Connect permissions that a feature uses, and list each in `docs/PRIVACY.md`.
- Nothing reads health data in the background. The widget shows totals that the app saved while it was open; they are the only health data the app stores, and are deleted with the widget. Activities left out of reports are kept in the instance state of the activity (id, type, start and end only), never on disk. The weekly reminder only names dates; its report is created after the tap.
- Exports are written to the app cache and cleaned up. Never write health data to shared storage without the user choosing the location (Storage Access Framework).
- Test fixtures are synthetic. Never commit real health data.

## Releases

- Before a tag `vX.Y.Z`, update `app/src/main/play/release-notes/{de-DE,en-US}/default.txt` (Play "What's new", at most 500 characters); the release workflow refuses unchanged notes.
- Store texts and graphics live in `app/src/main/play/`. Graphics are rendered by `StoreListingTest`; re-record them with the other screenshots when a screen changes.
- A change to the Health Connect permissions also needs `docs/PRIVACY.md`, `docs/PRIVACY.de.md` and the health apps declaration in the Play Console (the maintainer updates the latter).

## Commits

- English, imperative subject line, body explains why.
