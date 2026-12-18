package io.github.tuggypetu.weatherandtemperature.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.tuggypetu.weatherandtemperature.weather.location.LocationProvider;

/** A location provider whose answer the test delivers by hand. */
public final class FakeLocationProvider implements LocationProvider {

    @Nullable
    private Callback pending;
    public int requests;
    public int cancellations;

    @Override
    public void requestLocation(@NonNull Callback callback) {
        requests++;
        pending = callback;
    }

    @Override
    public void cancel() {
        cancellations++;
        pending = null;
    }

    public boolean hasPendingRequest() {
        return pending != null;
    }

    public void deliverLocation(double latitude, double longitude) {
        Callback callback = take();
        callback.onLocation(latitude, longitude);
    }

    public void deliverFailure(@NonNull Failure failure) {
        Callback callback = take();
        callback.onFailure(failure);
    }

    @NonNull
    private Callback take() {
        Callback callback = pending;
        if (callback == null) {
            throw new IllegalStateException("No location request is pending");
        }
        pending = null;
        return callback;
    }
}
