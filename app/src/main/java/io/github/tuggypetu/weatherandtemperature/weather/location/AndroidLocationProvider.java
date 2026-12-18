package io.github.tuggypetu.weatherandtemperature.weather.location;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link LocationProvider} using the platform {@link LocationManager}, so the app works without
 * Google Play services. Only the coarse (approximate) location permission is used.
 */
public final class AndroidLocationProvider implements LocationProvider {

    /** A last known location younger than this is good enough for the weather. */
    private static final long MAX_LAST_KNOWN_AGE_NANOS = 30L * 60L * 1_000_000_000L;

    private final Context context;
    @Nullable
    private CancellationSignal pending;

    public AndroidLocationProvider(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    @SuppressLint("MissingPermission") // Checked by hasLocationPermission().
    @Override
    public void requestLocation(@NonNull Callback callback) {
        cancel();
        if (!hasLocationPermission()) {
            callback.onFailure(Failure.PERMISSION_DENIED);
            return;
        }
        LocationManager manager = ContextCompat.getSystemService(context, LocationManager.class);
        if (manager == null) {
            callback.onFailure(Failure.UNAVAILABLE);
            return;
        }
        if (!LocationManagerCompat.isLocationEnabled(manager)) {
            callback.onFailure(Failure.LOCATION_DISABLED);
            return;
        }

        try {
            Location recent = recentLastKnownLocation(manager);
            if (recent != null) {
                callback.onLocation(recent.getLatitude(), recent.getLongitude());
                return;
            }
            String provider = firstEnabledProvider(manager);
            if (provider == null) {
                callback.onFailure(Failure.UNAVAILABLE);
                return;
            }
            CancellationSignal signal = new CancellationSignal();
            pending = signal;
            LocationManagerCompat.getCurrentLocation(manager, provider, signal,
                    ContextCompat.getMainExecutor(context), location -> {
                        if (signal.isCanceled()) {
                            return;
                        }
                        pending = null;
                        if (location != null) {
                            callback.onLocation(location.getLatitude(), location.getLongitude());
                        } else {
                            callback.onFailure(Failure.UNAVAILABLE);
                        }
                    });
        } catch (SecurityException e) {
            callback.onFailure(Failure.PERMISSION_DENIED);
        } catch (IllegalArgumentException e) {
            callback.onFailure(Failure.UNAVAILABLE);
        }
    }

    @Override
    public void cancel() {
        if (pending != null) {
            pending.cancel();
            pending = null;
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    @Nullable
    private static Location recentLastKnownLocation(@NonNull LocationManager manager) {
        Location best = null;
        long now = SystemClock.elapsedRealtimeNanos();
        for (String provider : manager.getProviders(true)) {
            Location location;
            try {
                location = manager.getLastKnownLocation(provider);
            } catch (SecurityException | IllegalArgumentException e) {
                continue;
            }
            if (location == null || now - location.getElapsedRealtimeNanos() > MAX_LAST_KNOWN_AGE_NANOS) {
                continue;
            }
            if (best == null || location.getElapsedRealtimeNanos() > best.getElapsedRealtimeNanos()) {
                best = location;
            }
        }
        return best;
    }

    @Nullable
    private static String firstEnabledProvider(@NonNull LocationManager manager) {
        List<String> candidates = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // From Android 12, apps with approximate location can use every provider.
            candidates.add(LocationManager.FUSED_PROVIDER);
            candidates.add(LocationManager.NETWORK_PROVIDER);
            candidates.add(LocationManager.GPS_PROVIDER);
        } else {
            candidates.add(LocationManager.NETWORK_PROVIDER);
        }
        for (String provider : candidates) {
            try {
                if (manager.isProviderEnabled(provider)) {
                    return provider;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                // Provider not present on this device.
            }
        }
        return null;
    }
}
