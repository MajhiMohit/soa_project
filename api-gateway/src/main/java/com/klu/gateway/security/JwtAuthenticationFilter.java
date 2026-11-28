package com.klu.gateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public int getOrder() {
        return -1;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();

        // Public login and registration endpoints.
        if (HttpMethod.POST.equals(method)
                && (path.equals("/auth-service/auth/login")
                || path.equals("/auth-service/auth/register"))) {
            return chain.filter(exchange);
        }

        // Public API documentation and actuator endpoints.
        if (path.contains("/swagger-ui/")
                || path.endsWith("/swagger-ui.html")
                || path.contains("/v3/api-docs")
                || path.contains("/webjars/")
                || path.contains("/actuator")) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null
                || !authHeader.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty()) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        try {
            String username = jwtService.extractUsername(token);
            String role = jwtService.extractRole(token);

            if (username == null || username.isBlank()
                    || role == null || role.isBlank()) {
                return reject(exchange, HttpStatus.UNAUTHORIZED);
            }

            // Role-Based Access Control (RBAC):
            // Any /admin/ path requires ADMIN role
            if (path.contains("/admin/")) {
                if (!"ADMIN".equalsIgnoreCase(role) && !"ROLE_ADMIN".equalsIgnoreCase(role)) {
                    return reject(exchange, HttpStatus.FORBIDDEN);
                }
            }

        } catch (Exception e) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        return chain.filter(exchange);
    }

    private Mono<Void> reject(
            ServerWebExchange exchange,
            HttpStatus status) {

        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }
}
