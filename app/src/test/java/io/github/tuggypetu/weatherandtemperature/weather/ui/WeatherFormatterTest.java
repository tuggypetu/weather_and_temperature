package io.github.tuggypetu.weatherandtemperature.weather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Locale;

import io.github.tuggypetu.weatherandtemperature.converter.TemperatureUnit;
import io.github.tuggypetu.weatherandtemperature.settings.WindSpeedUnit;

public class WeatherFormatterTest {

    /** 17 December 2026, 12:00 UTC. */
    private static final long NOON_UTC = 1_797_508_800L;

    private static WeatherFormatter formatter(TemperatureUnit temperature, WindSpeedUnit wind, boolean clock24) {
        return new WeatherFormatter(Locale.US, temperature, wind, clock24);
    }

    private static final WeatherFormatter METRIC =
            formatter(TemperatureUnit.CELSIUS, WindSpeedUnit.KILOMETRES_PER_HOUR, true);

    @Test
    public void temperaturesAreRoundedInTheChosenUnit() {
        assertEquals("21°", METRIC.temperature(21.4));
        assertEquals("22°", METRIC.temperature(21.5));
        assertEquals("22°C", METRIC.temperatureWithUnit(21.6));
        assertEquals("-5°", METRIC.temperature(-4.6));

        WeatherFormatter fahrenheit = formatter(TemperatureUnit.FAHRENHEIT, WindSpeedUnit.MILES_PER_HOUR, false);
        assertEquals("212°", fahrenheit.temperature(100));
        assertEquals("-40°F", fahrenheit.temperatureWithUnit(-40));

        WeatherFormatter kelvin = formatter(TemperatureUnit.KELVIN, WindSpeedUnit.METRES_PER_SECOND, true);
        assertEquals("273 K", kelvin.temperature(0));
        assertEquals("273 K", kelvin.temperatureWithUnit(0));
    }

    @Test
    public void neverShowsMinusZero() {
        assertEquals("0°", METRIC.temperature(-0.4));
    }

    @Test
    public void windSpeedInTheChosenUnit() {
        assertEquals("36 km/h", METRIC.windSpeed(10));
        assertEquals("10 m/s", formatter(TemperatureUnit.CELSIUS, WindSpeedUnit.METRES_PER_SECOND, true).windSpeed(10));
        assertEquals("22 mph", formatter(TemperatureUnit.CELSIUS, WindSpeedUnit.MILES_PER_HOUR, true).windSpeed(10));
        assertEquals("19 kn", formatter(TemperatureUnit.CELSIUS, WindSpeedUnit.KNOTS, true).windSpeed(10));
    }

    @Test
    public void compassDirections() {
        assertEquals("N", WeatherFormatter.compassDirection(0));
        assertEquals("N", WeatherFormatter.compassDirection(11));
        assertEquals("NNE", WeatherFormatter.compassDirection(12));
        assertEquals("E", WeatherFormatter.compassDirection(90));
        assertEquals("SW", WeatherFormatter.compassDirection(225));
        assertEquals("NNW", WeatherFormatter.compassDirection(340));
        assertEquals("N", WeatherFormatter.compassDirection(350));
        assertEquals("N", WeatherFormatter.compassDirection(360));
        assertEquals("W", WeatherFormatter.compassDirection(-90));
    }

    @Test
    public void visibility() {
        assertEquals("800 m", METRIC.visibility(800));
        assertEquals("2.5 km", METRIC.visibility(2500));
        assertEquals("10 km", METRIC.visibility(10000));
        WeatherFormatter imperial = formatter(TemperatureUnit.FAHRENHEIT, WindSpeedUnit.MILES_PER_HOUR, false);
        assertEquals("6.2 mi", imperial.visibility(10000));
        assertEquals("12 mi", imperial.visibility(20000));
    }

    @Test
    public void percentagesAndPressure() {
        assertEquals("64%", METRIC.percent(64));
        assertEquals("38%", METRIC.probability(0.375));
        assertEquals("0%", METRIC.probability(0));
        assertEquals("1013 hPa", METRIC.pressure(1013));
    }

    @Test
    public void timesAreShownInThePlacesTimeZone() {
        assertEquals("12:00", METRIC.time(NOON_UTC, 0));
        assertEquals("13:00", METRIC.time(NOON_UTC, 3600));
        assertEquals("06:30", METRIC.time(NOON_UTC, -5 * 3600 - 30 * 60));
        assertEquals("21:00", METRIC.hour(NOON_UTC, 9 * 3600));
    }

    @Test
    public void twelveHourClock() {
        WeatherFormatter us = formatter(TemperatureUnit.FAHRENHEIT, WindSpeedUnit.MILES_PER_HOUR, false);
        assertEquals("1:00 PM", normalizeSpaces(us.time(NOON_UTC, 3600)));
        assertEquals("1 PM", normalizeSpaces(us.hour(NOON_UTC, 3600)));
        assertEquals("12 AM", normalizeSpaces(us.hour(NOON_UTC, 12 * 3600)));
    }

    @Test
    public void dayOfWeek() {
        assertEquals("Thu", METRIC.dayOfWeek(LocalDate.of(2026, 12, 17).toEpochDay()));
    }

    @Test
    public void dewPoint() {
        assertEquals(9.26, WeatherFormatter.dewPoint(20, 50), 0.01);
        assertEquals(20, WeatherFormatter.dewPoint(20, 100), 1e-9);
        assertTrue(Double.isNaN(WeatherFormatter.dewPoint(20, 0)));
    }

    @Test
    public void capitalize() {
        assertEquals("Light rain", METRIC.capitalize("light rain"));
        assertEquals("", METRIC.capitalize(""));
    }

    /** Some JDKs put a narrow no-break space before AM/PM. */
    private static String normalizeSpaces(String text) {
        return text.replace('\u202F', ' ').replace('\u00A0', ' ');
    }
}
