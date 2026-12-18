package io.github.tuggypetu.weatherandtemperature.weather.model;

import androidx.annotation.NonNull;

/** Summary of one day of the forecast. Temperatures are in °C. */
public final class DailyForecast {

    /** The local calendar day at the place, as days since 1970-01-01. */
    public final long epochDay;
    public final double minTemperature;
    public final double maxTemperature;
    @NonNull
    public final WeatherCondition condition;
    /** Highest probability of precipitation during the day, from 0 to 1. */
    public final double precipitationChance;

    public DailyForecast(long epochDay, double minTemperature, double maxTemperature,
                         @NonNull WeatherCondition condition, double precipitationChance) {
        this.epochDay = epochDay;
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;
        this.condition = condition;
        this.precipitationChance = precipitationChance;
    }
}
