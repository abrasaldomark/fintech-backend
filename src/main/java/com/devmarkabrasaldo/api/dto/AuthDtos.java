package com.devmarkabrasaldo.api.dto;

public class AuthDtos {

    // What the Flutter app sends us when a user signs up
    public record RegisterRequest(String name, String email, String password) {}

    // What the Flutter app sends us when a user logs in
    public record LoginRequest(String email, String password) {}

    // What we send back to the Flutter app after a successful login (Now with 2 tokens!)
    public record AuthResponse(String accessToken, String refreshToken, String message) {}

    // What the Flutter app sends us when the Access Token dies and it needs a new one
    public record RefreshTokenRequest(String refreshToken) {}

}
