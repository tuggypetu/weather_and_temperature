package io.github.tuggypetu.weatherandtemperature;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import java.io.File;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import io.github.tuggypetu.weatherandtemperature.settings.AppSettings;
import io.github.tuggypetu.weatherandtemperature.weather.data.OpenWeatherApi;
import io.github.tuggypetu.weatherandtemperature.weather.data.OpenWeatherRepository;
import io.github.tuggypetu.weatherandtemperature.weather.data.UrlConnectionHttpClient;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherCache;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherRepository;
import io.github.tuggypetu.weatherandtemperature.weather.location.AndroidLocationProvider;
import io.github.tuggypetu.weatherandtemperature.weather.location.LocationProvider;

/** Creates and holds the app-wide objects. Tests can replace them before the UI starts. */
public class AppContainer {

    private final Context context;
    private AppSettings settings;
    private WeatherRepository weatherRepository;
    private LocationProvider locationProvider;
    private Executor backgroundExecutor;

    public AppContainer(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    public synchronized AppSettings getSettings() {
        if (settings == null) {
            settings = new AppSettings(context);
        }
        return settings;
    }

    @NonNull
    public synchronized WeatherRepository getWeatherRepository() {
        if (weatherRepository == null) {
            OpenWeatherApi api = new OpenWeatherApi(new UrlConnectionHttpClient(), BuildConfig.OPENWEATHER_API_KEY);
            WeatherCache cache = new WeatherCache(new File(context.getCacheDir(), "last_weather.json"));
            weatherRepository = new OpenWeatherRepository(api, cache, System::currentTimeMillis);
        }
        return weatherRepository;
    }

    @NonNull
    public synchronized LocationProvider getLocationProvider() {
        if (locationProvider == null) {
            locationProvider = new AndroidLocationProvider(context);
        }
        return locationProvider;
    }

    @NonNull
    public synchronized Executor getBackgroundExecutor() {
        if (backgroundExecutor == null) {
            backgroundExecutor = Executors.newFixedThreadPool(2);
        }
        return backgroundExecutor;
    }

    @VisibleForTesting
    public synchronized void setWeatherRepository(@NonNull WeatherRepository repository) {
        weatherRepository = repository;
    }

    @VisibleForTesting
    public synchronized void setLocationProvider(@NonNull LocationProvider provider) {
        locationProvider = provider;
    }

    @VisibleForTesting
    public synchronized void setBackgroundExecutor(@NonNull Executor executor) {
        backgroundExecutor = executor;
    }
}
