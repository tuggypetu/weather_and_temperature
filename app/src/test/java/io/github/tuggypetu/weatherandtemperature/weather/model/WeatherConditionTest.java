package io.github.tuggypetu.weatherandtemperature.weather.model;

import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.CLEAR;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.CLOUDY;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.FOG;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.OVERCAST;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.PARTLY_CLOUDY;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.RAIN;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.SHOWERS;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.SNOW;
import static io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition.THUNDERSTORM;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WeatherConditionTest {

    @Test
    public void mapsOpenWeatherConditionGroups() {
        assertEquals(THUNDERSTORM, WeatherCondition.fromOpenWeatherId(200));
        assertEquals(THUNDERSTORM, WeatherCondition.fromOpenWeatherId(232));
        assertEquals(SHOWERS, WeatherCondition.fromOpenWeatherId(300));   // drizzle
        assertEquals(SHOWERS, WeatherCondition.fromOpenWeatherId(321));
        assertEquals(RAIN, WeatherCondition.fromOpenWeatherId(500));
        assertEquals(RAIN, WeatherCondition.fromOpenWeatherId(504));
        assertEquals(SNOW, WeatherCondition.fromOpenWeatherId(511));     // freezing rain
        assertEquals(SHOWERS, WeatherCondition.fromOpenWeatherId(520));
        assertEquals(SHOWERS, WeatherCondition.fromOpenWeatherId(531));
        assertEquals(SNOW, WeatherCondition.fromOpenWeatherId(600));
        assertEquals(SNOW, WeatherCondition.fromOpenWeatherId(622));
        assertEquals(FOG, WeatherCondition.fromOpenWeatherId(701));
        assertEquals(FOG, WeatherCondition.fromOpenWeatherId(741));
        assertEquals(CLEAR, WeatherCondition.fromOpenWeatherId(800));
        assertEquals(PARTLY_CLOUDY, WeatherCondition.fromOpenWeatherId(801));
        assertEquals(CLOUDY, WeatherCondition.fromOpenWeatherId(802));
        assertEquals(OVERCAST, WeatherCondition.fromOpenWeatherId(803));
        assertEquals(OVERCAST, WeatherCondition.fromOpenWeatherId(804));
    }

    @Test
    public void unknownIdsFallBackToCloudy() {
        assertEquals(CLOUDY, WeatherCondition.fromOpenWeatherId(0));
        assertEquals(CLOUDY, WeatherCondition.fromOpenWeatherId(999));
    }

    @Test
    public void onlySunnyConditionsHaveNightIcons() {
        assertTrue(CLEAR.hasNightVariant());
        assertTrue(PARTLY_CLOUDY.hasNightVariant());
        assertFalse(RAIN.hasNightVariant());
        assertFalse(OVERCAST.hasNightVariant());
    }
}
