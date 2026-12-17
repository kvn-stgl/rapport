# Privacy

Rapport reads activity data from Health Connect and turns it into reports. This page lists exactly what it reads, why, and where the data goes. It is also the privacy policy for distribution through Google Play.

## Summary

- Rapport **only reads** from Health Connect. It never writes, changes or deletes health data.
- Rapport has **no internet permission**. Health data cannot leave the device through the app, except in an export that you share or save yourself.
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
| `READ_HEALTH_DATA_HISTORY` | Reports for periods more than 30 days before the first permission grant | No |

Without an optional permission the app still works; the matching numbers stay empty. All permissions can be revoked at any time in the Health Connect settings.

Rapport does not read exercise routes (GPS), sleep, weight, nutrition or any medical data.

## Data on the device

- Settings (for example the first day of the week or the maximum heart rate) are stored in the app's private storage.
- Health data is read when a screen or report needs it and kept in memory only. The app keeps no copy of it.
- Exports (PDF, CSV) are created in the app's private cache when you ask for one, and deleted after 24 hours. You decide where an export goes: through the share sheet or by saving it to a location you pick.
- Android backup is turned off for the app.

## Contact

Questions or concerns: open an issue at https://github.com/kvn-stgl/rapport/issues.
