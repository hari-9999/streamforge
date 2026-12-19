package com.streamforge.gateway.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import java.time.Duration;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ResilienceConfig {

    /** Opens the circuit when half of the last 10 calls fail, and fails fast for 10 seconds. */
    private static CircuitBreakerConfig breaker() {
        return CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .build();
    }

    private static TimeLimiterConfig timeout(int seconds) {
        return TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(seconds)).build();
    }

    @Bean
    Customizer<ReactiveResilience4JCircuitBreakerFactory> circuitBreakers() {
        return factory -> {
            factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                    .circuitBreakerConfig(breaker())
                    .timeLimiterConfig(timeout(10))
                    .build());
            // The AI assistant can call an external LLM, so it gets a longer time budget.
            factory.configure(builder -> builder
                    .circuitBreakerConfig(breaker())
                    .timeLimiterConfig(timeout(30)), "assistantCircuitBreaker");
        };
    }
}
