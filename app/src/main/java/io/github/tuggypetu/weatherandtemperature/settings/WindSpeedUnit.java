package io.github.tuggypetu.weatherandtemperature.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Units for wind speed. Values are converted from metres per second. */
public enum WindSpeedUnit {
    KILOMETRES_PER_HOUR("kmh", "km/h", 3.6),
    METRES_PER_SECOND("ms", "m/s", 1.0),
    MILES_PER_HOUR("mph", "mph", 2.2369362920544),
    KNOTS("kn", "kn", 1.9438444924406);

    private final String preferenceValue;
    private final String symbol;
    private final double factorFromMetresPerSecond;

    WindSpeedUnit(String preferenceValue, String symbol, double factorFromMetresPerSecond) {
        this.preferenceValue = preferenceValue;
        this.symbol = symbol;
        this.factorFromMetresPerSecond = factorFromMetresPerSecond;
    }

    @NonNull
    public String getPreferenceValue() {
        return preferenceValue;
    }

    @NonNull
    public String getSymbol() {
        return symbol;
    }

    public double fromMetresPerSecond(double metresPerSecond) {
        return metresPerSecond * factorFromMetresPerSecond;
    }

    @NonNull
    public static WindSpeedUnit fromPreference(@Nullable String value) {
        for (WindSpeedUnit unit : values()) {
            if (unit.preferenceValue.equals(value)) {
                return unit;
            }
        }
        return KILOMETRES_PER_HOUR;
    }
}
