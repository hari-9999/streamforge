package com.streamforge.assistant.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamforge.assistant.model.ScoredDocument;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Calls the Anthropic Messages API (Claude). Created by configuration when the provider is "anthropic". */
public class AnthropicAnswerGenerator implements AnswerGenerator {
    private final HttpClient http;
    private final ObjectMapper mapper;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int maxTokens;
    private final Duration timeout;

    public AnthropicAnswerGenerator(ObjectMapper mapper, String baseUrl, String apiKey, String model,
                                    int maxTokens, Duration timeout) {
        this.mapper = mapper;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.maxTokens = maxTokens;
        this.timeout = timeout;
        this.http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(timeout).build();
    }

    @Override
    public String generate(String question, List<ScoredDocument> context) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("max_tokens", maxTokens);
            body.put("system", PromptBuilder.SYSTEM);
            body.put("messages", List.of(Map.of("role", "user",
                    "content", PromptBuilder.userMessage(question, context))));

            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/messages"))
                    .timeout(timeout)
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new AnswerGenerationException("LLM provider returned HTTP " + response.statusCode());
            }
            return extractText(response.body());
        } catch (JsonProcessingException e) {
            throw new AnswerGenerationException("Could not build or parse the LLM request/response", e);
        } catch (IOException e) {
            throw new AnswerGenerationException("Could not reach the LLM provider: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AnswerGenerationException("Interrupted while waiting for the LLM provider", e);
        }
    }

    private String extractText(String responseBody) throws JsonProcessingException {
        StringBuilder text = new StringBuilder();
        for (JsonNode block : mapper.readTree(responseBody).path("content")) {
            if ("text".equals(block.path("type").asText())) {
                text.append(block.path("text").asText());
            }
        }
        if (text.isEmpty()) {
            throw new AnswerGenerationException("LLM response contained no text");
        }
        return text.toString().trim();
    }

    @Override
    public String name() {
        return "anthropic";
    }
}
