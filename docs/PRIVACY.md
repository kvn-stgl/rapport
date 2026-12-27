---
permalink: /privacy/
title: Rapport privacy policy
---

# Privacy policy

*Effective December 27, 2026. [Deutsche Fassung](../privacy/de/)*

Rapport reads activity data from Health Connect and turns it into reports. This page lists exactly what it reads, why, and where the data goes. It is also the privacy policy for distribution through Google Play.

## Summary

- Rapport **only reads** from Health Connect. It never writes, changes or deletes health data.
- Rapport has **no internet permission**. Health data cannot leave the device through the app, except in an export that you share, save or print yourself.
- No accounts, no analytics, no crash reporting, no ads.

## Health Connect permissions

| Permission | Used for | Required |
|---|---|---|
| `READ_EXERCISE` | The activities themselves: type, start and end, title, notes, segments (exercises, sets), laps | Yes |
| `READ_HEART_RATE` | Average and maximum heart rate, heart rate curve and time in the heart rate zones of each activity, to show how intense it was: in the details, the detailed PDF and (average and maximum) the CSV. The minimum appears only in the raw data of the developer mode | No |
| `READ_DISTANCE` | Distance per activity, per sport and in total for a period, and its change against the period before, to follow your training volume: in the overview, the details, the widget, PDF and CSV | No |
| `READ_ACTIVE_CALORIES_BURNED` | Calories per activity and in total for a period, and their change against the period before, to judge the effort: in the overview, the details, the widget, PDF and CSV | No |
| `READ_TOTAL_CALORIES_BURNED` | The same calorie figure for activities whose recording app stored only total calories; it would be empty otherwise | No |
| `READ_STEPS` | Steps taken during an activity: in the details, the detailed PDF and the CSV. Also a hint in the overview when walks were recorded as steps only, which explains why they are missing | No |
| `READ_SPEED` | Average pace (running, walking, hiking) or average speed (other sports) of an activity, to see how fast it was: in the details | No |
| `READ_POWER` | Average power of an activity, for example from a power meter when cycling or rowing, to compare the intensity: in the details and the detailed PDF | No |
| `READ_ELEVATION_GAINED` | Elevation gain of an activity, to see how demanding a route was: in the details, the detailed PDF and the CSV | No |
| `READ_HEALTH_DATA_HISTORY` | Overview and reports for periods more than 30 days before the first permission grant, and the comparison with the period before them. Without it, older activities are missing | No |

Without an optional permission the app still works; the matching numbers stay empty. All permissions can be revoked at any time in the Health Connect settings.

Rapport does not read exercise routes (GPS), sleep, weight, nutrition or any medical data.

### Limited use

The use of information received from Health Connect adheres to the [Health Connect Permissions policy](https://support.google.com/googleplay/android-developer/answer/12991134), including the Limited Use requirements. In particular, Rapport uses health data only to show it to you and to build the reports you ask for. It does not sell it, does not use it for advertising, does not transfer it to anyone, and no human reads it.

## Other permissions

| Permission | Used for | Required |
|---|---|---|
| `POST_NOTIFICATIONS` | The weekly reminder, if you turn it on in the settings | No |
| `RECEIVE_BOOT_COMPLETED` | Planning the reminder again after a restart of the device | No |

The reminder reads no health data in the background. Its notification names only the dates of the week; the report is created after you tap it.

## Data on the device

- Settings (for example the first day of the week, the maximum heart rate or the time of the weekly reminder) are stored in the app's private storage.
- Health data is read when a screen or report needs it and kept in memory only. The app keeps no copy of it, with one exception:
- If you place the widget "This week" on your home screen, the app stores the totals it shows (number of activities, active time per day, distance and calories of the current week) in its private storage. They are updated only while the app is open and deleted when you remove the widget. Anyone who can see your home screen can see the widget.
- Activities you leave out of reports are remembered until you close the app. So that they stay left out when Android ends the app in the background, the app hands Android the id, type, start and end of these activities as part of the saved state of the screen, without measured values. Android discards it when you close the app.
- Exports (PDF, CSV) are created in the app's private cache when you ask for one, and deleted after 24 hours. You decide where an export goes: through the share sheet, by saving it to a location you pick, or to a printer through Android's print dialog.
- The optional developer mode logs the calls to Health Connect: time, period, recording apps, number of records and errors, but no measured values. The log is kept in memory only, is deleted when you turn the mode off or the app ends, and leaves the app only if you share it.
- Android backup is turned off for the app.
- The PDF viewer of the app opens reports in an isolated process of the app, which has no access to anything else.

## Sharing

Rapport shares nothing by itself. An export reaches other people or apps only when you send, save or print it, and the privacy policy of the receiving app or print service applies from then on.

## Children

Rapport is not directed at children under 13.

## Changes

Changes to this policy are published on this page with a new effective date. The history is visible in the [project repository](https://github.com/kvn-stgl/rapport/commits/main/docs/PRIVACY.md).

## Contact

Questions or concerns: open an issue at https://github.com/kvn-stgl/rapport/issues.
