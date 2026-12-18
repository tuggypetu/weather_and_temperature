package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.tuggypetu.weatherandtemperature.weather.model.Place;

/** What to load the weather for: a city name, or coordinates (optionally with a known name). */
public final class LocationQuery {

    @Nullable
    public final String cityName;
    public final double latitude;
    public final double longitude;
    /** A place chosen earlier (e.g. a recent search); its name is shown instead of the API's. */
    @Nullable
    public final Place place;

    private LocationQuery(@Nullable String cityName, double latitude, double longitude, @Nullable Place place) {
        this.cityName = cityName;
        this.latitude = latitude;
        this.longitude = longitude;
        this.place = place;
    }

    @NonNull
    public static LocationQuery forCity(@NonNull String cityName) {
        return new LocationQuery(cityName.trim(), Double.NaN, Double.NaN, null);
    }

    @NonNull
    public static LocationQuery forCoordinates(double latitude, double longitude) {
        return new LocationQuery(null, latitude, longitude, null);
    }

    @NonNull
    public static LocationQuery forPlace(@NonNull Place place) {
        return new LocationQuery(null, place.latitude, place.longitude, place.hasName() ? place : null);
    }

    public boolean hasCoordinates() {
        return cityName == null;
    }

    @NonNull
    @Override
    public String toString() {
        return hasCoordinates() ? "LocationQuery{" + latitude + "," + longitude + "}" : "LocationQuery{" + cityName + "}";
    }
}
