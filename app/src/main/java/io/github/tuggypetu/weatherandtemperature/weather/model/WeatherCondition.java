package io.github.tuggypetu.weatherandtemperature.weather.model;

/**
 * Simplified weather conditions shown by the app. They are declared from least to most
 * significant, which is used to pick a representative condition for a whole day.
 */
public enum WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    OVERCAST,
    FOG,
    SHOWERS,
    RAIN,
    SNOW,
    THUNDERSTORM;

    /**
     * Maps an OpenWeather condition id to a condition.
     *
     * @see <a href="https://openweathermap.org/weather-conditions">OpenWeather condition codes</a>
     */
    public static WeatherCondition fromOpenWeatherId(int id) {
        if (id >= 200 && id < 300) return THUNDERSTORM;
        if (id >= 300 && id < 400) return SHOWERS;      // drizzle
        if (id == 511) return SNOW;                     // freezing rain
        if (id >= 520 && id < 600) return SHOWERS;      // shower rain
        if (id >= 500 && id < 600) return RAIN;
        if (id >= 600 && id < 700) return SNOW;
        if (id >= 700 && id < 800) return FOG;          // mist, haze, dust, fog...
        if (id == 800) return CLEAR;
        if (id == 801) return PARTLY_CLOUDY;
        if (id == 802) return CLOUDY;
        if (id > 802 && id < 900) return OVERCAST;
        return CLOUDY;
    }

    /** Whether the condition has a distinct night-time icon (sun vs. moon). */
    public boolean hasNightVariant() {
        return this == CLEAR || this == PARTLY_CLOUDY;
    }
}
