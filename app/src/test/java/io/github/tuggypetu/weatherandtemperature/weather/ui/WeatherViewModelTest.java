package io.github.tuggypetu.weatherandtemperature.weather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import androidx.core.content.ContextCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

import io.github.tuggypetu.weatherandtemperature.settings.AppSettings;
import io.github.tuggypetu.weatherandtemperature.testing.FakeLocationProvider;
import io.github.tuggypetu.weatherandtemperature.testing.FakeWeatherRepository;
import io.github.tuggypetu.weatherandtemperature.testing.SampleWeather;
import io.github.tuggypetu.weatherandtemperature.testing.TestApp;
import io.github.tuggypetu.weatherandtemperature.weather.data.LocationQuery;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherException;
import io.github.tuggypetu.weatherandtemperature.weather.location.LocationProvider;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

@RunWith(AndroidJUnit4.class)
public class WeatherViewModelTest {

    private final WeatherReport lisbon = SampleWeather.lisbonAfternoon();
    private final List<Runnable> queued = new ArrayList<>();
    private FakeWeatherRepository repository;
    private FakeLocationProvider location;
    private AppSettings settings;

    @Before
    public void setUp() {
        repository = new FakeWeatherRepository(lisbon);
        location = new FakeLocationProvider();
        settings = TestApp.settings();
    }

    private WeatherViewModel viewModel(Executor executor) {
        return new WeatherViewModel(repository, location, settings, executor,
                ContextCompat.getMainExecutor(TestApp.app()));
    }

    private WeatherViewModel viewModel() {
        return viewModel(Runnable::run);
    }

    private static WeatherUiState state(WeatherViewModel viewModel) {
        TestApp.idle();
        WeatherUiState state = viewModel.getState().getValue();
        assertNotNull(state);
        return state;
    }

    private void runQueued(int index) {
        queued.remove(index).run();
    }

    @Test
    public void startsEmptyWithoutHistory() {
        WeatherUiState state = state(viewModel());

        assertNull(state.report);
        assertFalse(state.loading);
        assertNull(state.message);
        assertTrue(repository.queries.isEmpty());
    }

    @Test
    public void refreshesTheLastPlaceOnStart() {
        settings.setLastPlace(SampleWeather.LISBON);
        WeatherViewModel viewModel = viewModel(queued::add);

        assertTrue("loading while the cache is read", state(viewModel).loading);
        runQueued(0);

        WeatherUiState state = state(viewModel);
        assertSame(lisbon, state.report);
        assertFalse(state.loading);
        assertEquals(SampleWeather.LISBON, repository.queries.get(0).place);
    }

    @Test
    public void keepsShowingTheCachedReportWhenOffline() {
        settings.setLastPlace(SampleWeather.TOKYO);
        WeatherReport cached = SampleWeather.tokyoNight();
        repository.cached = cached;
        repository.error = WeatherException.Reason.NETWORK;

        WeatherUiState state = state(viewModel());

        assertSame(cached, state.report);
        assertFalse(state.loading);
        assertNotNull(state.message);
        assertEquals(WeatherException.Reason.NETWORK, state.message.weatherError);
        assertFalse(state.showsFullScreenError());
    }

    @Test
    public void searchShowsTheReportAndRemembersThePlace() {
        WeatherViewModel viewModel = viewModel();

        viewModel.search("  Lisbon ");

        WeatherUiState state = state(viewModel);
        assertSame(lisbon, state.report);
        assertEquals("Lisbon", repository.queries.get(0).cityName);
        assertEquals(lisbon.place, settings.getLastPlace());
        assertEquals(lisbon.place, settings.getRecentPlaces().get(0));
    }

    @Test
    public void blankSearchesAreIgnored() {
        WeatherViewModel viewModel = viewModel();
        viewModel.search("   ");
        assertTrue(repository.queries.isEmpty());
    }

    @Test
    public void errorsWithNothingToShowFillTheScreen() {
        repository.error = WeatherException.Reason.NOT_FOUND;
        WeatherViewModel viewModel = viewModel();

        viewModel.search("Atlantis");

        WeatherUiState state = state(viewModel);
        assertTrue(state.showsFullScreenError());
        assertEquals(WeatherException.Reason.NOT_FOUND, state.message.weatherError);
        assertTrue(settings.getRecentPlaces().isEmpty());
    }

    @Test
    public void errorsKeepTheReportOnScreen() {
        WeatherViewModel viewModel = viewModel();
        viewModel.search("Lisbon");
        TestApp.idle();
        repository.error = WeatherException.Reason.RATE_LIMITED;

        viewModel.refresh();

        WeatherUiState state = state(viewModel);
        assertSame(lisbon, state.report);
        assertFalse(state.showsFullScreenError());
        assertEquals(WeatherException.Reason.RATE_LIMITED, state.message.weatherError);
    }

    @Test
    public void eachErrorHasItsOwnMessageId() {
        repository.error = WeatherException.Reason.SERVER;
        WeatherViewModel viewModel = viewModel();
        viewModel.search("Lisbon");
        long first = state(viewModel).message.id;

        viewModel.retry();

        assertTrue(state(viewModel).message.id != first);
    }

    @Test
    public void retryRepeatsTheLastSearch() {
        repository.error = WeatherException.Reason.NETWORK;
        WeatherViewModel viewModel = viewModel();
        viewModel.search("Lisbon");
        repository.error = null;

        viewModel.retry();

        WeatherUiState state = state(viewModel);
        assertSame(lisbon, state.report);
        assertEquals(2, repository.queries.size());
        assertEquals("Lisbon", repository.queries.get(1).cityName);
        assertEquals("a retried search is still a search", lisbon.place, settings.getRecentPlaces().get(0));
    }

    @Test
    public void deviceLocationIsRoundedToAboutOneKilometre() {
        WeatherViewModel viewModel = viewModel();

        viewModel.useDeviceLocation();
        assertTrue(state(viewModel).loading);
        location.deliverLocation(51.508_53, -0.125_74);

        LocationQuery query = repository.queries.get(0);
        assertTrue(query.hasCoordinates());
        assertEquals(51.51, query.latitude, 1e-9);
        assertEquals(-0.13, query.longitude, 1e-9);
        assertSame(lisbon, state(viewModel).report);
        assertTrue("locations are not search history", settings.getRecentPlaces().isEmpty());
        assertEquals(lisbon.place, settings.getLastPlace());
    }

    @Test
    public void locationFailuresAreReported() {
        WeatherViewModel viewModel = viewModel();

        viewModel.useDeviceLocation();
        location.deliverFailure(LocationProvider.Failure.LOCATION_DISABLED);

        WeatherUiState state = state(viewModel);
        assertFalse(state.loading);
        assertEquals(LocationProvider.Failure.LOCATION_DISABLED, state.message.locationFailure);
        assertFalse(state.showsFullScreenError());
        assertTrue(repository.queries.isEmpty());
    }

    @Test
    public void searchingCancelsAPendingLocationRequest() {
        WeatherViewModel viewModel = viewModel();
        viewModel.useDeviceLocation();

        viewModel.search("Lisbon");

        assertFalse(location.hasPendingRequest());
        assertTrue(location.cancellations > 0);
    }

    @Test
    public void onlyTheNewestRequestIsShown() {
        WeatherViewModel viewModel = viewModel(queued::add);
        runQueued(0); // start(): nothing to load
        viewModel.search("Tokyo");
        viewModel.search("Lisbon");

        runQueued(0); // the Tokyo search finishes last-but-one: ignored
        assertNull(state(viewModel).report);
        assertTrue(state(viewModel).loading);

        runQueued(0);
        assertSame(lisbon, state(viewModel).report);
        assertFalse(state(viewModel).loading);
        assertEquals(1, settings.getRecentPlaces().size());
    }

    @Test
    public void lateResultsCannotUndoANewerState() {
        WeatherViewModel viewModel = viewModel();
        viewModel.search("Lisbon"); // finished on the background thread, not yet delivered

        viewModel.useDeviceLocation();

        WeatherUiState state = state(viewModel);
        assertTrue("still waiting for the location", state.loading);
        assertNull(state.report);
    }

    @Test
    public void clearReportForgetsTheReport() {
        WeatherViewModel viewModel = viewModel();
        viewModel.search("Lisbon");

        viewModel.clearReport();

        WeatherUiState state = state(viewModel);
        assertNull(state.report);
        assertFalse(state.loading);
        assertNull(state.message);
    }
}
