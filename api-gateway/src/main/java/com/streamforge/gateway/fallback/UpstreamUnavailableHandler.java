package com.streamforge.gateway.fallback;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Turns "downstream is down / circuit is open / timed out" into a clean 503 JSON response.
 */
@Component
@Order(-2)
public class UpstreamUnavailableHandler implements ErrorWebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (!isUpstreamDown(ex) || exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        var response = exchange.getResponse();
        response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] body = ("{\"status\":503,\"error\":\"Service Unavailable\","
                + "\"message\":\"The requested service is temporarily unavailable. Please try again later.\"}")
                .getBytes(StandardCharsets.UTF_8);

        DataBuffer buffer = response.bufferFactory().wrap(body);
        return response.writeWith(Mono.just(buffer));
    }

    private boolean isUpstreamDown(Throwable ex) {
        return ex instanceof CallNotPermittedException
                || ex instanceof ConnectException
                || ex instanceof TimeoutException;
    }
}