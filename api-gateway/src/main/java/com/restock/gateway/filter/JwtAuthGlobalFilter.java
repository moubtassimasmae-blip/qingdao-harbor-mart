package com.restock.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restock.common.result.Result;
import com.restock.common.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Reactive global JWT authentication filter for the API gateway.
 *
 * <p>Rules (evaluated in order):</p>
 * <ol>
 *     <li>CORS pre-flight ({@code OPTIONS}) requests pass straight through so the browser
 *         still receives the CORS response headers.</li>
 *     <li>Public endpoints (merchant login) are allowed without a token.</li>
 *     <li>Every other routed request must carry a valid {@code Authorization: Bearer <token>};
 *         otherwise a clean {@code 401} with a unified {@link Result} body is returned.</li>
 * </ol>
 */
@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthGlobalFilter.class);

    private static final String BEARER_PREFIX = "Bearer ";

    /** Endpoints that may be called without a token. */
    private static final List<String> WHITE_LIST = List.of(
            "/api/merchant/login",
            "/merchant/login");

    private final ObjectMapper objectMapper;

    public JwtAuthGlobalFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // 1) Never challenge CORS pre-flight requests - the browser must get the CORS headers.
        if (HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange);
        }

        String path = request.getURI().getPath();

        // 2) Public endpoints (e.g. merchant login) are always allowed.
        if (WHITE_LIST.contains(path)) {
            return chain.filter(exchange);
        }

        // 3) All remaining routed requests require a valid bearer token.
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            log.debug("Rejecting {} {} - missing bearer token", request.getMethod(), path);
            return unauthorized(exchange, "Missing Authorization bearer token");
        }

        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (!JwtUtil.validateToken(token)) {
            log.debug("Rejecting {} {} - invalid or expired token", request.getMethod(), path);
            return unauthorized(exchange, "Invalid or expired token");
        }

        return chain.filter(exchange);
    }

    /** Run before the routing / netty filters so unauthenticated calls never reach a service. */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBuffer buffer = response.bufferFactory().wrap(toJson(message));
        return response.writeWith(Mono.just(buffer));
    }

    private byte[] toJson(String message) {
        try {
            return objectMapper.writeValueAsBytes(Result.fail(HttpStatus.UNAUTHORIZED.value(), message));
        } catch (JsonProcessingException e) {
            return ("{\"code\":401,\"msg\":\"" + message + "\",\"data\":null}")
                    .getBytes(StandardCharsets.UTF_8);
        }
    }
}
