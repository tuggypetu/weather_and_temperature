package io.github.tuggypetu.weatherandtemperature.weather.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

import io.github.tuggypetu.weatherandtemperature.weather.model.Place;

public class WeatherCacheTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void savesAndLoads() {
        WeatherCache cache = new WeatherCache(new File(folder.getRoot(), "a/b/cache.json"));
        Place place = new Place("Zürich", "CH", 47.3667, 8.55);

        cache.save(new WeatherCache.Entry("{\"current\":true}", "{\"list\":[]}", 1234L, place));
        WeatherCache.Entry entry = cache.load();

        assertNotNull(entry);
        assertEquals("{\"current\":true}", entry.currentJson);
        assertEquals("{\"list\":[]}", entry.forecastJson);
        assertEquals(1234L, entry.fetchedAt);
        assertEquals(place, entry.place);
    }

    @Test
    public void forecastAndPlaceAreOptional() {
        WeatherCache cache = new WeatherCache(new File(folder.getRoot(), "cache.json"));
        cache.save(new WeatherCache.Entry("{}", null, 1L, null));

        WeatherCache.Entry entry = cache.load();

        assertNotNull(entry);
        assertNull(entry.forecastJson);
        assertNull(entry.place);
    }

    @Test
    public void missingOrCorruptFilesLoadAsNothing() throws Exception {
        File file = new File(folder.getRoot(), "cache.json");
        WeatherCache cache = new WeatherCache(file);
        assertNull(cache.load());

        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write("{\"current\": tru".getBytes(StandardCharsets.UTF_8));
        }
        assertNull(cache.load());
    }

    @Test
    public void clearDeletesTheFile() {
        File file = new File(folder.getRoot(), "cache.json");
        WeatherCache cache = new WeatherCache(file);
        cache.save(new WeatherCache.Entry("{}", null, 1L, null));

        cache.clear();

        assertNull(cache.load());
        assertEquals(false, file.exists());
    }
}
