package io.github.tuggypetu.weatherandtemperature.weather.model;

import androidx.annotation.NonNull;

/** One 3-hour step of the forecast. Temperatures are in °C. */
public final class ForecastEntry {

    /** Start of the forecast step, seconds since the epoch (UTC). */
    public final long time;
    public final double temperature;
    public final double minTemperature;
    public final double maxTemperature;
    @NonNull
    public final WeatherCondition condition;
    public final boolean night;
    /** Probability of precipitation, from 0 to 1. */
    public final double precipitationChance;

    public ForecastEntry(long time, double temperature, double minTemperature, double maxTemperature,
                         @NonNull WeatherCondition condition, boolean night, double precipitationChance) {
        this.time = time;
        this.temperature = temperature;
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;
        this.condition = condition;
        this.night = night;
        this.precipitationChance = precipitationChance;
    }
}
