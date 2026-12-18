package io.github.tuggypetu.weatherandtemperature;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;

import java.util.Locale;

import io.github.tuggypetu.weatherandtemperature.settings.AppSettings;

public class WeatherApp extends Application {

    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
        AppSettings settings = container.getSettings();
        settings.ensureDefaults(Locale.getDefault());
        settings.applyTheme();
    }

    @NonNull
    public AppContainer getContainer() {
        return container;
    }

    @NonNull
    public static WeatherApp from(@NonNull Context context) {
        return (WeatherApp) context.getApplicationContext();
    }
}
