package com.klu.auth.security;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final List<String> PUBLIC_PATHS = List.of(
        "/auth/register",
        "/auth/login",
        "/actuator",
        "/swagger-ui",
        "/v3/api-docs",
        "/webjars"
    );

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // In Servlet 6 (Spring Boot 4) getServletPath() may return "".
        // Use getRequestURI() which always has the full path.
        String path = request.getRequestURI();

        return PUBLIC_PATHS.stream().anyMatch(publicPath ->
            path.equals(publicPath) || path.startsWith(publicPath + "/")
        );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader = request.getHeader("Authorization");

        // No token: let Spring Security apply the endpoint's access rules.
        if (authorizationHeader == null ||
                !authorizationHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7).trim();

        if (token.isEmpty()) {
            response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                "JWT token is missing"
            );
            return;
        }

        try {
            String username = jwtService.extractUsername(token);
            String role = jwtService.extractRole(token);

            if (username == null || username.isBlank()
                    || role == null || role.isBlank()) {
                throw new IllegalArgumentException(
                    "JWT username or role is missing"
                );
            }

            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                String authority = role.startsWith("ROLE_")
                    ? role
                    : "ROLE_" + role;

                var authorities = Collections.singletonList(
                    new SimpleGrantedAuthority(authority)
                );

                var authentication =
                    new UsernamePasswordAuthenticationToken(
                        username, null, authorities
                    );

                authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                        .buildDetails(request)
                );

                SecurityContextHolder.getContext()
                    .setAuthentication(authentication);
            }

        } catch (Exception e) {
            SecurityContextHolder.clearContext();

            response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                "Invalid or expired JWT"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
