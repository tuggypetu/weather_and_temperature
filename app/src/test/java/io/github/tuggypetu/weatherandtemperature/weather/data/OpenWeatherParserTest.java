package io.github.tuggypetu.weatherandtemperature.weather.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.List;

import io.github.tuggypetu.weatherandtemperature.testing.Fixtures;
import io.github.tuggypetu.weatherandtemperature.weather.model.CurrentConditions;
import io.github.tuggypetu.weatherandtemperature.weather.model.ForecastEntry;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition;

public class OpenWeatherParserTest {

    @Test
    public void parsesCurrentWeather() throws Exception {
        OpenWeatherParser.CurrentWeather weather =
                OpenWeatherParser.parseCurrent(Fixtures.read(Fixtures.CURRENT_LONDON));

        assertEquals("London, GB", weather.place.getDisplayName());
        assertEquals(51.5085, weather.place.latitude, 1e-9);
        assertEquals(-0.1257, weather.place.longitude, 1e-9);
        assertEquals(0, weather.timezoneOffset);

        CurrentConditions c = weather.conditions;
        assertEquals(Fixtures.NOW_SECONDS, c.time);
        assertEquals(11.3, c.temperature, 1e-9);
        assertEquals(10.42, c.feelsLike, 1e-9);
        assertEquals(82, c.humidity);
        assertEquals(1009, c.pressure);
        assertEquals(5.14, c.windSpeed, 1e-9);
        assertEquals(Integer.valueOf(230), c.windDirection);
        assertEquals(9.26, c.windGust, 1e-9);
        assertEquals(75, c.cloudCover);
        assertEquals(Integer.valueOf(10000), c.visibility);
        assertEquals(Fixtures.NOW_SECONDS - 4 * 3600 + 380, c.sunrise);
        assertEquals(Fixtures.NOW_SECONDS + 3 * 3600 + 3420, c.sunset);
        assertEquals(WeatherCondition.RAIN, c.condition);
        assertFalse(c.night);
        assertEquals("light rain", c.description);
    }

    @Test
    public void optionalFieldsMayBeMissing() throws Exception {
        String json = "{\"coord\":{\"lon\":2.35,\"lat\":48.85},"
                + "\"weather\":[{\"id\":800,\"description\":\"clear sky\",\"icon\":\"01n\"}],"
                + "\"main\":{\"temp\":-3.5},\"dt\":1700000000,\"timezone\":3600,\"name\":\"\"}";
        OpenWeatherParser.CurrentWeather weather = OpenWeatherParser.parseCurrent(json);

        assertFalse(weather.place.hasName());
        assertNull(weather.place.countryCode);
        assertEquals(3600, weather.timezoneOffset);
        CurrentConditions c = weather.conditions;
        assertEquals(-3.5, c.feelsLike, 1e-9);
        assertEquals(0, c.windSpeed, 0);
        assertNull(c.windDirection);
        assertNull(c.windGust);
        assertNull(c.visibility);
        assertEquals(0, c.sunrise);
        assertEquals(WeatherCondition.CLEAR, c.condition);
        assertTrue("01n is a night icon", c.night);
    }

    @Test
    public void parsesTheForecastInOrder() throws Exception {
        List<ForecastEntry> entries = OpenWeatherParser.parseForecast(Fixtures.read(Fixtures.FORECAST_LONDON));

        assertEquals(40, entries.size());
        ForecastEntry first = entries.get(0);
        assertEquals(Fixtures.NOW_SECONDS + 3 * 3600, first.time);
        assertEquals(12.0, first.temperature, 1e-9);
        assertEquals(11.6, first.minTemperature, 1e-9);
        assertEquals(12.4, first.maxTemperature, 1e-9);
        assertEquals(WeatherCondition.RAIN, first.condition);
        assertFalse(first.night);
        assertEquals(0.84, first.precipitationChance, 1e-9);
        assertTrue("18:00 is night (pod n)", entries.get(1).night);
        for (int i = 1; i < entries.size(); i++) {
            assertEquals(entries.get(i - 1).time + 3 * 3600, entries.get(i).time);
        }
    }

    @Test
    public void sortsUnorderedForecastsAndClampsProbabilities() throws Exception {
        String json = "{\"list\":["
                + "{\"dt\":2000,\"main\":{\"temp\":5},\"weather\":[{\"id\":600,\"icon\":\"13d\"}],\"pop\":1.4},"
                + "{\"dt\":1000,\"main\":{\"temp\":4},\"weather\":[{\"id\":800,\"icon\":\"01n\"}]}]}";
        List<ForecastEntry> entries = OpenWeatherParser.parseForecast(json);

        assertEquals(1000, entries.get(0).time);
        assertTrue("falls back to the icon without sys.pod", entries.get(0).night);
        assertEquals(0, entries.get(0).precipitationChance, 0);
        assertEquals(4, entries.get(0).minTemperature, 0);
        assertEquals(1, entries.get(1).precipitationChance, 0);
        assertEquals(WeatherCondition.SNOW, entries.get(1).condition);
    }

    @Test
    public void invalidJsonIsAnInvalidResponse() {
        assertInvalid("<html>Bad gateway</html>");
        assertInvalid("{}");
        assertInvalid("{\"coord\":{\"lon\":0,\"lat\":0},\"main\":{\"temp\":1},\"weather\":[]}");
    }

    private static void assertInvalid(String json) {
        try {
            OpenWeatherParser.parseCurrent(json);
            fail("Expected an exception for " + json);
        } catch (WeatherException e) {
            assertEquals(WeatherException.Reason.INVALID_RESPONSE, e.getReason());
        }
    }
}
