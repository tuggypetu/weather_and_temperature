package io.github.tuggypetu.weatherandtemperature.weather.ui;

import androidx.annotation.NonNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

import io.github.tuggypetu.weatherandtemperature.converter.TemperatureUnit;
import io.github.tuggypetu.weatherandtemperature.settings.WindSpeedUnit;

/**
 * Formats weather values for display in the user's units. Times are shown in the local time
 * of the place, not of the device. Has no Android dependencies, so it is unit tested directly.
 */
public final class WeatherFormatter {

    private static final String[] COMPASS_POINTS = {
            "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"};

    private final Locale locale;
    private final TemperatureUnit temperatureUnit;
    private final WindSpeedUnit windSpeedUnit;
    private final DateTimeFormatter timeFormat;
    private final DateTimeFormatter hourFormat;

    public WeatherFormatter(@NonNull Locale locale, @NonNull TemperatureUnit temperatureUnit,
                            @NonNull WindSpeedUnit windSpeedUnit, boolean use24HourClock) {
        this.locale = locale;
        this.temperatureUnit = temperatureUnit;
        this.windSpeedUnit = windSpeedUnit;
        this.timeFormat = DateTimeFormatter.ofPattern(use24HourClock ? "HH:mm" : "h:mm a", locale);
        this.hourFormat = DateTimeFormatter.ofPattern(use24HourClock ? "HH:mm" : "h a", locale);
    }

    /** Rounded temperature with a degree sign, e.g. "21°". */
    @NonNull
    public String temperature(double celsius) {
        long value = roundNoNegativeZero(temperatureUnit.fromCelsius(celsius));
        return temperatureUnit == TemperatureUnit.KELVIN ? value + " K" : value + "°";
    }

    /** Rounded temperature with its unit, e.g. "21°C". */
    @NonNull
    public String temperatureWithUnit(double celsius) {
        long value = roundNoNegativeZero(temperatureUnit.fromCelsius(celsius));
        return temperatureUnit == TemperatureUnit.KELVIN ? value + " K" : value + temperatureUnit.getSymbol();
    }

    /** e.g. "19 km/h". */
    @NonNull
    public String windSpeed(double metresPerSecond) {
        return Math.round(windSpeedUnit.fromMetresPerSecond(metresPerSecond)) + " " + windSpeedUnit.getSymbol();
    }

    /** 16-point compass direction the wind blows from, e.g. "SW" for 225°. */
    @NonNull
    public static String compassDirection(int degrees) {
        int normalized = Math.floorMod(degrees, 360);
        int index = (int) Math.round(normalized / 22.5) % 16;
        return COMPASS_POINTS[index];
    }

    /** e.g. "1013 hPa". */
    @NonNull
    public String pressure(int hectopascals) {
        return hectopascals + " hPa";
    }

    /** e.g. "64%". */
    @NonNull
    public String percent(int value) {
        return value + "%";
    }

    /** Probability of precipitation (0..1) as a rounded percentage, e.g. "40%". */
    @NonNull
    public String probability(double chance) {
        return Math.round(chance * 100) + "%";
    }

    /** Visibility in km (or miles when wind speed is shown in mph), e.g. "10 km" or "6.2 mi". */
    @NonNull
    public String visibility(int metres) {
        if (windSpeedUnit == WindSpeedUnit.MILES_PER_HOUR) {
            double miles = metres / 1609.344;
            return miles >= 10 ? Math.round(miles) + " mi" : String.format(locale, "%.1f mi", miles);
        }
        if (metres < 1000) {
            return metres + " m";
        }
        double km = metres / 1000.0;
        return km >= 10 ? Math.round(km) + " km" : String.format(locale, "%.1f km", km);
    }

    /** Clock time at the place, e.g. "06:42" or "6:42 AM". */
    @NonNull
    public String time(long epochSeconds, int timezoneOffset) {
        return timeFormat.format(Instant.ofEpochSecond(epochSeconds).atOffset(ZoneOffset.ofTotalSeconds(timezoneOffset)));
    }

    /** Short hour label at the place, e.g. "15:00" or "3 PM". */
    @NonNull
    public String hour(long epochSeconds, int timezoneOffset) {
        return hourFormat.format(Instant.ofEpochSecond(epochSeconds).atOffset(ZoneOffset.ofTotalSeconds(timezoneOffset)));
    }

    /** Abbreviated weekday, e.g. "Mon". */
    @NonNull
    public String dayOfWeek(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).getDayOfWeek().getDisplayName(TextStyle.SHORT, locale);
    }

    /** Coordinates with two decimals, e.g. "51.51". */
    @NonNull
    public String coordinate(double value) {
        return String.format(locale, "%.2f", value);
    }

    /**
     * Dew point in °C from temperature and relative humidity (Magnus formula), or NaN when the
     * humidity is unknown.
     */
    public static double dewPoint(double celsius, int humidity) {
        if (humidity <= 0) {
            return Double.NaN;
        }
        double b = 17.62;
        double c = 243.12;
        double gamma = Math.log(Math.min(humidity, 100) / 100.0) + b * celsius / (c + celsius);
        return c * gamma / (b - gamma);
    }

    /** Capitalises the first letter, e.g. "light rain" becomes "Light rain". */
    @NonNull
    public String capitalize(@NonNull String text) {
        if (text.isEmpty()) {
            return text;
        }
        return text.substring(0, 1).toUpperCase(locale) + text.substring(1);
    }

    private static long roundNoNegativeZero(double value) {
        long rounded = Math.round(value);
        return rounded == 0 ? 0 : rounded;
    }
}
