package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import io.github.tuggypetu.weatherandtemperature.weather.model.Place;

/** Stores the raw responses of the last successful download in a single file. */
public final class WeatherCache {

    /** The raw data of one download. */
    public static final class Entry {
        @NonNull
        public final String currentJson;
        @Nullable
        public final String forecastJson;
        public final long fetchedAt;
        @Nullable
        public final Place place;

        public Entry(@NonNull String currentJson, @Nullable String forecastJson, long fetchedAt,
                     @Nullable Place place) {
            this.currentJson = currentJson;
            this.forecastJson = forecastJson;
            this.fetchedAt = fetchedAt;
            this.place = place;
        }
    }

    private final File file;

    public WeatherCache(@NonNull File file) {
        this.file = file;
    }

    @WorkerThread
    public synchronized void save(@NonNull Entry entry) {
        try {
            JSONObject json = new JSONObject();
            json.put("current", entry.currentJson);
            if (entry.forecastJson != null) {
                json.put("forecast", entry.forecastJson);
            }
            json.put("fetchedAt", entry.fetchedAt);
            if (entry.place != null) {
                json.put("place", entry.place.toJson());
            }
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                return;
            }
            File temp = new File(file.getPath() + ".tmp");
            try (OutputStream out = new FileOutputStream(temp)) {
                out.write(json.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (!temp.renameTo(file)) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
            }
        } catch (IOException | JSONException e) {
            // The cache is only an optimisation; failing to write it is not an error.
        }
    }

    @WorkerThread
    @Nullable
    public synchronized Entry load() {
        if (!file.exists()) {
            return null;
        }
        try (InputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                bytes.write(buffer, 0, read);
            }
            JSONObject json = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            JSONObject place = json.optJSONObject("place");
            return new Entry(json.getString("current"),
                    json.has("forecast") ? json.getString("forecast") : null,
                    json.getLong("fetchedAt"),
                    place == null ? null : Place.fromJson(place));
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    @WorkerThread
    public synchronized void clear() {
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
