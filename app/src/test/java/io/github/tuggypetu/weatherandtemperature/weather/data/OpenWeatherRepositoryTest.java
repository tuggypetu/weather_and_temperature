package io.github.tuggypetu.weatherandtemperature.weather.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

import io.github.tuggypetu.weatherandtemperature.testing.FakeHttpClient;
import io.github.tuggypetu.weatherandtemperature.testing.Fixtures;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

public class OpenWeatherRepositoryTest {

    private static final String WEATHER = "https://api.openweathermap.org/data/2.5/weather";
    private static final String FORECAST = "https://api.openweathermap.org/data/2.5/forecast";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private FakeHttpClient http;
    private WeatherCache cache;
    private OpenWeatherRepository repository;

    @Before
    public void setUp() {
        http = new FakeHttpClient()
                .respond(WEATHER, 200, Fixtures.read(Fixtures.CURRENT_LONDON))
                .respond(FORECAST, 200, Fixtures.read(Fixtures.FORECAST_LONDON));
        cache = new WeatherCache(new File(folder.getRoot(), "weather/last.json"));
        repository = new OpenWeatherRepository(new OpenWeatherApi(http, "key"), cache, () -> Fixtures.NOW_MILLIS);
    }

    @Test
    public void searchesByNameThenLoadsTheForecastForTheCoordinatesFound() throws Exception {
        WeatherReport report = repository.fetch(LocationQuery.forCity("London"));

        assertEquals(2, http.requestedUrls.size());
        assertTrue(http.requestedUrls.get(0).startsWith(WEATHER + "?q=London&"));
        assertTrue(http.requestedUrls.get(1).startsWith(FORECAST + "?lat=51.5085&lon=-0.1257&"));
        assertEquals("London, GB", report.place.getDisplayName());
        assertEquals(11.3, report.current.temperature, 1e-9);
        assertTrue(report.forecastAvailable);
        assertEquals(OpenWeatherRepository.HOURLY_STEPS, report.hourly.size());
        assertEquals(OpenWeatherRepository.DAILY_DAYS, report.daily.size());
        assertNotNull("the first day is today", report.today());
        assertEquals(Fixtures.NOW_MILLIS, report.fetchedAt);
    }

    @Test
    public void loadsCoordinatesDirectly() throws Exception {
        repository.fetch(LocationQuery.forCoordinates(51.51, -0.13));
        assertTrue(http.requestedUrls.get(0).startsWith(WEATHER + "?lat=51.5100&lon=-0.1300&"));
    }

    @Test
    public void keepsTheNameOfAChosenPlace() throws Exception {
        Place recent = new Place("My London", "gb", 51.5085, -0.1257);

        WeatherReport report = repository.fetch(LocationQuery.forPlace(recent));

        assertEquals("My London, GB", report.place.getDisplayName());
        assertEquals(51.5085, report.place.latitude, 1e-9);
    }

    @Test
    public void stillShowsCurrentWeatherWhenTheForecastFails() throws Exception {
        http.respond(FORECAST, 500, "oops");

        WeatherReport report = repository.fetch(LocationQuery.forCity("London"));

        assertFalse(report.forecastAvailable);
        assertTrue(report.hourly.isEmpty());
        assertTrue(report.daily.isEmpty());
        assertNull(report.today());
    }

    @Test
    public void currentWeatherErrorsAreThrown() {
        http.respond(WEATHER, 404, "{\"cod\":\"404\",\"message\":\"city not found\"}");
        try {
            repository.fetch(LocationQuery.forCity("Atlantis"));
            fail();
        } catch (WeatherException e) {
            assertEquals(WeatherException.Reason.NOT_FOUND, e.getReason());
        }
        assertNull("failures are not cached", repository.loadCached());
    }

    @Test
    public void emptyCityIsNotFoundWithoutARequest() {
        try {
            repository.fetch(LocationQuery.forCity("   "));
            fail();
        } catch (WeatherException e) {
            assertEquals(WeatherException.Reason.NOT_FOUND, e.getReason());
        }
        assertTrue(http.requestedUrls.isEmpty());
    }

    @Test
    public void cachesTheLastReport() throws Exception {
        assertNull(repository.loadCached());
        repository.fetch(LocationQuery.forPlace(new Place("My London", "GB", 51.5085, -0.1257)));

        // A new repository, e.g. after the app restarted.
        OpenWeatherRepository restarted = new OpenWeatherRepository(new OpenWeatherApi(new FakeHttpClient(), "key"),
                new WeatherCache(new File(folder.getRoot(), "weather/last.json")), () -> Fixtures.NOW_MILLIS + 60_000);
        WeatherReport cached = restarted.loadCached();

        assertNotNull(cached);
        assertEquals("My London, GB", cached.place.getDisplayName());
        assertEquals(11.3, cached.current.temperature, 1e-9);
        assertEquals(Fixtures.NOW_MILLIS, cached.fetchedAt);
        assertEquals(OpenWeatherRepository.DAILY_DAYS, cached.daily.size());

        restarted.clearCache();
        assertNull(restarted.loadCached());
    }

    @Test
    public void cachedReportsDropForecastStepsThatHavePassed() throws Exception {
        repository.fetch(LocationQuery.forCity("London"));
        long sixHoursLater = Fixtures.NOW_MILLIS + 6 * 3_600_000L;
        OpenWeatherRepository later = new OpenWeatherRepository(new OpenWeatherApi(http, "key"), cache, () -> sixHoursLater);

        WeatherReport cached = later.loadCached();

        assertNotNull(cached);
        // The 15:00 step ended at 18:00, the time of the first remaining step.
        assertEquals(Fixtures.NOW_SECONDS + 6 * 3600, cached.hourly.get(0).time);
    }
}
