package io.github.tuggypetu.weatherandtemperature.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import io.github.tuggypetu.weatherandtemperature.converter.TemperatureUnit;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;

/** Typed access to the user's settings and the small amount of history the app keeps. */
public final class AppSettings {

    public static final String KEY_TEMPERATURE_UNIT = "temperature_unit";
    public static final String KEY_WIND_UNIT = "wind_unit";
    public static final String KEY_THEME = "theme";
    static final String KEY_LAST_PLACE = "last_place";
    static final String KEY_RECENT_PLACES = "recent_places";

    public static final String TEMPERATURE_CELSIUS = "celsius";
    public static final String TEMPERATURE_FAHRENHEIT = "fahrenheit";
    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    static final int MAX_RECENT_PLACES = 5;

    /** Countries (and territories) that use degrees Fahrenheit day to day. */
    private static final Set<String> FAHRENHEIT_COUNTRIES = new HashSet<>(Arrays.asList(
            "US", "AS", "GU", "MP", "PR", "UM", "VI", "BS", "BZ", "KY", "LR", "PW", "FM", "MH"));
    /** Countries that use miles per hour for wind speed. */
    private static final Set<String> MPH_COUNTRIES = new HashSet<>(Arrays.asList(
            "US", "AS", "GU", "MP", "PR", "UM", "VI", "GB", "LR", "MM"));

    /** File of the search history. It is kept out of backups (see res/xml/backup_rules.xml). */
    static final String HISTORY_FILE = "history";

    private final SharedPreferences preferences;
    private final SharedPreferences history;

    public AppSettings(@NonNull Context context) {
        this(PreferenceManager.getDefaultSharedPreferences(context),
                context.getSharedPreferences(HISTORY_FILE, Context.MODE_PRIVATE));
    }

    @VisibleForTesting
    AppSettings(@NonNull SharedPreferences preferences, @NonNull SharedPreferences history) {
        this.preferences = preferences;
        this.history = history;
    }

    /** On first launch, picks units that match the user's region. */
    public void ensureDefaults(@NonNull Locale locale) {
        SharedPreferences.Editor editor = preferences.edit();
        String country = locale.getCountry().toUpperCase(Locale.ROOT);
        if (!preferences.contains(KEY_TEMPERATURE_UNIT)) {
            editor.putString(KEY_TEMPERATURE_UNIT,
                    FAHRENHEIT_COUNTRIES.contains(country) ? TEMPERATURE_FAHRENHEIT : TEMPERATURE_CELSIUS);
        }
        if (!preferences.contains(KEY_WIND_UNIT)) {
            editor.putString(KEY_WIND_UNIT, (MPH_COUNTRIES.contains(country)
                    ? WindSpeedUnit.MILES_PER_HOUR : WindSpeedUnit.KILOMETRES_PER_HOUR).getPreferenceValue());
        }
        if (!preferences.contains(KEY_THEME)) {
            editor.putString(KEY_THEME, THEME_SYSTEM);
        }
        editor.apply();
    }

    @NonNull
    public TemperatureUnit getTemperatureUnit() {
        return TEMPERATURE_FAHRENHEIT.equals(preferences.getString(KEY_TEMPERATURE_UNIT, TEMPERATURE_CELSIUS))
                ? TemperatureUnit.FAHRENHEIT : TemperatureUnit.CELSIUS;
    }

    @NonNull
    public WindSpeedUnit getWindSpeedUnit() {
        return WindSpeedUnit.fromPreference(preferences.getString(KEY_WIND_UNIT, null));
    }

    @NonNull
    public String getTheme() {
        String theme = preferences.getString(KEY_THEME, THEME_SYSTEM);
        return theme == null ? THEME_SYSTEM : theme;
    }

    /** Applies the theme setting (light, dark or follow the system) to the whole app. */
    public void applyTheme() {
        applyTheme(getTheme());
    }

    public static void applyTheme(@Nullable String theme) {
        int mode;
        if (THEME_LIGHT.equals(theme)) {
            mode = AppCompatDelegate.MODE_NIGHT_NO;
        } else if (THEME_DARK.equals(theme)) {
            mode = AppCompatDelegate.MODE_NIGHT_YES;
        } else {
            mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode);
        }
    }

    /** The place shown last, which is reloaded when the app starts. */
    @Nullable
    public Place getLastPlace() {
        String json = history.getString(KEY_LAST_PLACE, null);
        if (json == null) {
            return null;
        }
        try {
            return Place.fromJson(new org.json.JSONObject(json));
        } catch (JSONException e) {
            return null;
        }
    }

    public void setLastPlace(@NonNull Place place) {
        try {
            history.edit().putString(KEY_LAST_PLACE, place.toJson().toString()).apply();
        } catch (JSONException e) {
            // Not fatal: the place just won't be restored on the next launch.
        }
    }

    /** Recently searched places, most recent first. */
    @NonNull
    public List<Place> getRecentPlaces() {
        String json = history.getString(KEY_RECENT_PLACES, null);
        if (json == null) {
            return Collections.emptyList();
        }
        List<Place> places = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                places.add(Place.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException e) {
            return Collections.emptyList();
        }
        return places;
    }

    /** Moves the place to the front of the recent searches, keeping at most five. */
    public synchronized void addRecentPlace(@NonNull Place place) {
        if (!place.hasName()) {
            return;
        }
        List<Place> places = new ArrayList<>(getRecentPlaces());
        for (int i = places.size() - 1; i >= 0; i--) {
            if (places.get(i).isSameAs(place)) {
                places.remove(i);
            }
        }
        places.add(0, place);
        while (places.size() > MAX_RECENT_PLACES) {
            places.remove(places.size() - 1);
        }
        saveRecentPlaces(places);
    }

    public synchronized void removeRecentPlace(@NonNull Place place) {
        List<Place> places = new ArrayList<>(getRecentPlaces());
        for (int i = places.size() - 1; i >= 0; i--) {
            if (places.get(i).isSameAs(place)) {
                places.remove(i);
            }
        }
        saveRecentPlaces(places);
    }

    /** Deletes the recent searches and the last viewed place. */
    public void clearHistory() {
        history.edit().remove(KEY_RECENT_PLACES).remove(KEY_LAST_PLACE).apply();
    }

    private void saveRecentPlaces(@NonNull List<Place> places) {
        JSONArray array = new JSONArray();
        try {
            for (Place place : places) {
                array.put(place.toJson());
            }
        } catch (JSONException e) {
            return;
        }
        history.edit().putString(KEY_RECENT_PLACES, array.toString()).apply();
    }
}
