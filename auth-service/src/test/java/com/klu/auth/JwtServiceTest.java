package com.klu.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.klu.auth.security.JwtService;

class JwtServiceTest {

    private static final String SECRET = "pulsefit-super-secret-jwt-key-must-be-at-least-32-chars";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET);
    }

    @Test
    @DisplayName("Should generate valid JWT token containing username and role claims")
    void shouldGenerateAndExtractClaims() {
        String token = jwtService.generateToken("testuser", "USER");

        assertThat(token).isNotBlank();

        String username = jwtService.extractUsername(token);
        String role = jwtService.extractRole(token);

        assertThat(username).isEqualTo("testuser");
        assertThat(role).isEqualTo("USER");
    }

    @Test
    @DisplayName("Should generate token with ADMIN role correctly")
    void shouldHandleAdminRole() {
        String token = jwtService.generateToken("superadmin", "ADMIN");

        assertThat(jwtService.extractUsername(token)).isEqualTo("superadmin");
        assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Should reject blank token during claims extraction")
    void shouldRejectBlankToken() {
        assertThatThrownBy(() -> jwtService.extractUsername(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT token is required");
    }

    @Test
    @DisplayName("Should throw exception when secret is missing or blank")
    void shouldThrowExceptionWhenSecretMissing() {
        assertThatThrownBy(() -> new JwtService(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT secret must be configured");
    }
}
