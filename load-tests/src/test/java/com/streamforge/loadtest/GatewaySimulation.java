package com.streamforge.loadtest;

import static io.gatling.javaapi.core.CoreDsl.StringBody;
import static io.gatling.javaapi.core.CoreDsl.exec;
import static io.gatling.javaapi.core.CoreDsl.global;
import static io.gatling.javaapi.core.CoreDsl.jsonPath;
import static io.gatling.javaapi.core.CoreDsl.rampUsers;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import java.time.Duration;

/**
 * Every virtual user logs in once, then repeatedly reads the catalog through REST and GraphQL and asks the AI
 * assistant a question: the same path a real client takes through the gateway.
 *
 * Configure with environment variables: BASE_URL (default http://localhost:8080), USERS (20), RAMP_SECONDS (30).
 * Seed some titles first (scripts/seed-demo-data.ps1) or the assistant has nothing to search.
 */
public class GatewaySimulation extends Simulation {

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static final String BASE_URL = env("BASE_URL", "http://localhost:8080");
    private static final int USERS = Integer.parseInt(env("USERS", "20"));
    private static final int RAMP_SECONDS = Integer.parseInt(env("RAMP_SECONDS", "30"));

    private final HttpProtocolBuilder protocol = http
            .baseUrl(BASE_URL)
            .acceptHeader("application/json")
            .contentTypeHeader("application/json");

    private final ScenarioBuilder browse = scenario("Authenticated browsing")
            .exec(http("login")
                    .post("/auth/login")
                    .body(StringBody("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                    .check(status().is(200), jsonPath("$.accessToken").saveAs("token")))
            .pause(Duration.ofMillis(300))
            .repeat(5).on(
                    exec(http("REST: list titles")
                            .get("/api/v1/titles")
                            .header("Authorization", "Bearer #{token}")
                            .check(status().is(200)))
                    .pause(Duration.ofMillis(200))
                    .exec(http("GraphQL: titles")
                            .post("/graphql")
                            .header("Authorization", "Bearer #{token}")
                            .body(StringBody("{\"query\":\"{ titles { id name genre releaseYear } }\"}"))
                            .check(status().is(200), jsonPath("$.data.titles").exists()))
                    .pause(Duration.ofMillis(200))
                    .exec(http("Assistant: ask")
                            .post("/api/v1/assistant/ask")
                            .header("Authorization", "Bearer #{token}")
                            .body(StringBody("{\"question\":\"Recommend something about space\"}"))
                            .check(status().is(200)))
                    .pause(Duration.ofMillis(300)));

    {
        setUp(browse.injectOpen(rampUsers(USERS).during(Duration.ofSeconds(RAMP_SECONDS))))
                .protocols(protocol)
                .assertions(
                        global().failedRequests().percent().lt(1.0),
                        global().responseTime().percentile(95).lt(2000));
    }
}
