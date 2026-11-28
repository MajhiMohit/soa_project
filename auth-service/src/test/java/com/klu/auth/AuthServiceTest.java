package com.klu.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klu.auth.dto.UserResponse;
import com.klu.auth.entity.User;
import com.klu.auth.repository.UserRepository;
import com.klu.auth.security.JwtService;
import com.klu.auth.service.AuthService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    @DisplayName("Should successfully register a new user with hashed password")
    void shouldRegisterUserSuccessfully() {
        User user = new User("newuser", "Password@123", "USER");

        when(userRepository.findByUsername("newuser")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password@123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User savedUser = authService.register(user);

        assertThat(savedUser).isNotNull();
        assertThat(savedUser.getUsername()).isEqualTo("newuser");
        assertThat(savedUser.getPassword()).isEqualTo("encodedPassword");
        assertThat(savedUser.getRole()).isEqualTo("USER");
        verify(userRepository, times(1)).save(user);
    }

    @Test
    @DisplayName("Should throw exception when registering with an existing username")
    void shouldThrowExceptionWhenUsernameAlreadyExists() {
        User user = new User("existinguser", "Password@123", "USER");
        when(userRepository.findByUsername("existinguser")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.register(user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username already exists");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when password has fewer than 8 characters")
    void shouldThrowExceptionWhenPasswordIsTooShort() {
        User user = new User("validuser", "short", "USER");

        assertThatThrownBy(() -> authService.register(user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Password must contain at least 8 characters");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should successfully find user by username")
    void shouldFindUserByUsername() {
        User user = new User("john_doe", "hashedPassword", "USER");
        when(userRepository.findByUsername("john_doe")).thenReturn(Optional.of(user));

        User found = authService.findByUsername("john_doe");

        assertThat(found).isNotNull();
        assertThat(found.getUsername()).isEqualTo("john_doe");
        assertThat(found.getRole()).isEqualTo("USER");
    }

    @Test
    @DisplayName("Should return all users mapped to UserResponse DTOs")
    void shouldGetAllUsers() {
        User u1 = new User("user1", "hash1", "USER");
        u1.setId(1L);
        User u2 = new User("admin1", "hash2", "ADMIN");
        u2.setId(2L);

        when(userRepository.findAll()).thenReturn(List.of(u1, u2));

        List<UserResponse> users = authService.getAllUsers();

        assertThat(users).hasSize(2);
        assertThat(users.get(0).getUsername()).isEqualTo("user1");
        assertThat(users.get(1).getRole()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Should generate token for valid user")
    void shouldGenerateTokenForValidUser() {
        User user = new User("john_doe", "hashedPassword", "USER");
        when(userRepository.findByUsername("john_doe")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("john_doe", "USER")).thenReturn("mocked.jwt.token");

        String token = authService.generateToken("john_doe");

        assertThat(token).isEqualTo("mocked.jwt.token");
        verify(jwtService).generateToken("john_doe", "USER");
    }
}
