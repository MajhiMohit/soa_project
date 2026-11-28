package com.klu.auth.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klu.auth.dto.UserResponse;
import com.klu.auth.entity.User;
import com.klu.auth.repository.UserRepository;
import com.klu.auth.security.JwtService;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public User register(User user) {
        if (user == null
                || user.getUsername() == null
                || user.getUsername().isBlank()
                || user.getPassword() == null
                || user.getPassword().isBlank()) {
            throw new IllegalArgumentException(
                    "Username and password are required");
        }

        String username = user.getUsername().trim();
        String password = user.getPassword();

        if (username.length() > 100) {
            throw new IllegalArgumentException(
                    "Username cannot exceed 100 characters");
        }

        if (password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters");
        }

        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException(
                    "Username already exists");
        }

        user.setUsername(username);

        // Role handling: support ADMIN or USER (defaults to USER)
        if (user.getRole() == null || user.getRole().isBlank()) {
            user.setRole("USER");
        } else {
            String requestedRole = user.getRole().trim().toUpperCase();
            if (requestedRole.equals("ADMIN") || requestedRole.equals("USER")) {
                user.setRole(requestedRole);
            } else {
                user.setRole("USER");
            }
        }

        // Store only the encoded password.
        user.setPassword(passwordEncoder.encode(password));

        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }

        return userRepository.findByUsername(username.trim())
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(u -> new UserResponse(u.getId(), u.getUsername(), u.getRole()))
                .toList();
    }

    public String generateToken(String username) {
        User user = findByUsername(username);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        return jwtService.generateToken(
                user.getUsername(),
                user.getRole());
    }
}
