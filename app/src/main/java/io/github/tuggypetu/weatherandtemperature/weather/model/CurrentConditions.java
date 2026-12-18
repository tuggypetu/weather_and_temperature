package io.github.tuggypetu.weatherandtemperature.weather.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Current weather at a place. Temperatures are in °C, speeds in m/s. */
public final class CurrentConditions {

    /** Observation time, seconds since the epoch (UTC). */
    public final long time;
    public final double temperature;
    public final double feelsLike;
    public final int humidity;
    public final int pressure;
    public final double windSpeed;
    @Nullable
    public final Integer windDirection;
    @Nullable
    public final Double windGust;
    public final int cloudCover;
    @Nullable
    public final Integer visibility;
    /** Sunrise and sunset in seconds since the epoch, or 0 when there is none (polar day/night). */
    public final long sunrise;
    public final long sunset;
    @NonNull
    public final WeatherCondition condition;
    public final boolean night;
    @NonNull
    public final String description;

    public CurrentConditions(long time, double temperature, double feelsLike, int humidity, int pressure,
                             double windSpeed, @Nullable Integer windDirection, @Nullable Double windGust,
                             int cloudCover, @Nullable Integer visibility, long sunrise, long sunset,
                             @NonNull WeatherCondition condition, boolean night, @NonNull String description) {
        this.time = time;
        this.temperature = temperature;
        this.feelsLike = feelsLike;
        this.humidity = humidity;
        this.pressure = pressure;
        this.windSpeed = windSpeed;
        this.windDirection = windDirection;
        this.windGust = windGust;
        this.cloudCover = cloudCover;
        this.visibility = visibility;
        this.sunrise = sunrise;
        this.sunset = sunset;
        this.condition = condition;
        this.night = night;
        this.description = description;
    }
}
