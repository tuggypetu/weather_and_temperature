package io.github.tuggypetu.weatherandtemperature.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import io.github.tuggypetu.weatherandtemperature.weather.data.LocationQuery;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherException;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherRepository;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

/** Returns a fixed report (or error) and records the queries it was asked for. */
public final class FakeWeatherRepository implements WeatherRepository {

    public final List<LocationQuery> queries = new ArrayList<>();
    @Nullable
    public WeatherReport report;
    @Nullable
    public WeatherException.Reason error;
    @Nullable
    public WeatherReport cached;
    public int clearCacheCalls;

    public FakeWeatherRepository(@Nullable WeatherReport report) {
        this.report = report;
    }

    @NonNull
    @Override
    public synchronized WeatherReport fetch(@NonNull LocationQuery query) throws WeatherException {
        queries.add(query);
        if (error != null) {
            throw new WeatherException(error);
        }
        if (report == null) {
            throw new WeatherException(WeatherException.Reason.NOT_FOUND);
        }
        return report;
    }

    @Nullable
    @Override
    public synchronized WeatherReport loadCached() {
        return cached;
    }

    @Override
    public synchronized void clearCache() {
        clearCacheCalls++;
        cached = null;
    }
}
