package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.tuggypetu.weatherandtemperature.weather.model.CurrentConditions;
import io.github.tuggypetu.weatherandtemperature.weather.model.ForecastEntry;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition;

/** Parses OpenWeather JSON responses (requested with {@code units=metric}). */
public final class OpenWeatherParser {

    private OpenWeatherParser() {
    }

    /** Result of parsing the current weather endpoint. */
    public static final class CurrentWeather {
        @NonNull
        public final Place place;
        public final int timezoneOffset;
        @NonNull
        public final CurrentConditions conditions;

        CurrentWeather(@NonNull Place place, int timezoneOffset, @NonNull CurrentConditions conditions) {
            this.place = place;
            this.timezoneOffset = timezoneOffset;
            this.conditions = conditions;
        }
    }

    @NonNull
    public static CurrentWeather parseCurrent(@NonNull String json) throws WeatherException {
        try {
            JSONObject root = new JSONObject(json);
            JSONObject coord = root.getJSONObject("coord");
            JSONObject sys = root.optJSONObject("sys");
            Place place = new Place(root.optString("name", ""),
                    sys == null ? null : sys.optString("country", ""),
                    coord.getDouble("lat"), coord.getDouble("lon"));

            JSONObject main = root.getJSONObject("main");
            double temperature = main.getDouble("temp");
            JSONObject wind = root.optJSONObject("wind");
            JSONObject clouds = root.optJSONObject("clouds");
            JSONObject weather = root.getJSONArray("weather").getJSONObject(0);
            String icon = weather.optString("icon", "");

            CurrentConditions conditions = new CurrentConditions(
                    root.optLong("dt", 0),
                    temperature,
                    main.optDouble("feels_like", temperature),
                    main.optInt("humidity", 0),
                    main.optInt("pressure", 0),
                    wind == null ? 0 : wind.optDouble("speed", 0),
                    optInt(wind, "deg"),
                    optDouble(wind, "gust"),
                    clouds == null ? 0 : clouds.optInt("all", 0),
                    optInt(root, "visibility"),
                    sys == null ? 0 : sys.optLong("sunrise", 0),
                    sys == null ? 0 : sys.optLong("sunset", 0),
                    WeatherCondition.fromOpenWeatherId(weather.getInt("id")),
                    icon.endsWith("n"),
                    weather.optString("description", ""));
            return new CurrentWeather(place, root.optInt("timezone", 0), conditions);
        } catch (JSONException e) {
            throw new WeatherException(WeatherException.Reason.INVALID_RESPONSE, e.getMessage(), e);
        }
    }

    /** Parses the 5 day / 3 hour forecast. Entries are returned in chronological order. */
    @NonNull
    public static List<ForecastEntry> parseForecast(@NonNull String json) throws WeatherException {
        try {
            JSONArray list = new JSONObject(json).getJSONArray("list");
            List<ForecastEntry> entries = new ArrayList<>(list.length());
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.getJSONObject(i);
                JSONObject main = item.getJSONObject("main");
                JSONObject weather = item.getJSONArray("weather").getJSONObject(0);
                JSONObject sys = item.optJSONObject("sys");
                double temperature = main.getDouble("temp");
                boolean night = sys != null && sys.has("pod")
                        ? "n".equals(sys.optString("pod"))
                        : weather.optString("icon", "").endsWith("n");
                entries.add(new ForecastEntry(
                        item.getLong("dt"),
                        temperature,
                        main.optDouble("temp_min", temperature),
                        main.optDouble("temp_max", temperature),
                        WeatherCondition.fromOpenWeatherId(weather.getInt("id")),
                        night,
                        clamp(item.optDouble("pop", 0))));
            }
            Collections.sort(entries, (a, b) -> Long.compare(a.time, b.time));
            return entries;
        } catch (JSONException e) {
            throw new WeatherException(WeatherException.Reason.INVALID_RESPONSE, e.getMessage(), e);
        }
    }

    @Nullable
    private static Integer optInt(@Nullable JSONObject object, @NonNull String key) {
        if (object == null || !object.has(key) || object.isNull(key)) {
            return null;
        }
        try {
            return object.getInt(key);
        } catch (JSONException e) {
            return null;
        }
    }

    @Nullable
    private static Double optDouble(@Nullable JSONObject object, @NonNull String key) {
        if (object == null || !object.has(key) || object.isNull(key)) {
            return null;
        }
        double value = object.optDouble(key);
        return Double.isNaN(value) ? null : value;
    }

    private static double clamp(double probability) {
        if (Double.isNaN(probability)) {
            return 0;
        }
        return Math.max(0, Math.min(1, probability));
    }
}
