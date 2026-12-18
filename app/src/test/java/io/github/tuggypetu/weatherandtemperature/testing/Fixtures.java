package io.github.tuggypetu.weatherandtemperature.testing;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Reads the JSON fixtures in src/test/resources/openweather. */
public final class Fixtures {

    /** The time the fixtures were "downloaded": 17 December 2026, 12:00 UTC. */
    public static final long NOW_SECONDS = 1_797_508_800L;
    public static final long NOW_MILLIS = NOW_SECONDS * 1000L;

    public static final String CURRENT_LONDON = "current_london.json";
    public static final String FORECAST_LONDON = "forecast_london.json";

    private Fixtures() {
    }

    public static String read(String name) {
        try (InputStream in = Fixtures.class.getResourceAsStream("/openweather/" + name)) {
            if (in == null) {
                throw new IllegalArgumentException("No fixture named " + name);
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                bytes.write(buffer, 0, read);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
