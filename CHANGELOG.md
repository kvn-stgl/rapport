# Changelog

All notable changes. Versions follow `vX.Y.Z` tags; see the README for how releases are built.

## 0.7.1 (2026-12-27)

- Elliptical is now an activity type of its own, with its own icon and color, in the overview, the filter, PDF and CSV. It was shown as "Workout" before.
- More activity types of their own: wheelchair (was "Walking"), climbing (was "Hiking"), stair climbing, HIIT and boot camp (were "Workout"), skating (was "Other").
- Activities show their exact name, for example "Tennis" instead of "Racket sports" or "Treadmill" instead of "Running": in the overview, the details, PDF and CSV. Filter, totals and colors keep the groups; the CSV has a new column "Activity" for the exact name next to "Type".
- When two apps recorded the same activity, the more exact name is shown, for example "Elliptical" instead of "Workout".

## 0.7.0 (2026-12-27)

- Fixed: the app crashed when a setting could not be saved, for example because the storage was full. It now shows a message.
- Fixed: a change of period, format, level or comment while an export was being created was ignored, so the finished file did not match the screen. The export now starts over.
- Clearer export screen: compact rows instead of large cards, and the button to create, then to share or save, always stays in view. The finished export appears at the top. Print and "Open in another app" are in the menu. The filter can be cleared there, and "Contents" opens the choice of figures, comparison and dates that is also in the settings.
- New setting "Date next to the weekday": the chart per day in the PDF then shows dates such as "Mon, 12/7" for periods of up to 7 days. Off by default.
- Leave single activities out of PDF and CSV: in the export, with a long press in the overview, or in the details. The overview marks them. The choice is kept until you close the app.
- Developer mode: the raw data of an activity and the log now name the apps that the heart rate comes from. It is matched by time, so a watch can supply it for a workout that another app recorded.

## 0.6.0 (2026-12-26)

- Developer mode: tap the version in the settings seven times. It adds a Debug tab (calls to Health Connect, state of the app, share the log, clear the cache) and shows the raw data and hidden duplicates of each activity. The log is kept in memory only.

## 0.5.2 (2026-12-26)

- Fixed: activities showed the package of the recording app (such as `com.example.app`) instead of its name for many apps. The name now appears for installed apps that use Health Connect, in the app and in PDF and CSV exports.

## 0.5.1 (2026-12-20)

- CSV export: values that start with a formula after leading spaces, or with a full width sign such as ＝, are now kept as text too.

## 0.5.0 (2026-12-17)

- Clearer settings: short groups in which every row shows its current value and opens a dialog to change it.
- Choose which figures a report contains: active time, distance and calories can be left out in the settings, for PDF and CSV.

## 0.4.0 (2026-12-17)

- Home screen widget "This week": active time, activities, distance, calories and a bar per day. It shows the numbers from the last time the app was open, says from when they are, and opens this week with a tap. No health data is read in the background.
- Comparison with the period before, in the overview and the PDF report: the change in activities, active time, distance and calories. This week is compared with the same weekdays of last week, up to the same time of day. The settings can turn it off for the PDF.

## 0.3.1 (2026-12-17)

- Fixed: the full screen view of a PDF report showed a loading indicator forever (since 0.3.0). If a report really cannot be opened, the view now says so after a few seconds.

## 0.3.0 (2026-12-17)

- Weekly reminder: a notification on a day and time of your choice (off by default, in the settings). A tap creates the report for last week. No health data is read in the background.

## 0.2.0 (2026-12-17)

- Print a PDF report directly: next to the preview and in the full screen view, through Android's print dialog.

## 0.1.1 (2026-12-17)

No changes to the app.

- First release uploaded to Google Play by the release workflow, together with the store listing.
- The README and the project site link to the Play listing and show the app logo.

## 0.1.0 (2026-12-17)

First release.

- Connect to Health Connect with read-only permissions; optional data (heart rate, distance, calories, steps, speed, power, elevation, history older than 30 days) can be granted one by one.
- Overview of a period with key figures, a chart of active time per day, a breakdown by type, filters by type and recording app, and the activities grouped by day. Duplicates recorded by two apps are merged; overlapping time counts once.
- Activity details with heart rate curve and zones, exercises, laps and notes; list and detail side by side on wide screens.
- Export as PDF (A4, compact, standard or detailed) or CSV, with preview, share and save. Exports stay in the private cache and are deleted after 24 hours.
- A created PDF opens on the whole screen in the app (zoom, fast scrolling, text selection with androidx.pdf, parsed in an isolated process); any export can also be opened in another app.
- Google Play: store listing in German and English with rendered screenshots and graphics, privacy policy on GitHub Pages, upload to the internal track from the release workflow.
- Settings for the first day of the week, maximum heart rate, default detail level, the name in the report and dynamic color.
- Illustrations drawn in code that follow the theme, dark mode and dynamic color; a ring chart of the time per type in the overview and the PDF; a logo mark in the PDF header.
- Charts draw themselves in once (bars grow, the ring sweeps, the heart rate curve unrolls) and the illustrations move gently; all motion stops when the system setting removes animations.
- An animated splash screen on Android 12 and later: the logo assembles itself, then lifts away into the app.
- German and English.
