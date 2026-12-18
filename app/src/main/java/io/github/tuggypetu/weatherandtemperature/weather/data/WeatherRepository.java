package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

/** Source of weather reports. Implementations block, so call them off the main thread. */
public interface WeatherRepository {

    /** Downloads a fresh report and remembers it as the last report. */
    @WorkerThread
    @NonNull
    WeatherReport fetch(@NonNull LocationQuery query) throws WeatherException;

    /** The last downloaded report, or null if there is none. */
    @WorkerThread
    @Nullable
    WeatherReport loadCached();

    /** Forgets the last downloaded report. */
    @WorkerThread
    void clearCache();
}
