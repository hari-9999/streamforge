package com.streamforge.sdk;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.streamforge.sdk.model.CreateTitleRequest;
import com.streamforge.sdk.model.PlaybackEvent;
import com.streamforge.sdk.model.Title;
import com.streamforge.sdk.model.WatchEvent;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Client for the StreamForge gateway. Logs in lazily, attaches the JWT to every call,
 * and transparently logs in again once if the token has expired.
 *
 * <pre>{@code
 * StreamForgeClient client = StreamForgeClient.builder("http://localhost:8080")
 *         .credentials("admin", "admin123")
 *         .build();
 * List<Title> titles = client.listTitles();
 * }</pre>
 */
public final class StreamForgeClient {
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    private final HttpClient http;
    private final URI baseUrl;
    private final Duration timeout;
    private final String username;
    private final String password;
    private volatile String token;

    private StreamForgeClient(Builder builder) {
        this.baseUrl = URI.create(builder.baseUrl);
        this.timeout = builder.timeout;
        this.username = builder.username;
        this.password = builder.password;
        this.http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(builder.timeout)
                .build();
    }

    public static Builder builder(String baseUrl) {
        return new Builder(baseUrl);
    }

    // ---- authentication ----

    /** Fetches a fresh token. Called automatically when needed; call it yourself to fail fast on bad credentials. */
    public synchronized void login() {
        if (username == null) {
            throw new IllegalStateException("No credentials configured");
        }
        HttpResponse<String> response = rawSend("POST", "/auth/login",
                Map.of("username", username, "password", password), false);
        ensureSuccess(response);
        String accessToken = tree(response).path("accessToken").asText(null);
        if (accessToken == null) {
            throw new StreamForgeException(response.statusCode(), "Login response did not contain an accessToken");
        }
        this.token = accessToken;
    }

    // ---- catalog ----

    public List<Title> listTitles() {
        return read(authorizedSend("GET", "/api/v1/titles", null), new TypeReference<List<Title>>() {});
    }

    public Optional<Title> getTitle(String id) {
        HttpResponse<String> response = authorizedSend("GET",
                "/api/v1/titles/" + URLEncoder.encode(id, StandardCharsets.UTF_8), null);
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        return Optional.of(read(response, Title.class));
    }

    /** Requires an ADMIN account. */
    public Title createTitle(CreateTitleRequest request) {
        return read(authorizedSend("POST", "/api/v1/titles", request), Title.class);
    }

    // ---- playback ----

    public void sendPlaybackEvent(PlaybackEvent event) {
        ensureSuccess(authorizedSend("POST", "/api/v1/playback/events", event));
    }

    public List<WatchEvent> watchHistory(UUID userId) {
        return read(authorizedSend("GET", "/api/v1/history/" + userId, null),
                new TypeReference<List<WatchEvent>>() {});
    }

    // ---- graphql ----

    /** Runs a GraphQL query and returns its {@code data} node. Throws if the response contains errors. */
    public JsonNode graphql(String query, Map<String, Object> variables) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("query", query);
        if (variables != null && !variables.isEmpty()) {
            payload.put("variables", variables);
        }
        HttpResponse<String> response = authorizedSend("POST", "/graphql", payload);
        ensureSuccess(response);
        JsonNode root = tree(response);
        JsonNode errors = root.path("errors");
        if (errors.isArray() && !errors.isEmpty()) {
            throw new StreamForgeException(response.statusCode(), "GraphQL errors: " + errors);
        }
        return root.path("data");
    }

    // ---- plumbing ----

    private HttpResponse<String> authorizedSend(String method, String path, Object body) {
        if (token == null && username != null) {
            login();
        }
        HttpResponse<String> response = rawSend(method, path, body, true);
        if (response.statusCode() == 401 && username != null) {
            login();
            response = rawSend(method, path, body, true);
        }
        return response;
    }

    private HttpResponse<String> rawSend(String method, String path, Object body, boolean authenticated) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(baseUrl.resolve(path))
                    .timeout(timeout)
                    .header("Accept", "application/json");
            if (authenticated && token != null) {
                request.header("Authorization", "Bearer " + token);
            }
            if (body != null) {
                request.header("Content-Type", "application/json");
                request.method(method, HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body)));
            } else {
                request.method(method, HttpRequest.BodyPublishers.noBody());
            }
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new StreamForgeException(-1, "Network error: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StreamForgeException(-1, "Interrupted while calling " + path, e);
        }
    }

    private static void ensureSuccess(HttpResponse<String> response) {
        int status = response.statusCode();
        if (status / 100 != 2) {
            throw new StreamForgeException(status, "HTTP " + status + ": " + response.body());
        }
    }

    private static JsonNode tree(HttpResponse<String> response) {
        try {
            return MAPPER.readTree(response.body());
        } catch (JsonProcessingException e) {
            throw new StreamForgeException(response.statusCode(), "Invalid JSON in response", e);
        }
    }

    private static <T> T read(HttpResponse<String> response, TypeReference<T> type) {
        ensureSuccess(response);
        try {
            return MAPPER.readValue(response.body(), type);
        } catch (JsonProcessingException e) {
            throw new StreamForgeException(response.statusCode(), "Could not parse response", e);
        }
    }

    private static <T> T read(HttpResponse<String> response, Class<T> type) {
        ensureSuccess(response);
        try {
            return MAPPER.readValue(response.body(), type);
        } catch (JsonProcessingException e) {
            throw new StreamForgeException(response.statusCode(), "Could not parse response", e);
        }
    }

    public static final class Builder {
        private final String baseUrl;
        private String username;
        private String password;
        private Duration timeout = Duration.ofSeconds(10);

        private Builder(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public Builder credentials(String username, String password) {
            this.username = username;
            this.password = password;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public StreamForgeClient build() {
            return new StreamForgeClient(this);
        }
    }
}
