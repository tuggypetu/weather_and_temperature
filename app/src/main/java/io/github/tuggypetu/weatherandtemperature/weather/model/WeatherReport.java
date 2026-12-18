package io.github.tuggypetu.weatherandtemperature.weather.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;

/** Everything the weather screen shows for one place. */
public final class WeatherReport {

    @NonNull
    public final Place place;
    /** Offset of the place's local time from UTC, in seconds. */
    public final int timezoneOffset;
    @NonNull
    public final CurrentConditions current;
    /** The next forecast steps (3 hours apart). Empty when the forecast is unavailable. */
    @NonNull
    public final List<ForecastEntry> hourly;
    /** One entry per day, starting today (or tomorrow late in the evening). */
    @NonNull
    public final List<DailyForecast> daily;
    /** Whether the forecast part could be loaded. */
    public final boolean forecastAvailable;
    /** When the data was downloaded, in milliseconds since the epoch. */
    public final long fetchedAt;

    public WeatherReport(@NonNull Place place, int timezoneOffset, @NonNull CurrentConditions current,
                         @NonNull List<ForecastEntry> hourly, @NonNull List<DailyForecast> daily,
                         boolean forecastAvailable, long fetchedAt) {
        this.place = place;
        this.timezoneOffset = timezoneOffset;
        this.current = current;
        this.hourly = Collections.unmodifiableList(hourly);
        this.daily = Collections.unmodifiableList(daily);
        this.forecastAvailable = forecastAvailable;
        this.fetchedAt = fetchedAt;
    }

    /** Today's forecast, if the first daily entry is for the place's current local day. */
    @Nullable
    public DailyForecast today() {
        if (daily.isEmpty()) {
            return null;
        }
        long today = Math.floorDiv(current.time + timezoneOffset, 86_400L);
        DailyForecast first = daily.get(0);
        return first.epochDay == today ? first : null;
    }
}
