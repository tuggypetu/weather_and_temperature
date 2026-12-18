package io.github.tuggypetu.weatherandtemperature.converter;

import static io.github.tuggypetu.weatherandtemperature.converter.TemperatureUnit.CELSIUS;
import static io.github.tuggypetu.weatherandtemperature.converter.TemperatureUnit.FAHRENHEIT;
import static io.github.tuggypetu.weatherandtemperature.converter.TemperatureUnit.KELVIN;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Locale;

public class TemperatureConverterTest {

    private static final double DELTA = 1e-9;

    @Test
    public void convertsBetweenAllUnits() {
        assertEquals(212, TemperatureConverter.convert(100, CELSIUS, FAHRENHEIT), DELTA);
        assertEquals(373.15, TemperatureConverter.convert(100, CELSIUS, KELVIN), DELTA);
        assertEquals(0, TemperatureConverter.convert(32, FAHRENHEIT, CELSIUS), DELTA);
        assertEquals(310.15, TemperatureConverter.convert(98.6, FAHRENHEIT, KELVIN), 1e-6);
        assertEquals(-273.15, TemperatureConverter.convert(0, KELVIN, CELSIUS), DELTA);
        assertEquals(-459.67, TemperatureConverter.convert(0, KELVIN, FAHRENHEIT), 1e-6);
    }

    @Test
    public void minusFortyIsTheSameInCelsiusAndFahrenheit() {
        assertEquals(-40, TemperatureConverter.convert(-40, CELSIUS, FAHRENHEIT), DELTA);
        assertEquals(-40, TemperatureConverter.convert(-40, FAHRENHEIT, CELSIUS), DELTA);
    }

    @Test
    public void convertingToTheSameUnitKeepsTheValue() {
        for (TemperatureUnit unit : TemperatureUnit.values()) {
            assertEquals(21.5, TemperatureConverter.convert(21.5, unit, unit), 0);
        }
    }

    @Test
    public void roundTripsAreLossless() {
        for (TemperatureUnit from : TemperatureUnit.values()) {
            for (TemperatureUnit to : TemperatureUnit.values()) {
                double there = TemperatureConverter.convert(36.6, from, to);
                assertEquals(36.6, TemperatureConverter.convert(there, to, from), 1e-9);
            }
        }
    }

    @Test
    public void rejectsTemperaturesBelowAbsoluteZero() {
        assertTrue(TemperatureConverter.isPhysicallyPossible(-273.15, CELSIUS));
        assertFalse(TemperatureConverter.isPhysicallyPossible(-273.16, CELSIUS));
        assertTrue(TemperatureConverter.isPhysicallyPossible(-459.67, FAHRENHEIT));
        assertFalse(TemperatureConverter.isPhysicallyPossible(-459.7, FAHRENHEIT));
        assertTrue(TemperatureConverter.isPhysicallyPossible(0, KELVIN));
        assertFalse(TemperatureConverter.isPhysicallyPossible(-0.01, KELVIN));
    }

    @Test
    public void parsesDecimalNumbers() {
        assertEquals(21.0, TemperatureConverter.parse("21"), 0);
        assertEquals(-4.5, TemperatureConverter.parse("-4.5"), 0);
        assertEquals(36.6, TemperatureConverter.parse("36,6"), 0);
        assertEquals(98.6, TemperatureConverter.parse(" 98.6 "), 0);
        assertEquals(0.5, TemperatureConverter.parse(".5"), 0);
        assertEquals(5.0, TemperatureConverter.parse("5."), 0);
        assertEquals(-3.0, TemperatureConverter.parse("\u22123"), 0);
    }

    @Test
    public void rejectsAnythingElse() {
        assertNull(TemperatureConverter.parse(null));
        assertNull(TemperatureConverter.parse(""));
        assertNull(TemperatureConverter.parse("-"));
        assertNull(TemperatureConverter.parse("."));
        assertNull(TemperatureConverter.parse("abc"));
        assertNull(TemperatureConverter.parse("1e3"));
        assertNull(TemperatureConverter.parse("1.2.3"));
        assertNull(TemperatureConverter.parse("--1"));
        assertNull(TemperatureConverter.parse("1-2"));
        assertNull(TemperatureConverter.parse("NaN"));
        assertNull(TemperatureConverter.parse("Infinity"));
    }

    @Test
    public void formatsWithAtMostTwoDecimals() {
        assertEquals("77", TemperatureConverter.format(77.0, Locale.US));
        assertEquals("36.6", TemperatureConverter.format(36.6, Locale.US));
        assertEquals("310.15", TemperatureConverter.format(310.15, Locale.US));
        assertEquals("0.13", TemperatureConverter.format(0.125, Locale.US));
        assertEquals("71.6", TemperatureConverter.format(TemperatureConverter.convert(22, CELSIUS, FAHRENHEIT), Locale.US));
        assertEquals("1234.5", TemperatureConverter.format(1234.5, Locale.US));
    }

    @Test
    public void formatsWithTheLocaleDecimalSeparator() {
        assertEquals("36,6", TemperatureConverter.format(36.6, Locale.GERMANY));
    }

    @Test
    public void neverFormatsNegativeZero() {
        assertEquals("0", TemperatureConverter.format(-0.0, Locale.US));
        assertEquals("0", TemperatureConverter.format(-0.001, Locale.US));
    }
}
