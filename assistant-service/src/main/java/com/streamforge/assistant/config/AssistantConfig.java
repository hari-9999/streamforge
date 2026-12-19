package com.streamforge.assistant.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamforge.assistant.llm.AnswerGenerator;
import com.streamforge.assistant.llm.AnthropicAnswerGenerator;
import com.streamforge.assistant.llm.ExtractiveAnswerGenerator;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class AssistantConfig {

    /** Picks the answer writer from configuration. Fails fast if Claude is selected without an API key. */
    @Bean
    @Primary
    AnswerGenerator answerGenerator(
            ExtractiveAnswerGenerator extractive,
            ObjectMapper mapper,
            @Value("${assistant.llm.provider:extractive}") String provider,
            @Value("${assistant.llm.anthropic.api-key:}") String apiKey,
            @Value("${assistant.llm.anthropic.model:claude-sonnet-5-5}") String model,
            @Value("${assistant.llm.anthropic.base-url:https://api.anthropic.com}") String baseUrl,
            @Value("${assistant.llm.anthropic.max-tokens:400}") int maxTokens) {
        if ("anthropic".equalsIgnoreCase(provider)) {
            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException(
                        "ASSISTANT_LLM_PROVIDER=anthropic needs the ANTHROPIC_API_KEY environment variable");
            }
            return new AnthropicAnswerGenerator(mapper, baseUrl, apiKey, model, maxTokens, Duration.ofSeconds(25));
        }
        return extractive;
    }
}
