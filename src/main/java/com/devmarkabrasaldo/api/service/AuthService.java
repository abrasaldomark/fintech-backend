package com.devmarkabrasaldo.api.service;

import com.devmarkabrasaldo.api.dto.AuthDtos.*;
import com.devmarkabrasaldo.api.entity.User;
import com.devmarkabrasaldo.api.entity.WalletAccount;
import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import com.devmarkabrasaldo.api.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.Optional;

@Service // Tells Spring this is where our business logic lives
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // Spring Boot automatically gives us the repositories, password encoder, and JwtUtil we created earlier!
    public AuthService(UserRepository userRepository, WalletRepository walletRepository,
                       PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    // --- REGISTRATION LOGIC ---
    public AuthResponse registerUser(RegisterRequest request) {

        // 1. Check if the email already exists in the database
        Optional<User> existingUser = userRepository.findByEmail(request.email());
        if (existingUser.isPresent()) {
            throw new RuntimeException("Email already taken!");
        }

        // 2. Scramble the password before saving
        String scrambledPassword = passwordEncoder.encode(request.password());

        // 3. Create the new User and save to Database
        User newUser = new User(request.email(), scrambledPassword, request.name());
        userRepository.save(newUser);

        // 4. Create a new empty WalletAccount for this user (every new user gets a wallet!)
        WalletAccount newWallet = new WalletAccount(newUser, BigDecimal.ZERO, "USD");
        walletRepository.save(newWallet);

        // 5. Generate both tokens for them so they can immediately log in
        String accessToken = jwtUtil.generateAccessToken(newUser.getEmail());
        String refreshToken = jwtUtil.generateRefreshToken(newUser.getEmail());

        return new AuthResponse(accessToken, refreshToken, "User registered successfully!");

    }

    // --- LOGIN LOGIC ---
    public AuthResponse loginUser(LoginRequest request) {

        // 1. Find the user by email
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new RuntimeException("User not found!"));

        // 2. Check if the password they typed matches the scrambled password in the database
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new RuntimeException("Incorrect password!");
        }

        // 3. Passwords match! Generate fresh tokens
        String accessToken = jwtUtil.generateAccessToken(user.getEmail());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        return new AuthResponse(accessToken, refreshToken, "Login successful!");
    }

    // --- REFRESH LOGIC ---
    public AuthResponse refreshAccessToken(RefreshTokenRequest request) {
        // 1. Verify the refresh token hasn't been tampered with or expired
        if (!jwtUtil.isTokenValid(request.refreshToken())) {
            throw new RuntimeException("Invalid or expired refresh token!");
        }

        // 2. Extract the email from the refresh token
        String email = jwtUtil.extractEmail(request.refreshToken());

        // 3. Optional safety check: Ensure the user still exists in our database!
        userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User no longer exists!"));

        // 4. Generate a brand new short-lived Access Token and a fresh Refresh Token
        String newAccessToken = jwtUtil.generateAccessToken(email);
        String newRefreshToken = jwtUtil.generateRefreshToken(email);

        return new AuthResponse(newAccessToken, newRefreshToken, "Tokens refreshed successfully!");
    }
}
