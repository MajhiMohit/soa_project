
package com.klu.auth.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import com.klu.auth.dto.UserResponse;
import com.klu.auth.entity.User;
import com.klu.auth.service.AuthService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            AuthService authService,
            PasswordEncoder passwordEncoder) {
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
    }

    // USER REGISTRATION
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {

        if (user == null
                || user.getUsername() == null
                || user.getUsername().isBlank()
                || user.getPassword() == null
                || user.getPassword().isBlank()) {

            return ResponseEntity.badRequest()
                    .body("Username and password are required");
        }

        try {
            User savedUser = authService.register(user);

            UserResponse response = new UserResponse(
                    savedUser.getId(),
                    savedUser.getUsername(),
                    savedUser.getRole());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    // USER LOGIN - JWT TOKEN GENERATION
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody User user) {

        if (user == null
                || user.getUsername() == null
                || user.getUsername().isBlank()
                || user.getPassword() == null
                || user.getPassword().isBlank()) {

            return ResponseEntity.badRequest()
                    .body("Username and password are required");
        }

        User existingUser =
                authService.findByUsername(user.getUsername().trim());

        if (existingUser == null
                || !passwordEncoder.matches(
                        user.getPassword(),
                        existingUser.getPassword())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid username or password");
        }

        String token =
                authService.generateToken(existingUser.getUsername());

        return ResponseEntity.ok(Map.of("token", token));
    }

    // ADMIN ACCESS - ADMIN ROLE REQUIRED
    @SecurityRequirement(name = "Bearer Authentication")
    @GetMapping("/admin/users")
    public ResponseEntity<?> getAllUsers(
            @Parameter(hidden = true)
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                        .noneMatch(a ->
                                a.getAuthority().equals("ROLE_ADMIN")
                                || a.getAuthority().equals("ADMIN"))) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "error", "Forbidden",
                            "message", "Access denied: ADMIN role required"));
        }

        return ResponseEntity.ok(authService.getAllUsers());
    }

    // USER PROFILE - ONLY THE AUTHENTICATED USER CAN ACCESS THEIR PROFILE
    @SecurityRequirement(name = "Bearer Authentication")
    @GetMapping("/user/{username}")
    public ResponseEntity<?> getUser(
            @PathVariable String username,

            @Parameter(hidden = true)
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !authentication.getName().equals(username)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only access your own profile");
        }

        User user = authService.findByUsername(username);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        UserResponse response = new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getRole());

        return ResponseEntity.ok(response);
    }
}
