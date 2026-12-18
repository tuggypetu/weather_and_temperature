package io.github.tuggypetu.weatherandtemperature.settings;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class WindSpeedUnitTest {

    @Test
    public void convertsFromMetresPerSecond() {
        assertEquals(36, WindSpeedUnit.KILOMETRES_PER_HOUR.fromMetresPerSecond(10), 1e-9);
        assertEquals(10, WindSpeedUnit.METRES_PER_SECOND.fromMetresPerSecond(10), 1e-9);
        assertEquals(22.369, WindSpeedUnit.MILES_PER_HOUR.fromMetresPerSecond(10), 1e-3);
        assertEquals(19.438, WindSpeedUnit.KNOTS.fromMetresPerSecond(10), 1e-3);
    }

    @Test
    public void readsPreferenceValues() {
        for (WindSpeedUnit unit : WindSpeedUnit.values()) {
            assertEquals(unit, WindSpeedUnit.fromPreference(unit.getPreferenceValue()));
        }
    }

    @Test
    public void defaultsToKilometresPerHour() {
        assertEquals(WindSpeedUnit.KILOMETRES_PER_HOUR, WindSpeedUnit.fromPreference(null));
        assertEquals(WindSpeedUnit.KILOMETRES_PER_HOUR, WindSpeedUnit.fromPreference("furlongs per fortnight"));
    }
}
