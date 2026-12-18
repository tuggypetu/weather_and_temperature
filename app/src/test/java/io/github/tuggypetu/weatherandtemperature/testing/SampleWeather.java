package io.github.tuggypetu.weatherandtemperature.testing;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.github.tuggypetu.weatherandtemperature.weather.model.CurrentConditions;
import io.github.tuggypetu.weatherandtemperature.weather.model.DailyForecast;
import io.github.tuggypetu.weatherandtemperature.weather.model.ForecastEntry;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.CLEAR;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.CLOUDY;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.PARTLY_CLOUDY;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.RAIN;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.SHOWERS;

/** Made-up but plausible weather reports for UI tests and the store screenshots. */
public final class SampleWeather {

    public static final Place LISBON = new Place("Lisbon", "PT", 38.7167, -9.1333);
    public static final Place TOKYO = new Place("Tokyo", "JP", 35.6895, 139.6917);
    public static final Place NEW_YORK = new Place("New York", "US", 40.7143, -74.006);
    public static final Place CAPE_TOWN = new Place("Cape Town", "ZA", -33.9258, 18.4232);

    private SampleWeather() {
    }

    /** A sunny early-summer afternoon in Lisbon (UTC+1), 15 June 2026 at 13:40. */
    public static WeatherReport lisbonAfternoon() {
        int offset = 3600;
        long now = epochSeconds(2026, 6, 15, 13, 40, offset);
        CurrentConditions current = new CurrentConditions(now, 24.2, 24.6, 58, 1016, 4.7, 320, 7.5, 20,
                10000, epochSeconds(2026, 6, 15, 6, 12, offset), epochSeconds(2026, 6, 15, 21, 5, offset),
                PARTLY_CLOUDY, false, "few clouds");
        long first = epochSeconds(2026, 6, 15, 15, 0, offset);
        double[] temps = {25.1, 24.0, 21.2, 19.4, 18.3, 18.0, 20.6, 23.8};
        WeatherCondition[] conditions = {CLEAR, PARTLY_CLOUDY, CLEAR, CLEAR, CLEAR, PARTLY_CLOUDY, PARTLY_CLOUDY, CLOUDY};
        boolean[] night = {false, false, true, true, true, false, false, false};
        double[] pop = {0, 0, 0, 0, 0, 0.05, 0.1, 0.2};
        List<DailyForecast> daily = Arrays.asList(
                new DailyForecast(epochDay(2026, 6, 15), 17.6, 25.4, PARTLY_CLOUDY, 0.1),
                new DailyForecast(epochDay(2026, 6, 16), 16.9, 23.7, SHOWERS, 0.6),
                new DailyForecast(epochDay(2026, 6, 17), 15.8, 20.9, RAIN, 0.85),
                new DailyForecast(epochDay(2026, 6, 18), 16.2, 23.1, CLOUDY, 0.2),
                new DailyForecast(epochDay(2026, 6, 19), 18.1, 27.4, CLEAR, 0));
        return new WeatherReport(LISBON, offset, current, hourly(first, temps, conditions, night, pop), daily,
                true, justNow());
    }

    /** A clear night in Tokyo (UTC+9), 15 June 2026 at 22:10. */
    public static WeatherReport tokyoNight() {
        int offset = 9 * 3600;
        long now = epochSeconds(2026, 6, 15, 22, 10, offset);
        CurrentConditions current = new CurrentConditions(now, 21.4, 21.9, 74, 1009, 2.6, 160, null, 5,
                10000, epochSeconds(2026, 6, 15, 4, 25, offset), epochSeconds(2026, 6, 15, 18, 58, offset),
                CLEAR, true, "clear sky");
        long first = epochSeconds(2026, 6, 16, 0, 0, offset);
        double[] temps = {20.8, 20.1, 20.4, 23.9, 26.7, 27.2, 24.6, 22.3};
        WeatherCondition[] conditions = {CLEAR, CLEAR, PARTLY_CLOUDY, PARTLY_CLOUDY, CLOUDY, CLOUDY, SHOWERS, CLOUDY};
        boolean[] night = {true, true, false, false, false, false, true, true};
        double[] pop = {0, 0, 0, 0.1, 0.2, 0.3, 0.55, 0.3};
        List<DailyForecast> daily = Arrays.asList(
                new DailyForecast(epochDay(2026, 6, 15), 20.9, 27.8, CLEAR, 0),
                new DailyForecast(epochDay(2026, 6, 16), 20.1, 27.2, SHOWERS, 0.55),
                new DailyForecast(epochDay(2026, 6, 17), 19.6, 24.3, RAIN, 0.9),
                new DailyForecast(epochDay(2026, 6, 18), 19.2, 25.8, CLOUDY, 0.3),
                new DailyForecast(epochDay(2026, 6, 19), 20.4, 28.9, PARTLY_CLOUDY, 0.1));
        return new WeatherReport(TOKYO, offset, current, hourly(first, temps, conditions, night, pop), daily,
                true, justNow());
    }

    /** Downloaded two minutes ago, so the screen says "Updated 2 minutes ago". */
    private static long justNow() {
        return System.currentTimeMillis() - 2 * 60_000L;
    }

    private static List<ForecastEntry> hourly(long first, double[] temps, WeatherCondition[] conditions,
                                              boolean[] night, double[] pop) {
        List<ForecastEntry> entries = new ArrayList<>();
        for (int i = 0; i < temps.length; i++) {
            entries.add(new ForecastEntry(first + i * 3 * 3600L, temps[i], temps[i] - 0.5, temps[i] + 0.5,
                    conditions[i], night[i], pop[i]));
        }
        return entries;
    }

    private static long epochSeconds(int year, int month, int day, int hour, int minute, int offset) {
        return LocalDateTime.of(year, month, day, hour, minute).toEpochSecond(ZoneOffset.ofTotalSeconds(offset));
    }

    private static long epochDay(int year, int month, int day) {
        return LocalDate.of(year, month, day).toEpochDay();
    }
}
