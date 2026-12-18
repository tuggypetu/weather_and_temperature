package io.github.tuggypetu.weatherandtemperature.weather.location;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;

/** Provides the device's approximate location on request. */
public interface LocationProvider {

    enum Failure {
        /** The location permission has not been granted. */
        PERMISSION_DENIED,
        /** Location services are switched off. */
        LOCATION_DISABLED,
        /** No location could be determined (no provider, timeout...). */
        UNAVAILABLE
    }

    interface Callback {
        void onLocation(double latitude, double longitude);

        void onFailure(@NonNull Failure failure);
    }

    /** Requests a single location. The callback runs on the main thread, at most once. */
    @MainThread
    void requestLocation(@NonNull Callback callback);

    /** Cancels a pending request; its callback will not be called. */
    @MainThread
    void cancel();
}
