package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A failure to load weather data, with a reason the UI can explain to the user. */
public class WeatherException extends Exception {

    public enum Reason {
        /** No connection, DNS failure, timeout... */
        NETWORK,
        /** The city could not be found. */
        NOT_FOUND,
        /** The API rejected the key (HTTP 401). */
        INVALID_API_KEY,
        /** The app was built without an API key. */
        MISSING_API_KEY,
        /** Too many requests (HTTP 429). */
        RATE_LIMITED,
        /** The service returned an unexpected error. */
        SERVER,
        /** The response could not be parsed. */
        INVALID_RESPONSE
    }

    @NonNull
    private final Reason reason;

    public WeatherException(@NonNull Reason reason) {
        this(reason, null, null);
    }

    public WeatherException(@NonNull Reason reason, @Nullable String message, @Nullable Throwable cause) {
        super(message != null ? message : reason.name(), cause);
        this.reason = reason;
    }

    @NonNull
    public Reason getReason() {
        return reason;
    }
}
