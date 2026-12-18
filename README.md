# Weather & Temperature

An Android app that shows the weather for any city in the world and converts temperatures
between Celsius, Fahrenheit and Kelvin. No account, no ads and no tracking.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_weather.png" width="200" alt="Current weather">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_forecast.png" width="200" alt="5-day forecast and details">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_dark.png" width="200" alt="Dark theme">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_converter.png" width="200" alt="Temperature converter">
</p>

## Features

- **Weather for any place**: search for a city or use your approximate location. Current
  conditions, a 24-hour forecast, a 5-day forecast with the chance of precipitation, and details
  (humidity, dew point, wind and gusts, pressure, visibility, cloud cover, sunrise and sunset), all
  in the local time of the place.
- **Temperature converter**: Celsius, Fahrenheit and Kelvin as you type, with reference values
  and the formulas.
- **Settings**: °C or °F; km/h, m/s, mph or knots (defaults follow your region); light, dark or
  system theme; clear search history.
- **Private**: location is only read when you ask, rounded to about 1 km, never in the
  background. Search history stays on the device and is excluded from backups. See the
  [privacy policy](docs/privacy-policy.md).
- Works offline with the last report, edge-to-edge on Android 15+, TalkBack labels, Android 8.0+.

## Building

Requirements: JDK 17 or newer (21 recommended) and the Android SDK with API 36
(Android Studio installs both).

1. Get a free API key from [OpenWeather](https://home.openweathermap.org/api_keys). A new key
   can take a while to become active.
2. Add it to `local.properties` in the project root (this file is never committed):

   ```properties
   OPENWEATHER_API_KEY=your_key_here
   ```

   Alternatively set the `OPENWEATHER_API_KEY` environment variable, or pass
   `-POPENWEATHER_API_KEY=...` to Gradle. Debug builds work without a key (the app then explains
   that the key is missing); release builds refuse to build without one.
3. Build and install a debug version (its package name ends in `.debug`, so it can sit next to
   the store version):

   ```bash
   ./gradlew installDebug
   ```

## Tests

```bash
./gradlew testDebugUnitTest lintDebug
```

The unit tests cover the conversions, the OpenWeather client and parser, the forecast summaries,
formatting and settings; Robolectric tests run the real screens with fake data. On a device or
emulator:

```bash
./gradlew connectedDebugAndroidTest
```

## Store screenshots

The Play Store screenshots are rendered from the real screens with sample data:

```bash
./gradlew testDebugUnitTest -PplayScreenshots --tests '*PlayStoreScreenshots*'
```

They are written to `app/screenshots/`. Copy them to
`fastlane/metadata/android/en-US/images/phoneScreenshots/` after checking them.

## Releasing on Google Play

See **[docs/PUBLISHING.md](docs/PUBLISHING.md)** for the full checklist: upload key, signed
App Bundle, store listing (texts and images are in `fastlane/metadata/android/en-US/`), privacy
policy, Data safety answers and testing tracks.

```bash
./gradlew bundleRelease
```

## Important: replace the old API key

An earlier version of this app had an OpenWeather API key written in its source code. That key
is still visible in the public Git history, so treat it as leaked: delete it in your
[OpenWeather account](https://home.openweathermap.org/api_keys) and use a new key, kept only in
`local.properties` or a CI secret as described above.

## Credits

Weather data provided by [OpenWeather](https://openweathermap.org/)
([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)). UI icons are based on
[Material Design icons](https://fonts.google.com/icons) (Apache License 2.0).
