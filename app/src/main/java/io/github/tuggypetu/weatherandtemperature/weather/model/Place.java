package io.github.tuggypetu.weatherandtemperature.weather.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;
import java.util.Objects;

/** A named location with coordinates, e.g. "Lisbon, PT". */
public final class Place {

    @NonNull
    public final String name;
    @Nullable
    public final String countryCode;
    public final double latitude;
    public final double longitude;

    public Place(@NonNull String name, @Nullable String countryCode, double latitude, double longitude) {
        this.name = name.trim();
        this.countryCode = countryCode == null || countryCode.trim().isEmpty()
                ? null : countryCode.trim().toUpperCase(Locale.ROOT);
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** Returns "Name, CC", or just the name when the country is unknown. Empty when unnamed. */
    @NonNull
    public String getDisplayName() {
        if (name.isEmpty()) {
            return "";
        }
        return countryCode == null ? name : name + ", " + countryCode;
    }

    public boolean hasName() {
        return !name.isEmpty();
    }

    /** True when both places refer to the same named location (case-insensitive). */
    public boolean isSameAs(@Nullable Place other) {
        return other != null && getDisplayName().equalsIgnoreCase(other.getDisplayName());
    }

    @NonNull
    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("name", name);
        if (countryCode != null) {
            json.put("country", countryCode);
        }
        json.put("lat", latitude);
        json.put("lon", longitude);
        return json;
    }

    @NonNull
    public static Place fromJson(@NonNull JSONObject json) throws JSONException {
        String country = json.optString("country", "");
        return new Place(json.optString("name", ""), country.isEmpty() ? null : country,
                json.getDouble("lat"), json.getDouble("lon"));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Place)) return false;
        Place place = (Place) o;
        return Double.compare(place.latitude, latitude) == 0
                && Double.compare(place.longitude, longitude) == 0
                && name.equals(place.name)
                && Objects.equals(countryCode, place.countryCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, countryCode, latitude, longitude);
    }

    @NonNull
    @Override
    public String toString() {
        return "Place{" + getDisplayName() + " @ " + latitude + "," + longitude + "}";
    }
}
