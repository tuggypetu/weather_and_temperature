package io.github.tuggypetu.weatherandtemperature.weather.data;

import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.CLEAR;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.CLOUDY;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.RAIN;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.THUNDERSTORM;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.github.tuggypetu.weatherandtemperature.testing.Fixtures;
import io.github.tuggypetu.weatherandtemperature.weather.model.CurrentConditions;
import io.github.tuggypetu.weatherandtemperature.weather.model.DailyForecast;
import io.github.tuggypetu.weatherandtemperature.weather.model.ForecastEntry;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition;

public class ForecastAggregatorTest {

    private static final long HOUR = 3600;

    @Test
    public void upcomingSkipsStepsThatHaveEnded() {
        long start = utc(2026, 12, 17, 0);
        List<ForecastEntry> entries = steps(start, 10, CLEAR);

        // 03:00 + 1 s: the 00:00-03:00 step is over, the 03:00-06:00 step is still running.
        List<ForecastEntry> upcoming = ForecastAggregator.upcoming(entries, start + 3 * HOUR + 1, 8);

        assertEquals(8, upcoming.size());
        assertEquals(start + 3 * HOUR, upcoming.get(0).time);
        assertEquals(start + 24 * HOUR, upcoming.get(7).time);
    }

    @Test
    public void upcomingReturnsFewerWhenTheForecastRunsOut() {
        long start = utc(2026, 12, 17, 0);
        assertEquals(2, ForecastAggregator.upcoming(steps(start, 4, CLEAR), start + 6 * HOUR, 8).size());
        assertTrue(ForecastAggregator.upcoming(steps(start, 4, CLEAR), start + 12 * HOUR, 8).isEmpty());
    }

    @Test
    public void groupsByTheLocalDayAtThePlace() {
        int tokyo = 9 * 3600;
        // 15:00 UTC is midnight in Tokyo, so these 8 steps are one full local day.
        long start = utc(2026, 12, 17, 15);
        List<DailyForecast> days = ForecastAggregator.daily(steps(start, 8, CLEAR), null, tokyo, start, 5);

        assertEquals(1, days.size());
        assertEquals(LocalDate.of(2026, 12, 18).toEpochDay(), days.get(0).epochDay);
    }

    @Test
    public void dropsIncompleteDaysButKeepsToday() {
        long now = utc(2026, 12, 17, 18);
        List<ForecastEntry> entries = new ArrayList<>();
        entries.addAll(steps(utc(2026, 12, 17, 21), 1, CLEAR));  // today: 1 step
        entries.addAll(steps(utc(2026, 12, 18, 0), 8, CLEAR));   // full day
        entries.addAll(steps(utc(2026, 12, 19, 0), 3, CLEAR));   // only 3 steps

        List<DailyForecast> days = ForecastAggregator.daily(entries, null, 0, now, 5);

        assertEquals(2, days.size());
        assertEquals(LocalDate.of(2026, 12, 17).toEpochDay(), days.get(0).epochDay);
        assertEquals(LocalDate.of(2026, 12, 18).toEpochDay(), days.get(1).epochDay);
    }

    @Test
    public void stopsAfterMaxDays() {
        long start = utc(2026, 12, 17, 0);
        assertEquals(3, ForecastAggregator.daily(steps(start, 40, CLEAR), null, 0, start, 3).size());
    }

    @Test
    public void todayIncludesTheCurrentTemperature() {
        long now = utc(2026, 12, 17, 12);
        List<ForecastEntry> entries = Arrays.asList(
                entry(utc(2026, 12, 17, 15), 10, CLEAR, 0.2),
                entry(utc(2026, 12, 17, 18), 8, CLEAR, 0.5));
        CurrentConditions current = current(now, 14.5);

        DailyForecast today = ForecastAggregator.daily(entries, current, 0, now, 5).get(0);

        assertEquals(8, today.minTemperature, 1e-9);
        assertEquals(14.5, today.maxTemperature, 1e-9);
        assertEquals(0.5, today.precipitationChance, 1e-9);
    }

    @Test
    public void usesStepMinimaAndMaxima() {
        long start = utc(2026, 12, 18, 0);
        List<ForecastEntry> entries = new ArrayList<>(steps(start, 8, CLEAR));
        entries.set(2, new ForecastEntry(start + 6 * HOUR, 5, 3.5, 6, CLEAR, false, 0));
        entries.set(5, new ForecastEntry(start + 15 * HOUR, 12, 11, 13.2, CLEAR, false, 0));

        DailyForecast day = ForecastAggregator.daily(entries, null, 0, start, 5).get(0);

        assertEquals(3.5, day.minTemperature, 1e-9);
        assertEquals(13.2, day.maxTemperature, 1e-9);
    }

    @Test
    public void representativeConditionIsTheMostCommonDaytimeCondition() {
        long start = utc(2026, 12, 18, 0);
        List<ForecastEntry> entries = Arrays.asList(
                entry(start, 1, THUNDERSTORM, 0),               // 00:00, night: ignored
                entry(start + 3 * HOUR, 1, THUNDERSTORM, 0),    // 03:00, night: ignored
                entry(start + 6 * HOUR, 1, CLOUDY, 0),
                entry(start + 9 * HOUR, 1, CLEAR, 0),
                entry(start + 12 * HOUR, 1, CLEAR, 0),
                entry(start + 15 * HOUR, 1, CLEAR, 0),
                entry(start + 18 * HOUR, 1, CLOUDY, 0),
                entry(start + 21 * HOUR, 1, RAIN, 0));
        assertEquals(CLEAR, ForecastAggregator.representativeCondition(entries, 0));
    }

    @Test
    public void tiesGoToTheMoreSignificantCondition() {
        long start = utc(2026, 12, 18, 9);
        List<ForecastEntry> entries = Arrays.asList(
                entry(start, 1, CLEAR, 0),
                entry(start + 3 * HOUR, 1, RAIN, 0),
                entry(start + 6 * HOUR, 1, RAIN, 0),
                entry(start + 9 * HOUR, 1, CLEAR, 0));
        assertEquals(RAIN, ForecastAggregator.representativeCondition(entries, 0));
    }

    @Test
    public void summarisesTheFixtureForecast() throws Exception {
        List<ForecastEntry> entries = OpenWeatherParser.parseForecast(Fixtures.read(Fixtures.FORECAST_LONDON));
        CurrentConditions current = OpenWeatherParser.parseCurrent(Fixtures.read(Fixtures.CURRENT_LONDON)).conditions;

        List<DailyForecast> days = ForecastAggregator.daily(entries, current, 0, Fixtures.NOW_SECONDS, 5);

        assertEquals(5, days.size());
        DailyForecast today = days.get(0);
        assertEquals(LocalDate.of(2026, 12, 17).toEpochDay(), today.epochDay);
        assertEquals(8.2, today.minTemperature, 1e-9);
        assertEquals(12.4, today.maxTemperature, 1e-9);
        assertEquals(0.84, today.precipitationChance, 1e-9);
        assertEquals(RAIN, today.condition);

        DailyForecast tomorrow = days.get(1);
        assertEquals(LocalDate.of(2026, 12, 18).toEpochDay(), tomorrow.epochDay);
        assertEquals(4.77, tomorrow.minTemperature, 1e-9);
        assertEquals(13.3, tomorrow.maxTemperature, 1e-9);
        assertEquals(RAIN, tomorrow.condition);
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), days.get(4).epochDay);
    }

    @Test
    public void localTimeHelpers() {
        long time = utc(2026, 12, 17, 23);
        assertEquals(LocalDate.of(2026, 12, 18).toEpochDay(), ForecastAggregator.epochDay(time, 2 * 3600));
        assertEquals(1, ForecastAggregator.localHour(time, 2 * 3600));
        assertEquals(LocalDate.of(2026, 12, 17).toEpochDay(), ForecastAggregator.epochDay(time, -5 * 3600));
        assertEquals(18, ForecastAggregator.localHour(time, -5 * 3600));
    }

    private static long utc(int year, int month, int day, int hour) {
        return LocalDateTime.of(year, month, day, hour, 0).toEpochSecond(ZoneOffset.UTC);
    }

    private static List<ForecastEntry> steps(long start, int count, WeatherCondition condition) {
        List<ForecastEntry> entries = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            entries.add(entry(start + i * 3 * HOUR, 10, condition, 0));
        }
        return entries;
    }

    private static ForecastEntry entry(long time, double temperature, WeatherCondition condition, double pop) {
        return new ForecastEntry(time, temperature, temperature, temperature, condition, false, pop);
    }

    private static CurrentConditions current(long time, double temperature) {
        return new CurrentConditions(time, temperature, temperature, 50, 1013, 1, null, null, 0, null, 0, 0,
                CLEAR, false, "clear sky");
    }
}
