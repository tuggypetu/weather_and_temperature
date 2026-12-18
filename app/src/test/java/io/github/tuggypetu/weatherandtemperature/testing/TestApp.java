package io.github.tuggypetu.weatherandtemperature.testing;

import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;

import androidx.preference.PreferenceManager;
import androidx.test.core.app.ApplicationProvider;

import io.github.tuggypetu.weatherandtemperature.AppContainer;
import io.github.tuggypetu.weatherandtemperature.WeatherApp;
import io.github.tuggypetu.weatherandtemperature.settings.AppSettings;
import io.github.tuggypetu.weatherandtemperature.settings.WindSpeedUnit;

/** Helpers for Robolectric tests that run the real app with fake data sources. */
public final class TestApp {

    private TestApp() {
    }

    public static WeatherApp app() {
        return ApplicationProvider.getApplicationContext();
    }

    /** Replaces the network, location and threads before any screen is created. */
    public static AppContainer install(FakeWeatherRepository repository, FakeLocationProvider location) {
        AppContainer container = app().getContainer();
        container.setWeatherRepository(repository);
        container.setLocationProvider(location);
        container.setBackgroundExecutor(Runnable::run);
        return container;
    }

    public static AppSettings settings() {
        return app().getContainer().getSettings();
    }

    public static void useMetricUnits() {
        PreferenceManager.getDefaultSharedPreferences(app()).edit()
                .putString(AppSettings.KEY_TEMPERATURE_UNIT, AppSettings.TEMPERATURE_CELSIUS)
                .putString(AppSettings.KEY_WIND_UNIT, WindSpeedUnit.KILOMETRES_PER_HOUR.getPreferenceValue())
                .commit();
    }

    public static void useImperialUnits() {
        PreferenceManager.getDefaultSharedPreferences(app()).edit()
                .putString(AppSettings.KEY_TEMPERATURE_UNIT, AppSettings.TEMPERATURE_FAHRENHEIT)
                .putString(AppSettings.KEY_WIND_UNIT, WindSpeedUnit.MILES_PER_HOUR.getPreferenceValue())
                .commit();
    }

    /** Runs everything posted to the main thread, e.g. LiveData updates. */
    public static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }
}
