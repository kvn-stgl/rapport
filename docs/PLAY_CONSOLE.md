# Publishing on Google Play

The steps that only the account owner can do in the [Play Console](https://play.google.com/console), with the answers for every form. Everything else (signed bundle, store listing, graphics, privacy policy, upload) comes from this repository.

## What the repository provides

| Item | Where |
|---|---|
| Upload key | `~/.android-keys/rapport-upload.jks` on the maintainer's Mac (password in the macOS keychain, item "Rapport upload keystore"); in CI as the `SIGNING_*` secrets |
| Signed App Bundle | Release workflow on a tag `vX.Y.Z`, attached to the GitHub release |
| Title, descriptions, release notes (de-DE, en-US) | `app/src/main/play/` |
| Icon, feature graphic, phone screenshots | `app/src/main/play/listings/*/graphics/`, rendered by `StoreListingTest` (`./gradlew recordRoborazziDebug`) |
| Privacy policy | https://kvn-stgl.github.io/rapport/privacy/ (from `docs/PRIVACY.md`, German at `/privacy/de/`) |
| Upload to the internal track | `play` job of the release workflow, once `ANDROID_PUBLISHER_CREDENTIALS` is set |

Not in the repository, set once in the console: default language, contact email and website (*Store settings*). CI updates only texts and graphics, so it never touches them.

## 1. Create the app

*Home → Create app*

- App name: `Rapport: Trainingsbericht`
- Default language: German (Germany), de-DE
- App or game: App; Free
- Accept the declarations.

## 2. First upload by hand

Google Play needs one manual upload before the API (and with it CI) may publish.

1. Tag the first release: `git tag v0.1.0 && git push origin v0.1.0`. The `play` job skips itself, as no credentials are set yet.
2. Download `rapport-0.1.0.aab` from the GitHub release.
3. *Test and release → Testing → Internal testing → Create new release*. Play App Signing: accept "Use Google-generated key". Upload the AAB; the release notes are in `app/src/main/play/release-notes/`.
4. Add yourself as an internal tester (an email list), roll out, install through the opt-in link.

Until this first release is rolled out, the app is a *draft app*, and the API accepts only releases with the status draft. Should CI upload before that, set the repository variable `PLAY_RELEASE_STATUS` to `draft` (*Settings → Secrets and variables → Actions → Variables*) and remove it afterwards.

## 3. App content (Policy → App content)

| Form | Answer |
|---|---|
| Privacy policy | `https://kvn-stgl.github.io/rapport/privacy/` |
| Ads | No, the app contains no ads |
| App access | All functionality is available without special access (no login). Note for reviewers: "The app reads activities from Health Connect. Without recorded activities it shows an empty state; record a workout in any fitness app or in the Health Connect test data, then pick 'Last week'." |
| Content rating | Questionnaire, category "Utility, productivity, communication or other": no violence, no sexual content, no gambling, no user interaction, no sharing of location, no purchases. Expected result: PEGI 3 / USK 0 |
| Target audience | 18 and over (simplest; avoids the Families policy. Health data and children add requirements) |
| News app | No |
| Government app | No |
| Financial features | None |
| Health apps declaration | See section 4 |
| Data safety | See section 5 |

## 4. Health apps declaration

*App content → Health apps*

**Health features:** Activity and fitness (tracking and reporting of exercise). Not a medical device, no medical functions.

**Health Connect: data types and reasons.** Request exactly these read permissions (all in the manifest; no write permissions):

| Data type | Reason to enter |
|---|---|
| Exercise | Rapport creates PDF and CSV reports of the user's workouts for a period they choose. It reads exercise sessions (type, start and end, title, notes, segments, laps) to list each workout and to sum up count and active time per day and per sport. |
| Heart rate | Shows average, minimum and maximum heart rate per workout, a heart rate curve and time in heart rate zones, in the app and in the report. Optional. |
| Distance | Shows the distance of each workout and the total for the period. Optional. |
| Active calories burned, Total calories burned | Shows the calories of each workout and the total for the period. Optional. |
| Steps | Shows steps per workout and points out walks that were recorded only as steps. Optional. |
| Speed | Shows average speed or pace per workout. Optional. |
| Power | Shows average power per workout for cycling and rowing. Optional. |
| Elevation gained | Shows elevation gain per workout. Optional. |
| Read health data history | Lets users create reports for periods that are more than 30 days old, such as a quarterly report for a coach. Optional. |

The policy also asks that the privacy policy in the store is the same one shown in Health Connect. The app's permission rationale screen (`PrivacyActivity`, opened from Health Connect) sums up the policy and links to the same URL (`privacy_policy_url`).

## 5. Data safety

*App content → Data safety*

- **Does your app collect or share any of the required user data types?** Yes.
  Google counts data as "collected" when it leaves the device. Rapport never sends anything itself, but the user can share a report through the share sheet. Google's guidance treats user-initiated sharing to another app of the user's choice as not "shared" by the developer, and on-device processing as not "collected". The safe answer, and the one that matches the privacy policy, is:
- **Collected:** none. **Shared:** none. Answer "No" for each data type if the form asks per type.
  If the console insists on a declaration because of the health permissions, declare *Health and fitness → Health info, Fitness info*, **Collected: no, Shared: no, processed ephemerally: yes**, purpose *App functionality*, optional for the user.
- **Is all data encrypted in transit?** Not applicable, nothing is transmitted (answer "Yes" if the form requires a value).
- **Can users request that data be deleted?** No data is stored; settings can be cleared by uninstalling the app.

## 6. Store listing

*Grow users → Store presence → Main store listing* is filled by `publishReleaseListing` after step 7. To fill it by hand instead, copy `app/src/main/play/listings/de-DE/*` and add English (United States) as a translation with `en-US/*`.

*Store settings* (once, by hand):

- App category: Health & Fitness
- Contact email: required by Google; it is shown publicly on the store page
- Website: `https://kvn-stgl.github.io/rapport/`

## 7. CI upload with a service account

1. In the [Google Cloud console](https://console.cloud.google.com/), create a project (or use one), enable the **Google Play Android Developer API**, create a service account and a JSON key for it.
2. In the Play Console, *Users and permissions → Invite new users*: the service account's email, with access to the Rapport app only and the permissions *Release apps to testing tracks* and *Manage store presence*. Leave production releases out.
3. In GitHub, *Settings → Environments → New environment* `google-play`; restrict deployment to tags `v*`; add the secret `ANDROID_PUBLISHER_CREDENTIALS` with the contents of the JSON key. Then delete the key file.
4. From now on, each tag `vX.Y.Z` uploads the bundle to the internal track and updates the listing.

Before each tag, describe the release in `app/src/main/play/release-notes/{de-DE,en-US}/default.txt` (at most 500 characters). The release workflow stops when these files are unchanged since the previous tag.

## 8. Closed test and production

Personal developer accounts created after November 13, 2023 must run a **closed test with at least 12 testers who stay opted in for 14 days in a row** before they may apply for production access.

1. *Testing → Closed testing → Create track* (or use "Alpha"), promote the internal release to it, choose countries, add testers by email list or Google Group.
2. Share the opt-in link; the testers install the app from Play and keep it installed.
3. After 14 days, *Dashboard → Apply for production* and answer the questions about the test.
4. After approval: promote the release to production, ideally as a staged rollout.

Reviews of apps with Health Connect permissions take longer than usual; plan for several days.
