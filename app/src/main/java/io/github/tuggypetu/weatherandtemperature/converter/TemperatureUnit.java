package io.github.tuggypetu.weatherandtemperature.converter;

import androidx.annotation.NonNull;

/** Temperature scales. Conversions go through degrees Celsius. */
public enum TemperatureUnit {
    CELSIUS("°C"),
    FAHRENHEIT("°F"),
    KELVIN("K");

    private final String symbol;

    TemperatureUnit(String symbol) {
        this.symbol = symbol;
    }

    @NonNull
    public String getSymbol() {
        return symbol;
    }

    /** Converts a value in this unit to degrees Celsius. */
    public double toCelsius(double value) {
        switch (this) {
            case FAHRENHEIT:
                return (value - 32.0) * 5.0 / 9.0;
            case KELVIN:
                return value - 273.15;
            case CELSIUS:
            default:
                return value;
        }
    }

    /** Converts a value in degrees Celsius to this unit. */
    public double fromCelsius(double celsius) {
        switch (this) {
            case FAHRENHEIT:
                return celsius * 9.0 / 5.0 + 32.0;
            case KELVIN:
                return celsius + 273.15;
            case CELSIUS:
            default:
                return celsius;
        }
    }
}
