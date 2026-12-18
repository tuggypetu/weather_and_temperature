package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.tuggypetu.weatherandtemperature.weather.model.CurrentConditions;
import io.github.tuggypetu.weatherandtemperature.weather.model.DailyForecast;
import io.github.tuggypetu.weatherandtemperature.weather.model.ForecastEntry;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition;

/** Turns the 3-hourly forecast into the hourly strip and the daily summaries. */
public final class ForecastAggregator {

    private static final long SECONDS_PER_DAY = 86_400L;
    private static final long STEP_SECONDS = 3 * 3_600L;
    /** Days other than today need at least this many 3-hour steps to be summarised. */
    private static final int MIN_STEPS_PER_DAY = 4;
    private static final int DAYTIME_START_HOUR = 6;
    private static final int DAYTIME_END_HOUR = 21;

    private ForecastAggregator() {
    }

    /** The forecast steps that have not ended yet, at most {@code maxCount} of them. */
    @NonNull
    public static List<ForecastEntry> upcoming(@NonNull List<ForecastEntry> entries, long nowSeconds,
                                               int maxCount) {
        List<ForecastEntry> result = new ArrayList<>();
        for (ForecastEntry entry : entries) {
            if (entry.time + STEP_SECONDS <= nowSeconds) {
                continue;
            }
            result.add(entry);
            if (result.size() == maxCount) {
                break;
            }
        }
        return result;
    }

    /**
     * Summarises the forecast per local calendar day at the place, starting with today.
     *
     * @param current        current conditions, folded into today's high and low when given
     * @param timezoneOffset the place's offset from UTC, in seconds
     */
    @NonNull
    public static List<DailyForecast> daily(@NonNull List<ForecastEntry> entries,
                                            @Nullable CurrentConditions current, int timezoneOffset,
                                            long nowSeconds, int maxDays) {
        long today = epochDay(nowSeconds, timezoneOffset);
        Map<Long, List<ForecastEntry>> byDay = new LinkedHashMap<>();
        for (ForecastEntry entry : entries) {
            long day = epochDay(entry.time, timezoneOffset);
            if (day < today) {
                continue;
            }
            List<ForecastEntry> dayEntries = byDay.get(day);
            if (dayEntries == null) {
                dayEntries = new ArrayList<>();
                byDay.put(day, dayEntries);
            }
            dayEntries.add(entry);
        }

        List<DailyForecast> result = new ArrayList<>();
        for (Map.Entry<Long, List<ForecastEntry>> dayEntries : byDay.entrySet()) {
            long day = dayEntries.getKey();
            List<ForecastEntry> steps = dayEntries.getValue();
            boolean isToday = day == today;
            if (!isToday && steps.size() < MIN_STEPS_PER_DAY) {
                continue;
            }
            double min = Double.POSITIVE_INFINITY;
            double max = Double.NEGATIVE_INFINITY;
            double precipitation = 0;
            for (ForecastEntry step : steps) {
                min = Math.min(min, Math.min(step.minTemperature, step.temperature));
                max = Math.max(max, Math.max(step.maxTemperature, step.temperature));
                precipitation = Math.max(precipitation, step.precipitationChance);
            }
            if (isToday && current != null) {
                min = Math.min(min, current.temperature);
                max = Math.max(max, current.temperature);
            }
            result.add(new DailyForecast(day, min, max, representativeCondition(steps, timezoneOffset),
                    precipitation));
            if (result.size() == maxDays) {
                break;
            }
        }
        return result;
    }

    /**
     * The most frequent daytime condition; ties go to the more significant condition, so that
     * e.g. a day that is half sunny and half rainy shows rain.
     */
    @NonNull
    static WeatherCondition representativeCondition(@NonNull List<ForecastEntry> steps, int timezoneOffset) {
        List<ForecastEntry> daytime = new ArrayList<>();
        for (ForecastEntry step : steps) {
            int hour = localHour(step.time, timezoneOffset);
            if (hour >= DAYTIME_START_HOUR && hour <= DAYTIME_END_HOUR) {
                daytime.add(step);
            }
        }
        List<ForecastEntry> candidates = daytime.isEmpty() ? steps : daytime;
        Map<WeatherCondition, Integer> counts = new EnumMap<>(WeatherCondition.class);
        for (ForecastEntry step : candidates) {
            Integer count = counts.get(step.condition);
            counts.put(step.condition, count == null ? 1 : count + 1);
        }
        WeatherCondition best = WeatherCondition.CLEAR;
        int bestCount = -1;
        for (Map.Entry<WeatherCondition, Integer> entry : counts.entrySet()) {
            // EnumMap iterates in declaration order (least to most significant), so >= keeps
            // the more significant condition on ties.
            if (entry.getValue() >= bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return best;
    }

    public static long epochDay(long epochSeconds, int timezoneOffset) {
        return Math.floorDiv(epochSeconds + timezoneOffset, SECONDS_PER_DAY);
    }

    static int localHour(long epochSeconds, int timezoneOffset) {
        return (int) (Math.floorMod(epochSeconds + timezoneOffset, SECONDS_PER_DAY) / 3_600L);
    }
}
