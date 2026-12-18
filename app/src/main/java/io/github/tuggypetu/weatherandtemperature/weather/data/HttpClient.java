package io.github.tuggypetu.weatherandtemperature.weather.data;

import androidx.annotation.NonNull;

import java.io.IOException;

/** Minimal blocking HTTP client, so the networking can be replaced in tests. */
public interface HttpClient {

    /** Performs a GET request. Must not be called on the main thread. */
    @NonNull
    Response get(@NonNull String url) throws IOException;

    final class Response {
        public final int statusCode;
        @NonNull
        public final String body;

        public Response(int statusCode, @NonNull String body) {
            this.statusCode = statusCode;
            this.body = body;
        }
    }
}
