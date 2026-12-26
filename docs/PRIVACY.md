---
permalink: /privacy/
title: Rapport privacy policy
---

# Privacy policy

*Effective December 26, 2026. [Deutsche Fassung](../privacy/de/)*

Rapport reads activity data from Health Connect and turns it into reports. This page lists exactly what it reads, why, and where the data goes. It is also the privacy policy for distribution through Google Play.

## Summary

- Rapport **only reads** from Health Connect. It never writes, changes or deletes health data.
- Rapport has **no internet permission**. Health data cannot leave the device through the app, except in an export that you share, save or print yourself.
- No accounts, no analytics, no crash reporting, no ads.

## Health Connect permissions

| Permission | Used for | Required |
|---|---|---|
| `READ_EXERCISE` | The activities themselves: type, start and end, title, notes, segments (exercises, sets), laps | Yes |
| `READ_HEART_RATE` | Average, minimum and maximum heart rate per activity, heart rate curve and zones | No |
| `READ_DISTANCE` | Distance per activity | No |
| `READ_ACTIVE_CALORIES_BURNED`, `READ_TOTAL_CALORIES_BURNED` | Calories per activity | No |
| `READ_STEPS` | Steps per activity; a hint when walks were recorded as steps only | No |
| `READ_SPEED` | Average speed per activity | No |
| `READ_POWER` | Average power per activity (cycling, rowing) | No |
| `READ_ELEVATION_GAINED` | Elevation gain per activity | No |
| `READ_HEALTH_DATA_HISTORY` | Reports for periods more than 30 days before the first permission grant, and the comparison with the period before them | No |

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
