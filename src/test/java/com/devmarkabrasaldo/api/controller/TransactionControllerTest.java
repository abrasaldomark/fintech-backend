package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.security.JwtUtil;
import com.devmarkabrasaldo.api.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Boot up the whole app and create our fake Postman (MockMvc)
@SpringBootTest
@AutoConfigureMockMvc
public class TransactionControllerTest {

    @Autowired
    private org.springframework.test.web.servlet.MockMvc mockMvc;

    // We bring in our REAL JwtUtil to generate real tokens for the tests
    @Autowired
    private com.devmarkabrasaldo.api.security.JwtUtil jwtUtil;

    // We mock the service so we don't actually hit the database during controller tests
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.devmarkabrasaldo.api.service.TransactionService transactionService;

    // We create our own ObjectMapper to convert Java Objects into JSON strings!
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();

    /**
     * PURPOSE: Verify that the POST /api/transactions/deposit endpoint successfully
     * parses a JSON deposit request, delegates to the service, and returns HTTP 200 (OK).
     */
    @org.junit.jupiter.api.Test
    public void depositMoney_ReturnsOk_WithMessage() throws Exception {
        // 1. ARRANGE: Create the request payload we expect from the Flutter app
        com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest request =
                new com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest(new java.math.BigDecimal("100.00"));

        // Train the mock service to return a success message
        org.mockito.Mockito.when(transactionService.depositFunds(org.mockito.ArgumentMatchers.eq("mark@test.com"), org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest.class)))
                .thenReturn("Successfully deposited $100.00!");

        // Generate a real JWT token so the Security Filter lets us in!
        String validToken = jwtUtil.generateAccessToken("mark@test.com");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/transactions/deposit")
                        // Attach the token in the header
                        .header("Authorization", "Bearer " + validToken)
                        // Tell Spring we are sending JSON data
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        // Convert our DepositRequest object into a raw JSON string
                        .content(objectMapper.writeValueAsString(request)))
                // Verify we get an HTTP 200 (OK) response
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                // Verify the JSON response contains our success message
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").value("Successfully deposited $100.00!"));
    }

    /**
     * PURPOSE: Verify that the POST /api/transactions/transfer endpoint successfully
     * parses a JSON transfer request and returns HTTP 200 (OK) when the transfer works.
     */
    @org.junit.jupiter.api.Test
    public void transferMoney_ReturnsOk_WithMessage() throws Exception {
        // 1. ARRANGE
        com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest request =
                new com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest("receiver@test.com", new java.math.BigDecimal("50.00"));

        org.mockito.Mockito.when(transactionService.transferFunds(org.mockito.ArgumentMatchers.eq("mark@test.com"), org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest.class)))
                .thenReturn("Successfully transferred $50.00 to Receiver!");

        String validToken = jwtUtil.generateAccessToken("mark@test.com");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").value("Successfully transferred $50.00 to Receiver!"));
    }

    /**
     * PURPOSE: Verify that if the Service throws an Exception (e.g. Insufficient Funds),
     * the Controller correctly catches it and translates it into an HTTP 400 (Bad Request).
     */
    @org.junit.jupiter.api.Test
    public void transferMoney_InsufficientFunds_ReturnsBadRequest() throws Exception {
        // 1. ARRANGE: Create a request to transfer a massive amount of money
        com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest request =
                new com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest("receiver@test.com", new java.math.BigDecimal("5000.00"));

        // Train the mock service to throw an error when this happens
        org.mockito.Mockito.when(transactionService.transferFunds(org.mockito.ArgumentMatchers.eq("mark@test.com"), org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest.class)))
                .thenThrow(new RuntimeException("Insufficient funds!"));

        String validToken = jwtUtil.generateAccessToken("mark@test.com");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                // Verify we get an HTTP 400 (Bad Request) instead of a 200 (OK)!
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
                // Verify our API correctly formatted the error message in the JSON body
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.error").value("Insufficient funds!"));
    }

    /**
     * PURPOSE: Verify that the POST /api/transactions/withdraw endpoint successfully
     * parses a JSON withdrawal request and returns HTTP 200 (OK) when funds are withdrawn.
     */
    @org.junit.jupiter.api.Test
    public void withdrawMoney_ReturnsOk_WithMessage() throws Exception {
        // 1. ARRANGE
        com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest request =
                new com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest(new java.math.BigDecimal("40.00"));

        org.mockito.Mockito.when(transactionService.withdrawFunds(org.mockito.ArgumentMatchers.eq("mark@test.com"), org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest.class)))
                .thenReturn("Successfully withdrew $40.00!");

        String validToken = jwtUtil.generateAccessToken("mark@test.com");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/transactions/withdraw")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").value("Successfully withdrew $40.00!"));
    }

    /**
     * PURPOSE: Verify that if a user tries to withdraw more than they have,
     * the Controller catches the Service Exception and returns HTTP 400 (Bad Request).
     */
    @org.junit.jupiter.api.Test
    public void withdrawMoney_InsufficientFunds_ReturnsBadRequest() throws Exception {
        // 1. ARRANGE
        com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest request =
                new com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest(new java.math.BigDecimal("5000.00"));

        org.mockito.Mockito.when(transactionService.withdrawFunds(org.mockito.ArgumentMatchers.eq("mark@test.com"), org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest.class)))
                .thenThrow(new RuntimeException("Insufficient funds for withdrawal!"));

        String validToken = jwtUtil.generateAccessToken("mark@test.com");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/transactions/withdraw")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.error").value("Insufficient funds for withdrawal!"));
    }
}
