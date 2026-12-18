package io.github.tuggypetu.weatherandtemperature.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Locale;

import io.github.tuggypetu.weatherandtemperature.converter.TemperatureUnit;
import io.github.tuggypetu.weatherandtemperature.testing.SampleWeather;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;

@RunWith(AndroidJUnit4.class)
public class AppSettingsTest {

    private SharedPreferences preferences;
    private SharedPreferences history;
    private AppSettings settings;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        preferences = context.getSharedPreferences("app_settings_test", Context.MODE_PRIVATE);
        history = context.getSharedPreferences("app_settings_test_history", Context.MODE_PRIVATE);
        preferences.edit().clear().commit();
        history.edit().clear().commit();
        settings = new AppSettings(preferences, history);
    }

    @Test
    public void usesFahrenheitAndMilesPerHourInTheUnitedStates() {
        settings.ensureDefaults(Locale.US);
        assertEquals(TemperatureUnit.FAHRENHEIT, settings.getTemperatureUnit());
        assertEquals(WindSpeedUnit.MILES_PER_HOUR, settings.getWindSpeedUnit());
        assertEquals(AppSettings.THEME_SYSTEM, settings.getTheme());
    }

    @Test
    public void usesCelsiusAndMilesPerHourInTheUnitedKingdom() {
        settings.ensureDefaults(Locale.UK);
        assertEquals(TemperatureUnit.CELSIUS, settings.getTemperatureUnit());
        assertEquals(WindSpeedUnit.MILES_PER_HOUR, settings.getWindSpeedUnit());
    }

    @Test
    public void usesMetricUnitsElsewhere() {
        settings.ensureDefaults(Locale.GERMANY);
        assertEquals(TemperatureUnit.CELSIUS, settings.getTemperatureUnit());
        assertEquals(WindSpeedUnit.KILOMETRES_PER_HOUR, settings.getWindSpeedUnit());
    }

    @Test
    public void usesMetricUnitsWhenTheRegionIsUnknown() {
        settings.ensureDefaults(Locale.ENGLISH);
        assertEquals(TemperatureUnit.CELSIUS, settings.getTemperatureUnit());
        assertEquals(WindSpeedUnit.KILOMETRES_PER_HOUR, settings.getWindSpeedUnit());
    }

    @Test
    public void neverOverridesTheUsersChoices() {
        preferences.edit()
                .putString(AppSettings.KEY_TEMPERATURE_UNIT, AppSettings.TEMPERATURE_CELSIUS)
                .putString(AppSettings.KEY_WIND_UNIT, WindSpeedUnit.KNOTS.getPreferenceValue())
                .putString(AppSettings.KEY_THEME, AppSettings.THEME_DARK)
                .commit();

        settings.ensureDefaults(Locale.US);

        assertEquals(TemperatureUnit.CELSIUS, settings.getTemperatureUnit());
        assertEquals(WindSpeedUnit.KNOTS, settings.getWindSpeedUnit());
        assertEquals(AppSettings.THEME_DARK, settings.getTheme());
    }

    @Test
    public void remembersTheLastPlace() {
        assertNull(settings.getLastPlace());
        settings.setLastPlace(SampleWeather.LISBON);
        assertEquals(SampleWeather.LISBON, settings.getLastPlace());
    }

    @Test
    public void recentPlacesAreMostRecentFirstWithoutDuplicates() {
        settings.addRecentPlace(SampleWeather.LISBON);
        settings.addRecentPlace(SampleWeather.TOKYO);
        settings.addRecentPlace(new Place("lisbon", "pt", 38.72, -9.13));

        assertEquals(2, settings.getRecentPlaces().size());
        assertEquals("lisbon", settings.getRecentPlaces().get(0).name);
        assertEquals(SampleWeather.TOKYO, settings.getRecentPlaces().get(1));
    }

    @Test
    public void keepsAtMostFiveRecentPlaces() {
        for (String name : Arrays.asList("A", "B", "C", "D", "E", "F")) {
            settings.addRecentPlace(new Place(name, null, 0, 0));
        }
        assertEquals(AppSettings.MAX_RECENT_PLACES, settings.getRecentPlaces().size());
        assertEquals("F", settings.getRecentPlaces().get(0).name);
        assertEquals("B", settings.getRecentPlaces().get(4).name);
    }

    @Test
    public void ignoresUnnamedPlaces() {
        settings.addRecentPlace(new Place("", null, 1, 2));
        assertTrue(settings.getRecentPlaces().isEmpty());
    }

    @Test
    public void removesRecentPlaces() {
        settings.addRecentPlace(SampleWeather.LISBON);
        settings.addRecentPlace(SampleWeather.TOKYO);

        settings.removeRecentPlace(SampleWeather.LISBON);

        assertEquals(Arrays.asList(SampleWeather.TOKYO), settings.getRecentPlaces());
    }

    @Test
    public void clearingTheHistoryKeepsTheUnits() {
        settings.ensureDefaults(Locale.US);
        settings.setLastPlace(SampleWeather.LISBON);
        settings.addRecentPlace(SampleWeather.LISBON);

        settings.clearHistory();

        assertNull(settings.getLastPlace());
        assertTrue(settings.getRecentPlaces().isEmpty());
        assertEquals(TemperatureUnit.FAHRENHEIT, settings.getTemperatureUnit());
    }

    @Test
    public void historyIsKeptApartFromTheSettings() {
        settings.ensureDefaults(Locale.US);
        settings.setLastPlace(SampleWeather.LISBON);
        settings.addRecentPlace(SampleWeather.LISBON);

        // Only the settings file is backed up, so it must not contain any places.
        assertFalse(preferences.contains(AppSettings.KEY_LAST_PLACE));
        assertFalse(preferences.contains(AppSettings.KEY_RECENT_PLACES));
        assertTrue(history.contains(AppSettings.KEY_LAST_PLACE));
        assertTrue(history.contains(AppSettings.KEY_RECENT_PLACES));
    }

    @Test
    public void survivesCorruptHistory() {
        history.edit()
                .putString(AppSettings.KEY_RECENT_PLACES, "[{\"name\":")
                .putString(AppSettings.KEY_LAST_PLACE, "not json")
                .commit();
        assertTrue(settings.getRecentPlaces().isEmpty());
        assertNull(settings.getLastPlace());
    }
}
