package com.c2c.placeme.service;

import com.c2c.placeme.dto.Dtos.*;
import com.c2c.placeme.model.User;
import com.c2c.placeme.repository.UserRepository;
import com.c2c.placeme.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.encoder = encoder; this.jwt = jwt;
    }

    public AuthResponse signup(SignupRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email))
            throw new IllegalArgumentException("Email already registered");
        User.Role role = r.role() == null ? User.Role.STUDENT : r.role();
        if (role == User.Role.ADMIN)
            throw new IllegalArgumentException("Admin self-registration is not allowed");
        User u = User.builder()
                .fullName(r.fullName().trim())
                .email(email)
                .passwordHash(encoder.encode(r.password()))
                .role(role)
                .build();
        users.save(u);
        return new AuthResponse(jwt.issue(u.getEmail(), u.getRole().name()),
                                u.getFullName(), u.getRole());
    }

    public AuthResponse login(LoginRequest r) {
        String email = r.email().trim().toLowerCase();
        User u = users.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!encoder.matches(r.password(), u.getPasswordHash()))
            throw new IllegalArgumentException("Invalid credentials");
        return new AuthResponse(jwt.issue(u.getEmail(), u.getRole().name()),
                                u.getFullName(), u.getRole());
    }
}
