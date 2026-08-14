package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Boot up the Spring application context and auto-configure our fake Postman (MockMvc)
@SpringBootTest
@AutoConfigureMockMvc
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // We mock the service layer because we already tested it! We just want to test the Web/HTTP layer here.
    @MockitoBean
    private AuthService authService;

    // The tool we use to convert our Java objects into raw JSON strings so MockMvc can send them.
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * PURPOSE: Verify that POST /api/auth/register parses the JSON body correctly,
     * calls the service, and returns an HTTP 200 OK with both tokens.
     */
    @org.junit.jupiter.api.Test
    public void register_ReturnsOk_WithTokens() throws Exception {
        // 1. ARRANGE: Create the exact JSON payload the Flutter app will send
        com.devmarkabrasaldo.api.dto.AuthDtos.RegisterRequest request =
                new com.devmarkabrasaldo.api.dto.AuthDtos.RegisterRequest("Mark", "mark@test.com", "password123");

        com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse mockResponse =
                new com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse("access-123", "refresh-456", "User registered successfully!");

        // Tell our mock service what to return when the controller calls it
        org.mockito.Mockito.when(authService.registerUser(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.AuthDtos.RegisterRequest.class)))
                .thenReturn(mockResponse);

        // 2 & 3. ACT & ASSERT: Fire the HTTP POST request!
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/register")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                // Verify HTTP 200 OK
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                // Verify the JSON response contains our two tokens!
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.accessToken").value("access-123"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.refreshToken").value("refresh-456"));
    }

    /**
     * PURPOSE: Verify that POST /api/auth/login behaves exactly the same way when successful.
     */
    @org.junit.jupiter.api.Test
    public void login_ReturnsOk_WithTokens() throws Exception {
        // 1. ARRANGE
        com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest request =
                new com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest("mark@test.com", "password123");

        com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse mockResponse =
                new com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse("access-123", "refresh-456", "Login successful!");

        org.mockito.Mockito.when(authService.loginUser(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.AuthDtos.LoginRequest.class)))
                .thenReturn(mockResponse);

        // 2 & 3. ACT & ASSERT
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.accessToken").value("access-123"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.refreshToken").value("refresh-456"));
    }

    /**
     * PURPOSE: Verify that our brand new POST /api/auth/refresh endpoint successfully
     * trades an old refresh token for a new set of tokens!
     */
    @org.junit.jupiter.api.Test
    public void refresh_ReturnsOk_WithNewTokens() throws Exception {
        // 1. ARRANGE: Flutter sends the old refresh token
        com.devmarkabrasaldo.api.dto.AuthDtos.RefreshTokenRequest request =
                new com.devmarkabrasaldo.api.dto.AuthDtos.RefreshTokenRequest("old-refresh-token");

        // The service successfully issues a NEW set of tokens
        com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse mockResponse =
                new com.devmarkabrasaldo.api.dto.AuthDtos.AuthResponse("NEW-access-123", "NEW-refresh-456", "Tokens refreshed successfully!");

        org.mockito.Mockito.when(authService.refreshAccessToken(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.AuthDtos.RefreshTokenRequest.class)))
                .thenReturn(mockResponse);

        // 2 & 3. ACT & ASSERT
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/refresh")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.accessToken").value("NEW-access-123"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.refreshToken").value("NEW-refresh-456"));
    }
}
