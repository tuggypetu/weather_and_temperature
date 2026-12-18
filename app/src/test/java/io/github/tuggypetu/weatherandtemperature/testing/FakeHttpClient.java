package io.github.tuggypetu.weatherandtemperature.testing;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.tuggypetu.weatherandtemperature.weather.data.HttpClient;

/** Answers requests from canned responses, matched by the start of the URL. */
public final class FakeHttpClient implements HttpClient {

    public final List<String> requestedUrls = new ArrayList<>();
    private final Map<String, Object> responses = new LinkedHashMap<>();

    /** Answers URLs that start with the prefix. */
    public FakeHttpClient respond(String urlPrefix, int statusCode, String body) {
        responses.put(urlPrefix, new Response(statusCode, body));
        return this;
    }

    /** Fails requests for URLs that start with the prefix, as if the network were down. */
    public FakeHttpClient fail(String urlPrefix, IOException error) {
        responses.put(urlPrefix, error);
        return this;
    }

    @NonNull
    @Override
    public Response get(@NonNull String url) throws IOException {
        requestedUrls.add(url);
        for (Map.Entry<String, Object> entry : responses.entrySet()) {
            if (url.startsWith(entry.getKey())) {
                Object response = entry.getValue();
                if (response instanceof IOException) {
                    throw (IOException) response;
                }
                return (Response) response;
            }
        }
        return new Response(404, "{\"cod\":\"404\",\"message\":\"not found\"}");
    }
}
