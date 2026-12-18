# Publishing Weather & Temperature on Google Play

A checklist for the first release and for updates. Everything the store listing needs is in
this repository:

| What | Where |
|---|---|
| App name, short and full description | `fastlane/metadata/android/en-US/*.txt` |
| Release notes | `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` |
| App icon (512 × 512) | `fastlane/metadata/android/en-US/images/icon.png` |
| Feature graphic (1024 × 500) | `fastlane/metadata/android/en-US/images/featureGraphic.png` |
| Phone screenshots (1080 × 1920) | `fastlane/metadata/android/en-US/images/phoneScreenshots/` |
| Privacy policy | `docs/privacy-policy.md`, published with GitHub Pages |

The app's package name is `io.github.tuggypetu.weatherandtemperature`. **It can never change
after the first upload**, so make sure you are happy with it before you upload anything.

## 1. Accounts and keys

1. Create a [Google Play Console](https://play.google.com/console) developer account and complete
   identity verification.
2. Replace the leaked OpenWeather key: an old key is visible in this repository's Git history.
   Delete it at [home.openweathermap.org/api_keys](https://home.openweathermap.org/api_keys),
   create a new key and put it in `local.properties`:

   ```properties
   OPENWEATHER_API_KEY=your_new_key
   ```

   Keys shipped inside an app can be extracted, so keep an eye on your usage in the OpenWeather
   dashboard. If the app becomes popular, consider a paid plan or a small proxy server that holds
   the key.

## 2. Create an upload key

Google Play signs the app for users (Play App Signing). You sign uploads with your own *upload
key*. Create it once, outside the repository, and back it up somewhere safe:

```bash
keytool -genkeypair -v -keystore ~/keys/weather-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Then create `keystore.properties` in the project root (it is ignored by Git):

```bash
cp keystore.properties.example keystore.properties
```

and fill it in, with `storeFile` pointing at the keystore (absolute, or relative to the project
root):

```properties
storeFile=/home/you/keys/weather-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

If you ever lose the upload key, you can ask Google to reset it from the Play Console; users are
not affected.

## 3. Build the App Bundle

```bash
./gradlew clean testDebugUnitTest lintRelease bundleRelease
```

The signed bundle is `app/build/outputs/bundle/release/app-release.aab`. Check that it is signed
with your upload key:

```bash
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
```

The build is minified with R8; the mapping file that turns crash stack traces back into readable
code is included in the bundle, so the Play Console picks it up automatically.

## 4. Publish the privacy policy

Google Play requires a privacy policy URL. Once this branch is merged into `master`, turn on
GitHub Pages: repository **Settings → Pages → Build and deployment → Deploy from a branch →
`master` / `docs`**. The policy is then at:

`https://tuggypetu.github.io/weather_and_temperature/privacy-policy/`

Open the URL once to check that it works. The same text is shown in the app under
**Settings → Privacy policy**; keep both in sync when you change it.

## 5. Create the app in the Play Console

**Create app** → name *Weather & Temperature*, default language *English (United States)*,
*App*, *Free*, then accept the declarations.

### Store listing (Grow → Store presence → Main store listing)

- App name, short description, full description: copy from `fastlane/metadata/android/en-US/`.
- App icon, feature graphic, phone screenshots: upload the images listed above.
- Category: **Weather**. Add a contact email address (required; it is shown publicly).

### App content (Policy → App content)

| Section | Answer |
|---|---|
| Privacy policy | The GitHub Pages URL from step 4 |
| App access | All functionality is available without special access |
| Ads | No, the app does not contain ads |
| Content rating | Fill in the IARC questionnaire: category *All other app types*; answer *No* to every question about violence, sexual content, language, controlled substances, gambling and user interaction. Note that the app does not share the user's location with other users. |
| Target audience | 13 and over (the app is not designed for children) |
| News app | No |
| Advertising ID | No, the app does not use an advertising ID |
| Health, financial features, government app | No |

### Data safety

The app sends data off the device only to get the weather (OpenWeather receives it over HTTPS).
Nothing reaches the developer. Suggested answers:

- **Does your app collect or share any of the required user data types?** Yes.
- **Is all of the user data collected by your app encrypted in transit?** Yes.
- **Do you provide a way for users to request that their data be deleted?** The app has no
  accounts and stores nothing off the device; searches and the last place can be deleted in the
  app (*Settings → Clear search history*).
- Data types:

| Data type | Collected | Shared | Processed ephemerally | Required or optional | Purpose |
|---|---|---|---|---|---|
| Location → Approximate location | Yes | No | Yes | Optional (users can search for a city instead) | App functionality |
| App activity → In-app search history | Yes | No | Yes | Required to look up a city | App functionality |

Sending data to a service provider that processes it for the app (here, the weather service)
counts as *collected*, not *shared*. Review the answers against Google's current
[Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)
before you submit.

## 6. Test, then release

1. **Internal testing**: create a release, upload `app-release.aab`, add yourself as a tester
   and install the app from the Play Store link. Try a city search, "Use my location", the
   converter and the dark theme.
2. **Closed testing**: personal developer accounts created after 13 November 2023 must run a
   closed test with **at least 12 testers who stay opted in for 14 days in a row** before they can
   apply for production access
   ([details](https://support.google.com/googleplay/android-developer/answer/14151465)).
3. **Production**: apply for production access from the dashboard, then create a production
   release with the same bundle and the release notes from `changelogs/1.txt`. A staged rollout
   (for example 20 %) is a good idea for the first release.

## Updating the app

1. Increase `versionCode` (by 1) and `versionName` in `app/build.gradle`.
2. Add release notes as `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`
   (500 characters at most).
3. Build with `./gradlew bundleRelease` and upload the bundle to a new release.

Google Play requires updates to target a recent Android version
([target API level requirements](https://developer.android.com/google/play/requirements/target-sdk)).
This version targets API 36; check that page once a year and raise `targetSdk` and `compileSdk`
when needed.

## Building releases on GitHub Actions (optional)

`.github/workflows/android.yml` runs lint and the tests on pull requests and on pushes to
`master`. On pushes to `master`, and when you start it by hand (**Actions → Android → Run
workflow**), it also builds a signed bundle when these repository secrets exist
(**Settings → Secrets and variables → Actions**):

| Secret | Value |
|---|---|
| `OPENWEATHER_API_KEY` | Your OpenWeather key |
| `SIGNING_KEYSTORE_BASE64` | The upload keystore, base64-encoded (`base64 -w0 weather-upload.jks`) |
| `SIGNING_STORE_PASSWORD` | Keystore password |
| `SIGNING_KEY_ALIAS` | `upload` |
| `SIGNING_KEY_PASSWORD` | Key password |

The bundle is attached to the workflow run as an artifact, ready to upload to the Play Console.
