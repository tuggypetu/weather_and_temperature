package io.github.tuggypetu.weatherandtemperature.weather.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherException;
import io.github.tuggypetu.weatherandtemperature.weather.location.LocationProvider;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

/** Immutable state of the weather screen. */
public final class WeatherUiState {

    /** A problem to tell the user about. Each message has a unique id so it is shown once. */
    public static final class Message {
        public final long id;
        @Nullable
        public final WeatherException.Reason weatherError;
        @Nullable
        public final LocationProvider.Failure locationFailure;

        private Message(long id, @Nullable WeatherException.Reason weatherError,
                        @Nullable LocationProvider.Failure locationFailure) {
            this.id = id;
            this.weatherError = weatherError;
            this.locationFailure = locationFailure;
        }

        @NonNull
        static Message weather(long id, @NonNull WeatherException.Reason reason) {
            return new Message(id, reason, null);
        }

        @NonNull
        static Message location(long id, @NonNull LocationProvider.Failure failure) {
            return new Message(id, null, failure);
        }
    }

    /** The report on screen, possibly from an earlier session while a refresh is running. */
    @Nullable
    public final WeatherReport report;
    public final boolean loading;
    @Nullable
    public final Message message;

    WeatherUiState(@Nullable WeatherReport report, boolean loading, @Nullable Message message) {
        this.report = report;
        this.loading = loading;
        this.message = message;
    }

    /** Whether a weather error should replace the content (there is nothing else to show). */
    public boolean showsFullScreenError() {
        return report == null && !loading && message != null && message.weatherError != null;
    }
}
