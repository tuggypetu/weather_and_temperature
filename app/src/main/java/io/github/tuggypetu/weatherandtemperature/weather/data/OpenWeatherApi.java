package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Calls the free OpenWeather endpoints: current weather and the 5 day / 3 hour forecast.
 * All requests use HTTPS and metric units; conversion happens in the app.
 *
 * @see <a href="https://openweathermap.org/current">Current weather data</a>
 * @see <a href="https://openweathermap.org/forecast5">5 day weather forecast</a>
 */
public final class OpenWeatherApi {

    @VisibleForTesting
    static final String BASE_URL = "https://api.openweathermap.org/data/2.5/";

    private final HttpClient httpClient;
    private final String apiKey;

    public OpenWeatherApi(@NonNull HttpClient httpClient, @NonNull String apiKey) {
        this.httpClient = httpClient;
        this.apiKey = apiKey.trim();
    }

    /** Current weather for a city name such as "London" or "Paris, FR". Returns the raw JSON. */
    @NonNull
    public String fetchCurrentByCity(@NonNull String city) throws WeatherException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("q", city.trim());
        return execute(buildUrl("weather", params));
    }

    /** Current weather at the given coordinates. Returns the raw JSON. */
    @NonNull
    public String fetchCurrentByCoordinates(double latitude, double longitude) throws WeatherException {
        return execute(buildUrl("weather", coordinates(latitude, longitude)));
    }

    /** The 5 day / 3 hour forecast at the given coordinates. Returns the raw JSON. */
    @NonNull
    public String fetchForecastByCoordinates(double latitude, double longitude) throws WeatherException {
        return execute(buildUrl("forecast", coordinates(latitude, longitude)));
    }

    private static Map<String, String> coordinates(double latitude, double longitude) {
        Map<String, String> params = new LinkedHashMap<>();
        // Locale.ROOT: always use '.' as the decimal separator, whatever the device language.
        params.put("lat", String.format(Locale.ROOT, "%.4f", latitude));
        params.put("lon", String.format(Locale.ROOT, "%.4f", longitude));
        return params;
    }

    @VisibleForTesting
    String buildUrl(@NonNull String endpoint, @NonNull Map<String, String> params) {
        StringBuilder url = new StringBuilder(BASE_URL).append(endpoint).append('?');
        for (Map.Entry<String, String> param : params.entrySet()) {
            url.append(encode(param.getKey())).append('=').append(encode(param.getValue())).append('&');
        }
        url.append("units=metric&appid=").append(encode(apiKey));
        return url.toString();
    }

    @NonNull
    private String execute(@NonNull String url) throws WeatherException {
        if (apiKey.isEmpty()) {
            throw new WeatherException(WeatherException.Reason.MISSING_API_KEY);
        }
        HttpClient.Response response;
        try {
            response = httpClient.get(url);
        } catch (IOException e) {
            throw new WeatherException(WeatherException.Reason.NETWORK, e.getMessage(), e);
        }
        int status = response.statusCode;
        if (status >= 200 && status < 300) {
            return response.body;
        }
        String message = "HTTP " + status;
        if (status == 400 || status == 404) {
            throw new WeatherException(WeatherException.Reason.NOT_FOUND, message, null);
        }
        if (status == 401 || status == 403) {
            throw new WeatherException(WeatherException.Reason.INVALID_API_KEY, message, null);
        }
        if (status == 429) {
            throw new WeatherException(WeatherException.Reason.RATE_LIMITED, message, null);
        }
        throw new WeatherException(WeatherException.Reason.SERVER, message, null);
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError("UTF-8 is always supported", e);
        }
    }
}
