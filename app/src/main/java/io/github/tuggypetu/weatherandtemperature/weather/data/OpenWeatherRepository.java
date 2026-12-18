package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import java.util.Collections;
import java.util.List;
import java.util.function.LongSupplier;

import io.github.tuggypetu.weatherandtemperature.weather.model.DailyForecast;
import io.github.tuggypetu.weatherandtemperature.weather.model.ForecastEntry;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

/** Loads weather from OpenWeather and keeps the last result in a {@link WeatherCache}. */
public final class OpenWeatherRepository implements WeatherRepository {

    static final int HOURLY_STEPS = 8;   // 24 hours
    static final int DAILY_DAYS = 5;

    private final OpenWeatherApi api;
    @Nullable
    private final WeatherCache cache;
    private final LongSupplier clock;

    public OpenWeatherRepository(@NonNull OpenWeatherApi api, @Nullable WeatherCache cache,
                                 @NonNull LongSupplier clock) {
        this.api = api;
        this.cache = cache;
        this.clock = clock;
    }

    @NonNull
    @Override
    public WeatherReport fetch(@NonNull LocationQuery query) throws WeatherException {
        String currentJson;
        if (query.hasCoordinates()) {
            currentJson = api.fetchCurrentByCoordinates(query.latitude, query.longitude);
        } else {
            String city = query.cityName == null ? "" : query.cityName;
            if (city.isEmpty()) {
                throw new WeatherException(WeatherException.Reason.NOT_FOUND);
            }
            currentJson = api.fetchCurrentByCity(city);
        }
        OpenWeatherParser.CurrentWeather current = OpenWeatherParser.parseCurrent(currentJson);

        String forecastJson = null;
        try {
            forecastJson = api.fetchForecastByCoordinates(current.place.latitude, current.place.longitude);
        } catch (WeatherException e) {
            // The forecast is optional: still show the current conditions.
        }

        long now = clock.getAsLong();
        WeatherReport report = buildReport(currentJson, forecastJson, query.place, now, now);
        if (cache != null) {
            cache.save(new WeatherCache.Entry(currentJson, forecastJson, now, query.place));
        }
        return report;
    }

    @Nullable
    @Override
    public WeatherReport loadCached() {
        if (cache == null) {
            return null;
        }
        WeatherCache.Entry entry = cache.load();
        if (entry == null) {
            return null;
        }
        try {
            return buildReport(entry.currentJson, entry.forecastJson, entry.place, entry.fetchedAt,
                    clock.getAsLong());
        } catch (WeatherException e) {
            return null;
        }
    }

    @Override
    public void clearCache() {
        if (cache != null) {
            cache.clear();
        }
    }

    @VisibleForTesting
    static WeatherReport buildReport(@NonNull String currentJson, @Nullable String forecastJson,
                                     @Nullable Place placeOverride, long fetchedAtMillis, long nowMillis)
            throws WeatherException {
        OpenWeatherParser.CurrentWeather current = OpenWeatherParser.parseCurrent(currentJson);
        List<ForecastEntry> forecast = Collections.emptyList();
        boolean forecastAvailable = false;
        if (forecastJson != null) {
            try {
                forecast = OpenWeatherParser.parseForecast(forecastJson);
                forecastAvailable = true;
            } catch (WeatherException e) {
                // Show what we have.
            }
        }
        long nowSeconds = nowMillis / 1000L;
        List<ForecastEntry> hourly = ForecastAggregator.upcoming(forecast, nowSeconds, HOURLY_STEPS);
        List<DailyForecast> daily = ForecastAggregator.daily(forecast, current.conditions,
                current.timezoneOffset, nowSeconds, DAILY_DAYS);

        Place place = current.place;
        if (placeOverride != null && placeOverride.hasName()) {
            place = new Place(placeOverride.name, placeOverride.countryCode, place.latitude, place.longitude);
        }
        return new WeatherReport(place, current.timezoneOffset, current.conditions, hourly, daily,
                forecastAvailable, fetchedAtMillis);
    }
}
