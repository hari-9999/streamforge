package com.streamforge.assistant.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamforge.assistant.model.ScoredDocument;
import com.streamforge.assistant.model.TitleDocument;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs the generator against a tiny in-process HTTP server that behaves like the Messages API. */
class AnthropicAnswerGeneratorTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private HttpServer server;
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicReference<String> responseBody = new AtomicReference<>();
    private final AtomicReference<String> apiKeyHeader = new AtomicReference<>();
    private final AtomicReference<String> versionHeader = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    private final List<ScoredDocument> context = List.of(new ScoredDocument(
            new TitleDocument("1", "Dark Matter", "Sci-Fi", 2024, "A signal from deep space."), 0.9));

    @BeforeEach
    void start() throws IOException {
        responseBody.set("{\"content\":[{\"type\":\"text\",\"text\":\"Try Dark Matter.\"}],\"stop_reason\":\"end_turn\"}");
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            apiKeyHeader.set(exchange.getRequestHeaders().getFirst("x-api-key"));
            versionHeader.set(exchange.getRequestHeaders().getFirst("anthropic-version"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(exchange, status.get(), responseBody.get());
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private AnthropicAnswerGenerator generator() {
        return new AnthropicAnswerGenerator(mapper, "http://127.0.0.1:" + server.getAddress().getPort(),
                "test-key", "test-model", 400, Duration.ofSeconds(5));
    }

    @Test
    void sendsAnAuthenticatedRequestWithTheRetrievedContextAndReturnsTheText() throws Exception {
        String answer = generator().generate("Any space shows?", context);

        assertThat(answer).isEqualTo("Try Dark Matter.");
        assertThat(apiKeyHeader.get()).isEqualTo("test-key");
        assertThat(versionHeader.get()).isEqualTo("2023-06-01");
        JsonNode body = mapper.readTree(requestBody.get());
        assertThat(body.path("model").asText()).isEqualTo("test-model");
        assertThat(body.path("max_tokens").asInt()).isEqualTo(400);
        assertThat(body.path("system").asText()).contains("ONLY");
        String userMessage = body.path("messages").get(0).path("content").asText();
        assertThat(userMessage).contains("Dark Matter").contains("Any space shows?");
    }

    @Test
    void nonSuccessStatusBecomesAnAnswerGenerationException() {
        status.set(500);
        responseBody.set("{\"error\":\"boom\"}");

        assertThatThrownBy(() -> generator().generate("q", context))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessageContaining("500");
    }

    @Test
    void responseWithoutTextIsRejected() {
        responseBody.set("{\"content\":[]}");

        assertThatThrownBy(() -> generator().generate("q", context))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessageContaining("no text");
    }

    private static void respond(HttpExchange exchange, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
        exchange.close();
    }
}
