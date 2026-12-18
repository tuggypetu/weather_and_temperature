package io.github.tuggypetu.weatherandtemperature.converter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/** Pure temperature conversion, parsing and formatting logic (no Android dependencies). */
public final class TemperatureConverter {

    public static final double ABSOLUTE_ZERO_CELSIUS = -273.15;

    /** An optional minus sign followed by digits with an optional decimal part. */
    private static final Pattern NUMBER = Pattern.compile("-?(\\d+(\\.\\d*)?|\\.\\d+)");

    private TemperatureConverter() {
    }

    public static double convert(double value, @NonNull TemperatureUnit from, @NonNull TemperatureUnit to) {
        if (from == to) {
            return value;
        }
        return to.fromCelsius(from.toCelsius(value));
    }

    /** Whether the temperature is physically possible, i.e. not below absolute zero. */
    public static boolean isPhysicallyPossible(double value, @NonNull TemperatureUnit unit) {
        // Small tolerance so that e.g. "-459.67 °F" is accepted despite floating point error.
        return unit.toCelsius(value) >= ABSOLUTE_ZERO_CELSIUS - 1e-9;
    }

    /**
     * Parses user input such as "21", "-4.5", "36,6" or " 98.6 ". Both '.' and ',' are accepted
     * as the decimal separator. Returns null if the text is not a plain decimal number.
     */
    @Nullable
    public static Double parse(@Nullable String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.trim().replace(',', '.').replace('\u2212', '-');
        if (!NUMBER.matcher(normalized).matches()) {
            return null;
        }
        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Formats a value with up to two decimals, e.g. "77", "36.6" or "-40" (never "-0"). */
    @NonNull
    public static String format(double value, @NonNull Locale locale) {
        NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(2);
        format.setGroupingUsed(false);
        format.setRoundingMode(RoundingMode.HALF_UP);
        double rounded = Math.round(value * 100.0) / 100.0;
        if (rounded == 0) {
            rounded = 0; // turns -0.0 into 0.0
        }
        return format.format(rounded);
    }
}
