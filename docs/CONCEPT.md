# Rapport: concept

**Rapport** is an Android app that reads your activities (gym, walking, cycling, running, swimming, ...) from Health Connect, shows them clearly and exports any period (default: last week) as a PDF or CSV. The report can be shared with a coach, a doctor, a physio or kept for yourself.

| | |
|---|---|
| Name | Rapport (German/French for "report") |
| Application ID / namespace | `gdn.stieglitz.rapport` |
| Repository | `github.com/kvn-stgl/rapport`, public, MIT |
| Languages | Code, comments, docs, commits: English. UI: German and English (follows the system language) |
| Distribution | GitHub Releases first, Google Play later |

## Decisions

1. Name: Rapport.
2. Repository: public.
3. Code and docs in English; the app UI in German and English.
4. Scope: activities only (exercise sessions and their metrics). No weight, sleep or resting heart rate.
5. Distribution: GitHub Releases now, Google Play later. Build an AAB from day one and keep the Play requirements in mind (Health Connect declaration, privacy policy, data safety form).
6. Audience: varies. The report therefore has selectable detail levels instead of one fixed layout.
7. iOS: an iOS app is planned for later. The app stays Android-only for now (Health Connect exists only on Android; iOS needs HealthKit), but `domain/` and the pure parts of `report/` are written without Android dependencies, so they can move into a Kotlin Multiplatform module later.
8. Charts: own small chart composables instead of Vico. The same chart model is drawn in the app (Compose `Canvas`) and in the PDF (Android `Canvas`), so both look alike, and there is one dependency less.

## 1. Data source

**Health Connect** (Jetpack `androidx.health.connect:connect-client`) is the Android "Google Health" layer. It is part of the system since Android 14 and is available as an app on Android 9 to 13. Google Fit, Fitbit, Samsung Health, Garmin, Strava and others write into it. Reads happen on the device: no server, no OAuth, no Google verification. The Google Fit APIs are deprecated. The cloud Google Health API would need OAuth and a Google review, and is out of scope.

**Records read (read-only):**

| Record | Used for |
|---|---|
| `ExerciseSessionRecord` | Type (gym, walking, cycling, ...), start/end, title, notes, segments (exercises/sets), laps, source app |
| `ExerciseRoute` (inside a session) | Optional route sketch and GPX later. Needs `READ_EXERCISE_ROUTES`, confirmed per session. |
| `HeartRateRecord` | Average and maximum heart rate, curve, zones |
| `DistanceRecord` | Distance |
| `ActiveCaloriesBurnedRecord` / `TotalCaloriesBurnedRecord` | Calories |
| `StepsRecord` | Steps during walking and running |
| `SpeedRecord`, `PowerRecord`, `ElevationGainedRecord` | Cycling and running metrics |

- Per-session metrics come from the Health Connect aggregate API over the session time range, not from summing raw data ourselves (this avoids double counting across apps).
- `READ_HEALTH_DATA_HISTORY` is needed for periods older than 30 days before the first grant.
- Caveat: some apps record walks only as steps, not as sessions. The overview shows a hint when no sessions exist but steps do.
- Duplicates: the same workout recorded by two apps (for example watch and phone) is shown once. Sessions count as duplicates when they overlap by at least 80 % and have the same or a compatible type (walking, hiking and running), or overlap by 95 % whatever their type. The richer session is kept.
- Known limitation: when two different sessions overlap without being duplicates (a workout inside a walk), their overlapping time counts once in the total duration, but distance and calories of the overlap are included in both sessions and so in the totals.

## 2. Features

**MVP (v0.1)**
1. **Onboarding:** short explanation, Health Connect permissions, handling of a missing or outdated Health Connect.
2. **Overview:**
   - Period chips (This week · Last week · Last 30 days · Custom via `DateRangePicker`).
   - KPI tiles: sessions, total time, distance, kcal.
   - Bar chart per day, colored by activity type.
   - Breakdown by activity type.
   - Sessions grouped by day.
3. **Filter** by activity type and source app.
4. **Session detail:** key metrics, heart rate curve with zones, segments/sets, laps, notes, source app.
5. **Export:**
   - Period and activity filter (shared with the overview).
   - Single activities can be left out. They are chosen in the export, by a long press in the overview or in the session detail. The overview marks them but still counts them, the totals and the comparison in the report are without them, and the report does not mention it, as it is given to others. The choice is never written to disk by the app and lasts until the app is closed; Android keeps it in the saved state of the screen, so that it survives when the process is ended in the background.
   - Detail level: **Compact** (key figures and a table of all sessions), **Standard** (plus the chart per day and the breakdown by type), **Detailed** (plus a section per session with heart rate curve, zones and exercises; a section never splits across pages).
   - Name from the settings and an optional comment in the header.
   - Format, preview (rendered PDF pages, first CSV lines), then share or save.
   - The options are rows that show their value and open a dialog. The next step (create, then share or save) stays in view below them; print, open in another app and create again are in a menu. What a report contains is a setting that can also be changed here.
6. **Settings:** first day of the week, units, maximum heart rate for zones, default detail level, which figures a report contains (active time, distance, calories), dates next to the weekdays in the PDF chart (off by default), theme.

**Export formats:** PDF (A4, drawn with `PdfDocument`, same chart models as the app) and CSV (one row per session, for Excel and Sheets). The CSV follows the spreadsheet conventions of the app language: comma and decimal point, or semicolon and decimal comma (German Excel). Dates are ISO, the file starts with a UTF-8 byte order mark, and cells that a spreadsheet would run as a formula are prefixed with an apostrophe. Later: GPX per session, HTML/Markdown, JSON.

**Later (v0.2+):**
- Comparison with the previous period: done, for the totals in the overview and the PDF (there it can be turned off in the settings, as reports are given to others). It covers as many days directly before; a running week is compared with the same weekdays, and a running day only up to the same time. It is left out when Health Connect may hide part of the earlier days (no history permission), when nothing was recorded then, and for periods over 100 days, to save Health Connect's call quota.
- Weekly reminder: done. It is a notification whose tap creates the report, not a report made in the background, which would need `READ_HEALTH_DATA_IN_BACKGROUND`. It uses AlarmManager, because WorkManager brings a network permission.
- Route sketch drawn as a polyline, without a map tile service and without an API key.
- Widget "This week": done. It shows the numbers the app saved when it was last open, because reading in the background would need `READ_HEALTH_DATA_IN_BACKGROUND`. It uses plain RemoteViews, because Glance brings WorkManager and with it a network permission.

## 3. UI/UX

- Jetpack Compose, **Material 3 Expressive**, dynamic color (Android 12+) with a custom fallback scheme, dark mode.
- Adaptive layout (`NavigationSuiteScaffold`, list-detail on tablets and foldables), edge-to-edge, predictive back.
- Three destinations: **Overview · Export · Settings**. Session details open from the list.
- The main path "last week as PDF" takes two taps.
- Skeleton loading, clear empty and error states, and a call to action when permissions are missing.
- Accessibility: chart content descriptions, WCAG AA contrast, font scaling.
- Strings in `values/` (English) and `values-de/` (German). Lint fails on a missing translation.

## 4. Technology (December 2026)

Versions are checked against the documentation (Context7/Maven) during scaffolding. The baseline is what Lanista Sync uses:

- **Build:** Kotlin 2.5, AGP 9.5 (built-in Kotlin), Gradle 9.9, version catalog, JDK 21 in CI.
- **SDK levels:** `compileSdk` and `targetSdk` 37, `minSdk` 28.
- **UI:** Compose BOM 2026.12, Material 3 Expressive, `material3-adaptive`, **Navigation 3**, Lifecycle/ViewModel.
- **Health:** Health Connect client 1.1.x.
- **Charts:** own chart composables on Compose `Canvas`; the PDF draws the same chart model on Android `Canvas` (see decision 8).
- **PDF:** `android.graphics.pdf.PdfDocument` with a small custom layout engine (page breaks, tables, header and footer). We avoid iText because of its AGPL license.
- **Preview, share, save:**
  - Preview with `androidx.pdf` or `PdfRenderer`.
  - Share through `FileProvider` and the share sheet.
  - Save through the Storage Access Framework (`CreateDocument`).
- **State:** DataStore for settings, no database of our own. Health Connect is the single source of truth.
- **DI and concurrency:** manual DI (`AppContainer`), coroutines/Flow.

**Architecture:** one app module with these packages:

```
gdn.stieglitz.rapport
├── data/      HealthConnectSource (read + aggregate), SettingsStore
├── domain/    Activity, ActivityType, PeriodSummary, ReportSpec; pure functions
├── report/    ReportBuilder (model -> document), PdfReportRenderer, CsvWriter
└── ui/        overview/, detail/, export/, settings/, onboarding/, theme/
```

`domain` and `report` contain plain logic and are fully unit-testable. Health Connect sits behind an interface with a fake implementation for tests.

## 5. Privacy

- Data is read-only and stays on the device. There is **no `INTERNET` permission**.
- No analytics and no third-party crash reporting. `allowBackup` is off.
- Exports go to the app cache and are deleted after 24 hours.
- A privacy policy page (GitHub Pages) and a permissions rationale activity. Both are required by Health Connect and Google Play.

## 6. Quality

- **Unit tests:** period logic (first day of the week, time zones, sessions across midnight), aggregation, activity type mapping, CSV, report model.
- **Screenshot tests:** Roborazzi for the main screens in light, dark, German and English.
- **PDF golden tests:** render the pages and compare them with reference images.
- **Static checks:** lint with warnings as errors, Spotless/ktlint.

## 7. GitHub, AGENTS.md, CI/CD

- **AGENTS.md:** build and verify commands, package layout, conventions (English code and docs, German and English strings, no network permission, tests before "done"), commit style.
- **`ci.yml`** (push to `main`, pull requests): Gradle wrapper validation, Spotless, lint, unit and screenshot tests, debug APK (as an artifact only for manual runs).
- **`release.yml`** (tag `vX.Y.Z`):
  - Signed release APK and AAB, shrunk with R8, plus SHA-256.
  - GitHub Release.
  - `versionCode` derived from the tag, signing through repository secrets.
- **Shared setup:** a composite action for JDK, Android SDK and the Gradle cache.
- **Maintenance:** Dependabot (weekly, grouped) and branch protection on `main` with required checks.
- **Later:** Google Play internal track via `gradle-play-publisher`, after the Health Connect declaration has been approved.

## 8. Implementation steps

1. Scaffold the project: Gradle, catalog, theme, navigation, empty screens, README, AGENTS.md, LICENSE, CI. Create the public GitHub repo and push a first green build.
2. Connect Health Connect: permissions, onboarding, `HealthConnectSource` with a fake and tests.
3. Build the overview, filters and session detail with charts.
4. Build the report model, PDF renderer (three detail levels), CSV, and the export screen with preview and share.
5. Polish: empty states, accessibility, screenshot and golden tests.
6. Ship v0.1.0: release workflow, signing, privacy policy.
