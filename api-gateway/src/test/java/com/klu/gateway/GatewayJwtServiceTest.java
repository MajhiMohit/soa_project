package com.klu.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.klu.gateway.security.JwtService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class GatewayJwtServiceTest {

    private static final String SECRET = "pulsefit-super-secret-jwt-key-must-be-at-least-32-chars";

    private JwtService jwtService;
    private SecretKey key;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET);
        key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    private String createTestToken(String username, String role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date(now))
                .expiration(new Date(now + 3600000))
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Should extract username and role from a valid token at Gateway")
    void shouldExtractClaimsCorrectly() {
        String token = createTestToken("gateway_user", "ADMIN");

        String username = jwtService.extractUsername(token);
        String role = jwtService.extractRole(token);

        assertThat(username).isEqualTo("gateway_user");
        assertThat(role).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Should reject blank token at Gateway")
    void shouldRejectBlankToken() {
        assertThatThrownBy(() -> jwtService.extractUsername(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT token is required");
    }
}
