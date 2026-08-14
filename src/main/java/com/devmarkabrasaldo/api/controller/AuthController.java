package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse;
import com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest;
import com.devmarkabrasaldo.api.dto.AuthDtos.RegisterRequest;
import com.devmarkabrasaldo.api.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController // Tells Spring this class handles web requests and returns JSON
@RequestMapping("/api/auth") // ALL URLs in this file will start with /api/auth
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // This creates the URL: POST http://localhost:8080/api/auth/register
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        try {
            AuthResponse response = authService.registerUser(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            // Pass null for both accessToken and refreshToken
            return ResponseEntity.badRequest().body(new AuthResponse(null,
                    null, e.getMessage()));
        }
    }

    // This creates the URL: POST http://localhost:8080/api/auth/login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        try {
            AuthResponse response = authService.loginUser(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            // Pass null for both accessToken and refreshToken
            return ResponseEntity.badRequest().body(new AuthResponse(null,
                    null, e.getMessage()));
        }

    }

    // URL: POST http://localhost:8080/api/auth/refresh
    @PostMapping("/refresh")
    public org.springframework.http.ResponseEntity<?> refresh(@RequestBody com.devmarkabrasaldo.api.dto.AuthDtos.RefreshTokenRequest request) {
        try {
            // Hand the old refresh token to the Service to get a brand new pair!
            com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse response = authService.refreshAccessToken(request);
            return org.springframework.http.ResponseEntity.ok(response);
        } catch (Exception e) {
            // If the refresh token is expired or fake, they must log in again!
            return org.springframework.http.ResponseEntity.badRequest().body(
                    java.util.Map.of("error", e.getMessage())
            );
        }
    }
}
