package com.streamforge.sdk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamforge.sdk.model.Title;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs the client against a tiny in-process HTTP server, so no network or mocks are needed. */
class StreamForgeClientTest {

    private HttpServer server;
    private final AtomicReference<String> validToken = new AtomicReference<>("tok-1");
    private final AtomicInteger loginCalls = new AtomicInteger();
    private final AtomicInteger loginStatus = new AtomicInteger(200);

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/auth/login", exchange -> {
            loginCalls.incrementAndGet();
            if (loginStatus.get() != 200) {
                respond(exchange, loginStatus.get(), "");
                return;
            }
            respond(exchange, 200, "{\"accessToken\":\"" + validToken.get()
                    + "\",\"tokenType\":\"Bearer\",\"expiresInSeconds\":3600}");
        });
        server.createContext("/api/v1/titles", exchange -> {
            if (!("Bearer " + validToken.get()).equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                respond(exchange, 401, "");
                return;
            }
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/api/v1/titles")) {
                respond(exchange, 200, "[{\"id\":\"1\",\"name\":\"Dark Matter\",\"description\":\"d\","
                        + "\"genre\":\"Sci-Fi\",\"releaseYear\":2024}]");
            } else if (path.equals("/api/v1/titles/boom")) {
                respond(exchange, 500, "{\"error\":\"boom\"}");
            } else {
                respond(exchange, 404, "{}");
            }
        });
        server.createContext("/graphql", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (body.contains("broken")) {
                respond(exchange, 200, "{\"errors\":[{\"message\":\"Validation error\"}]}");
            } else {
                respond(exchange, 200, "{\"data\":{\"titles\":[{\"name\":\"Dark Matter\"}]}}");
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private StreamForgeClient client() {
        return StreamForgeClient.builder("http://127.0.0.1:" + server.getAddress().getPort())
                .credentials("admin", "admin123")
                .build();
    }

    @Test
    void logsInLazilyAndReturnsTitles() {
        List<Title> titles = client().listTitles();

        assertThat(titles).hasSize(1);
        assertThat(titles.get(0).name()).isEqualTo("Dark Matter");
        assertThat(loginCalls.get()).isEqualTo(1);
    }

    @Test
    void expiredTokenTriggersOneReloginAndRetry() {
        StreamForgeClient client = client();
        client.listTitles();
        assertThat(loginCalls.get()).isEqualTo(1);

        validToken.set("tok-2");

        assertThat(client.listTitles()).hasSize(1);
        assertThat(loginCalls.get()).isEqualTo(2);
    }

    @Test
    void getTitleReturnsEmptyWhenNotFound() {
        Optional<Title> title = client().getTitle("missing");

        assertThat(title).isEmpty();
    }

    @Test
    void serverErrorsBecomeStreamForgeExceptions() {
        StreamForgeClient client = client();

        assertThatThrownBy(() -> client.getTitle("boom"))
                .isInstanceOfSatisfying(StreamForgeException.class, e -> assertThat(e.status()).isEqualTo(500));
    }

    @Test
    void badCredentialsFailWithStatus401() {
        loginStatus.set(401);
        StreamForgeClient client = client();

        assertThatThrownBy(client::listTitles)
                .isInstanceOfSatisfying(StreamForgeException.class, e -> assertThat(e.status()).isEqualTo(401));
    }

    @Test
    void graphqlReturnsTheDataNode() {
        JsonNode data = client().graphql("{ titles { name } }", null);

        assertThat(data.path("titles").get(0).path("name").asText()).isEqualTo("Dark Matter");
    }

    @Test
    void graphqlErrorsAreThrown() {
        StreamForgeClient client = client();

        assertThatThrownBy(() -> client.graphql("{ broken }", Map.of()))
                .isInstanceOf(StreamForgeException.class)
                .hasMessageContaining("GraphQL errors");
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
        exchange.close();
    }
}
