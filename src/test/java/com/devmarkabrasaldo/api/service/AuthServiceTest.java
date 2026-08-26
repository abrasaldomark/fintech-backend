package com.devmarkabrasaldo.api.service;

import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import com.devmarkabrasaldo.api.security.JwtUtil;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    @org.junit.jupiter.api.Test
    public void registerUser_Success_ReturnsTwoTokens() {
        // 1. ARRANGE
        com.devmarkabrasaldo.api.dto.AuthDtos.RegisterRequest request =
                new com.devmarkabrasaldo.api.dto.AuthDtos.RegisterRequest("Mark", "mark@test.com", "password123");

        // Mock the rules: User doesn't exist yet, so return "empty"
        org.mockito.Mockito.when(userRepository.findByEmail("mark@test.com")).thenReturn(java.util.Optional.empty());

        // Mock the password scrambler
        org.mockito.Mockito.when(passwordEncoder.encode("password123")).thenReturn("scrambled123");

        // Mock the JWT generator to spit out our fake tokens
        org.mockito.Mockito.when(jwtUtil.generateAccessToken("mark@test.com")).thenReturn("fake-access-token");
        org.mockito.Mockito.when(jwtUtil.generateRefreshToken("mark@test.com")).thenReturn("fake-refresh-token");

        // 2. ACT
        com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse response = authService.registerUser(request);

        // 3. ASSERT
        org.junit.jupiter.api.Assertions.assertEquals("fake-access-token", response.accessToken());
        org.junit.jupiter.api.Assertions.assertEquals("fake-refresh-token", response.refreshToken());
        org.junit.jupiter.api.Assertions.assertEquals("User registered successfully!", response.message());

        // Verify that the service actually called .save() to store the User and the Wallet in the DB!
        org.mockito.Mockito.verify(userRepository).save(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.entity.User.class));
        org.mockito.Mockito.verify(walletRepository).save(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.entity.WalletAccount.class));
    }

    /**
     * PURPOSE: Verify that when a user provides the correct email and password,
     * the system successfully logs them in and issues fresh access & refresh tokens.
     */
    @org.junit.jupiter.api.Test
    public void loginUser_Success_ReturnsTwoTokens() {
        // 1. ARRANGE: Set up our fake data and rules
        com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest request =
                new com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest("mark@test.com", "password123");

        // We need a fake user in the database with a scrambled password for the service to find
        com.devmarkabrasaldo.api.entity.User dbUser =
                new com.devmarkabrasaldo.api.entity.User("mark@test.com", "scrambled123", "Mark");

        // Rule: When the service looks up the email, return our fake user
        org.mockito.Mockito.when(userRepository.findByEmail("mark@test.com")).thenReturn(java.util.Optional.of(dbUser));

        // Rule: When the service checks if "password123" matches "scrambled123", tell it YES!
        org.mockito.Mockito.when(passwordEncoder.matches("password123", "scrambled123")).thenReturn(true);

        // Rule: Generate fake tokens
        org.mockito.Mockito.when(jwtUtil.generateAccessToken("mark@test.com")).thenReturn("fake-access-token");
        org.mockito.Mockito.when(jwtUtil.generateRefreshToken("mark@test.com")).thenReturn("fake-refresh-token");

        // 2. ACT: Call the actual login method
        com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse response = authService.loginUser(request);

        // 3. ASSERT: Verify the service gave us the correct tokens and success message
        org.junit.jupiter.api.Assertions.assertEquals("fake-access-token", response.accessToken());
        org.junit.jupiter.api.Assertions.assertEquals("fake-refresh-token", response.refreshToken());
        org.junit.jupiter.api.Assertions.assertEquals("Login successful!", response.message());
    }

    /**
     * PURPOSE: Verify that our security catches bad passwords and stops the login process instantly.
     */
    @org.junit.jupiter.api.Test
    public void loginUser_WrongPassword_ThrowsException() {
        // 1. ARRANGE
        com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest request =
                new com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest("mark@test.com", "WRONG_PASSWORD");

        com.devmarkabrasaldo.api.entity.User dbUser =
                new com.devmarkabrasaldo.api.entity.User("mark@test.com", "scrambled123", "Mark");

        org.mockito.Mockito.when(userRepository.findByEmail("mark@test.com")).thenReturn(java.util.Optional.of(dbUser));

        // Rule: When the service checks the password, tell it NO! It doesn't match!
        org.mockito.Mockito.when(passwordEncoder.matches("WRONG_PASSWORD", "scrambled123")).thenReturn(false);

        // 2 & 3. ACT & ASSERT: Ensure the service panics and throws an Exception
        Exception exception = org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> {
            authService.loginUser(request);
        });

        // Verify the error message is exactly what we expect
        org.junit.jupiter.api.Assertions.assertEquals("Incorrect password!", exception.getMessage());
    }

    /**
     * PURPOSE: Verify that a valid Refresh Token can be traded in for a brand new pair of tokens.
     */
    @org.junit.jupiter.api.Test
    public void refreshAccessToken_Success_ReturnsNewTokens() {
        // 1. ARRANGE: We send an old refresh token
        com.devmarkabrasaldo.api.dto.AuthDtos.RefreshTokenRequest request =
                new com.devmarkabrasaldo.api.dto.AuthDtos.RefreshTokenRequest("old-refresh-token");

        com.devmarkabrasaldo.api.entity.User dbUser =
                new com.devmarkabrasaldo.api.entity.User("mark@test.com", "scrambled123", "Mark");

        // Rule: The old token is legally valid!
        org.mockito.Mockito.when(jwtUtil.isTokenValid("old-refresh-token")).thenReturn(true);
        // Rule: The old token belongs to Mark
        org.mockito.Mockito.when(jwtUtil.extractEmail("old-refresh-token")).thenReturn("mark@test.com");
        // Rule: Mark still exists in the database (he hasn't been deleted)
        org.mockito.Mockito.when(userRepository.findByEmail("mark@test.com")).thenReturn(java.util.Optional.of(dbUser));

        // Rule: Generate the NEW tokens
        org.mockito.Mockito.when(jwtUtil.generateAccessToken("mark@test.com")).thenReturn("NEW-access-token");
        org.mockito.Mockito.when(jwtUtil.generateRefreshToken("mark@test.com")).thenReturn("NEW-refresh-token");

        // 2. ACT
        com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse response = authService.refreshAccessToken(request);

        // 3. ASSERT: Verify the service gave us the NEW tokens
        org.junit.jupiter.api.Assertions.assertEquals("NEW-access-token", response.accessToken());
        org.junit.jupiter.api.Assertions.assertEquals("NEW-refresh-token", response.refreshToken());
        org.junit.jupiter.api.Assertions.assertEquals("Tokens refreshed successfully!", response.message());
    }
}
