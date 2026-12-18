package io.github.tuggypetu.weatherandtemperature.weather.ui;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.viewmodel.CreationExtras;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import io.github.tuggypetu.weatherandtemperature.AppContainer;
import io.github.tuggypetu.weatherandtemperature.WeatherApp;
import io.github.tuggypetu.weatherandtemperature.settings.AppSettings;
import io.github.tuggypetu.weatherandtemperature.weather.data.LocationQuery;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherException;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherRepository;
import io.github.tuggypetu.weatherandtemperature.weather.location.LocationProvider;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

/**
 * Loads weather reports for the weather screen. Every new request supersedes the previous
 * one: results of older requests are ignored. Work runs on a background executor; every
 * change of state happens on the main thread.
 */
public class WeatherViewModel extends ViewModel {

    public static final ViewModelProvider.Factory FACTORY = new ViewModelProvider.Factory() {
        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass, @NonNull CreationExtras extras) {
            WeatherApp app = (WeatherApp) extras.get(ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY);
            if (app == null) {
                throw new IllegalStateException("WeatherViewModel needs the application in its CreationExtras");
            }
            AppContainer container = app.getContainer();
            return (T) new WeatherViewModel(container.getWeatherRepository(), container.getLocationProvider(),
                    container.getSettings(), container.getBackgroundExecutor(), ContextCompat.getMainExecutor(app));
        }
    };

    private final WeatherRepository repository;
    private final LocationProvider locationProvider;
    private final AppSettings settings;
    private final Executor executor;
    private final Executor mainThread;

    private final MutableLiveData<WeatherUiState> state = new MutableLiveData<>();
    private final AtomicInteger generation = new AtomicInteger();
    private final AtomicLong messageIds = new AtomicLong();

    // Only read and written on the main thread.
    @Nullable
    private WeatherReport report;
    /** The last request, repeated by "Try again". */
    @Nullable
    private LocationQuery lastQuery;
    private boolean lastQueryAddsToRecents;

    /**
     * @param executor   runs the network and disk work
     * @param mainThread runs on the main thread; results are delivered through it
     */
    public WeatherViewModel(@NonNull WeatherRepository repository, @NonNull LocationProvider locationProvider,
                            @NonNull AppSettings settings, @NonNull Executor executor,
                            @NonNull Executor mainThread) {
        this.repository = repository;
        this.locationProvider = locationProvider;
        this.settings = settings;
        this.executor = executor;
        this.mainThread = mainThread;
        start();
    }

    @NonNull
    public LiveData<WeatherUiState> getState() {
        return state;
    }

    /** Shows the last report straight away, then refreshes the last viewed place. */
    private void start() {
        Place lastPlace = settings.getLastPlace();
        LocationQuery query = lastPlace == null ? null : LocationQuery.forPlace(lastPlace);
        lastQuery = query;
        int request = generation.incrementAndGet();
        state.setValue(new WeatherUiState(null, query != null, null));
        executor.execute(() -> {
            WeatherReport cached = repository.loadCached();
            onMainThread(request, () -> {
                if (cached != null) {
                    report = cached;
                }
                state.setValue(new WeatherUiState(report, query != null, null));
            });
            if (query != null && request == generation.get()) {
                fetch(query, request, false);
            }
        });
    }

    /** Searches for a city by name, e.g. "Paris" or "Paris, FR". */
    @MainThread
    public void search(@NonNull String cityName) {
        String trimmed = cityName.trim();
        if (!trimmed.isEmpty()) {
            load(LocationQuery.forCity(trimmed), true);
        }
    }

    /** Loads one of the recent searches. */
    @MainThread
    public void selectPlace(@NonNull Place place) {
        load(LocationQuery.forPlace(place), true);
    }

    /** Reloads the place on screen (pull to refresh). */
    @MainThread
    public void refresh() {
        WeatherReport current = report;
        if (current != null) {
            load(LocationQuery.forPlace(current.place), false);
        } else if (lastQuery != null) {
            retry();
        } else {
            state.setValue(new WeatherUiState(null, false, null));
        }
    }

    /** Repeats the last request after an error. */
    @MainThread
    public void retry() {
        LocationQuery query = lastQuery;
        if (query != null) {
            load(query, lastQueryAddsToRecents);
        }
    }

    /** Loads the weather at the device's location. The caller must hold the location permission. */
    @MainThread
    public void useDeviceLocation() {
        int request = generation.incrementAndGet();
        state.setValue(new WeatherUiState(report, true, null));
        locationProvider.requestLocation(new LocationProvider.Callback() {
            @Override
            public void onLocation(double latitude, double longitude) {
                if (request != generation.get()) {
                    return;
                }
                // Round to two decimals (about 1 km): plenty for the weather, kinder to privacy.
                LocationQuery query = LocationQuery.forCoordinates(round2(latitude), round2(longitude));
                lastQuery = query;
                lastQueryAddsToRecents = false;
                executor.execute(() -> fetch(query, request, false));
            }

            @Override
            public void onFailure(@NonNull LocationProvider.Failure failure) {
                if (request != generation.get()) {
                    return;
                }
                state.setValue(new WeatherUiState(report, false,
                        WeatherUiState.Message.location(messageIds.incrementAndGet(), failure)));
            }
        });
    }

    @MainThread
    private void load(@NonNull LocationQuery query, boolean addToRecents) {
        locationProvider.cancel();
        lastQuery = query;
        lastQueryAddsToRecents = addToRecents;
        int request = generation.incrementAndGet();
        state.setValue(new WeatherUiState(report, true, null));
        executor.execute(() -> fetch(query, request, addToRecents));
    }

    @WorkerThread
    private void fetch(@NonNull LocationQuery query, int request, boolean addToRecents) {
        WeatherReport result;
        try {
            result = repository.fetch(query);
        } catch (WeatherException e) {
            WeatherException.Reason reason = e.getReason();
            onMainThread(request, () -> state.setValue(new WeatherUiState(report, false,
                    WeatherUiState.Message.weather(messageIds.incrementAndGet(), reason))));
            return;
        }
        onMainThread(request, () -> {
            report = result;
            settings.setLastPlace(result.place);
            if (addToRecents) {
                settings.addRecentPlace(result.place);
            }
            state.setValue(new WeatherUiState(result, false, null));
        });
    }

    /**
     * Runs the update on the main thread, unless a newer request has started by then (checked
     * on the main thread, so a slow result can never overwrite a newer state).
     */
    private void onMainThread(int request, @NonNull Runnable update) {
        mainThread.execute(() -> {
            if (request == generation.get()) {
                update.run();
            }
        });
    }

    /** Forgets the report on screen, e.g. after the user cleared their history. */
    @MainThread
    public void clearReport() {
        generation.incrementAndGet();
        locationProvider.cancel();
        report = null;
        lastQuery = null;
        state.setValue(new WeatherUiState(null, false, null));
    }

    @Override
    protected void onCleared() {
        generation.incrementAndGet();
        locationProvider.cancel();
    }

    static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
