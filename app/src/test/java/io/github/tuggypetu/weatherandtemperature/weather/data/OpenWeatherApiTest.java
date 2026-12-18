package io.github.tuggypetu.weatherandtemperature.weather.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.Locale;

import io.github.tuggypetu.weatherandtemperature.testing.FakeHttpClient;

public class OpenWeatherApiTest {

    private static final String BASE = "https://api.openweathermap.org/data/2.5/";

    private Locale defaultLocale;
    private FakeHttpClient http;
    private OpenWeatherApi api;

    @Before
    public void setUp() {
        defaultLocale = Locale.getDefault();
        http = new FakeHttpClient();
        api = new OpenWeatherApi(http, " test-key ");
    }

    @After
    public void tearDown() {
        Locale.setDefault(defaultLocale);
    }

    @Test
    public void citySearchIsUrlEncoded() throws Exception {
        http.respond(BASE, 200, "{}");

        api.fetchCurrentByCity("  São Paulo, BR ");

        assertEquals(BASE + "weather?q=S%C3%A3o+Paulo%2C+BR&units=metric&appid=test-key",
                http.requestedUrls.get(0));
    }

    @Test
    public void coordinatesAlwaysUseADecimalPoint() throws Exception {
        Locale.setDefault(Locale.GERMANY); // would format 51.5085 as "51,5085"
        http.respond(BASE, 200, "{}");

        api.fetchForecastByCoordinates(51.50853, -0.12574);
        api.fetchCurrentByCoordinates(-33.92584, 18.42322);

        assertEquals(BASE + "forecast?lat=51.5085&lon=-0.1257&units=metric&appid=test-key",
                http.requestedUrls.get(0));
        assertEquals(BASE + "weather?lat=-33.9258&lon=18.4232&units=metric&appid=test-key",
                http.requestedUrls.get(1));
    }

    @Test
    public void usesHttpsOnly() throws Exception {
        http.respond(BASE, 200, "{}");
        api.fetchCurrentByCity("Oslo");
        assertTrue(http.requestedUrls.get(0).startsWith("https://"));
    }

    @Test
    public void returnsTheBodyOfSuccessfulResponses() throws Exception {
        http.respond(BASE + "weather", 200, "{\"name\":\"Oslo\"}");
        assertEquals("{\"name\":\"Oslo\"}", api.fetchCurrentByCity("Oslo"));
    }

    @Test
    public void mapsHttpErrorsToReasons() {
        assertReason(400, WeatherException.Reason.NOT_FOUND);
        assertReason(404, WeatherException.Reason.NOT_FOUND);
        assertReason(401, WeatherException.Reason.INVALID_API_KEY);
        assertReason(403, WeatherException.Reason.INVALID_API_KEY);
        assertReason(429, WeatherException.Reason.RATE_LIMITED);
        assertReason(500, WeatherException.Reason.SERVER);
        assertReason(503, WeatherException.Reason.SERVER);
    }

    @Test
    public void networkFailuresAreReported() {
        http.fail(BASE, new IOException("timeout"));
        try {
            api.fetchCurrentByCity("Oslo");
            fail();
        } catch (WeatherException e) {
            assertEquals(WeatherException.Reason.NETWORK, e.getReason());
        }
    }

    @Test
    public void missingKeyFailsWithoutARequest() {
        OpenWeatherApi keyless = new OpenWeatherApi(http, "   ");
        try {
            keyless.fetchCurrentByCity("Oslo");
            fail();
        } catch (WeatherException e) {
            assertEquals(WeatherException.Reason.MISSING_API_KEY, e.getReason());
        }
        assertTrue(http.requestedUrls.isEmpty());
    }

    private void assertReason(int status, WeatherException.Reason expected) {
        FakeHttpClient client = new FakeHttpClient().respond(BASE, status, "{\"cod\":" + status + "}");
        try {
            new OpenWeatherApi(client, "key").fetchCurrentByCity("Oslo");
            fail("HTTP " + status + " should fail");
        } catch (WeatherException e) {
            assertEquals("HTTP " + status, expected, e.getReason());
        }
    }
}
