package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.dto.CreditDtos;
import com.devmarkabrasaldo.api.security.JwtUtil;
import com.devmarkabrasaldo.api.service.CreditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @SpringBootTest tells Spring to boot up the ENTIRE application so we can test the real Controller endpoints
@SpringBootTest
// @AutoConfigureMockMvc builds a fake "Web Browser" (MockMvc) for us to send HTTP requests to our API
@AutoConfigureMockMvc
public class CreditControllerTest {

    // MockMvc is our fake web browser/Postman that we use to shoot HTTP requests at our controller
    @Autowired
    private MockMvc mockMvc;

    // We bring in our REAL JwtUtil to create a real authentication token
    @Autowired
    private JwtUtil jwtUtil;

    // ObjectMapper helps us convert Java Objects (like Requests) into JSON strings, and vice versa!
    private ObjectMapper objectMapper = new ObjectMapper();

    // We use a FAKE CreditService so we don't actually hit the database or run business logic
    // We only care about testing if the Controller routes and formats the data correctly
    @MockitoBean
    private CreditService creditService;

    /**
     * PURPOSE: Verify that the POST /api/credit endpoint securely accepts JSON requests
     * and successfully returns the newly created credit account.
     */
    @Test
    public void createCreditLine_ReturnsOk() throws Exception {
        // 1. ARRANGE
        // Generate a REAL JWT token for authentication
        String token = jwtUtil.generateAccessToken("test@test.com");

        // The user wants a $1,000 credit limit at a 15% interest rate
        CreditDtos.CreateCreditRequest request = new CreditDtos.CreateCreditRequest(new BigDecimal("1000.00"), new BigDecimal("0.15"));
        
        // This is what our fake service will pretend to return
        CreditDtos.CreditAccountResponse response = new CreditDtos.CreditAccountResponse(1L, BigDecimal.ZERO, new BigDecimal("1000.00"), new BigDecimal("0.15"), new BigDecimal("1000.00"));

        // Train the mock service
        when(creditService.createCreditLine(eq("test@test.com"), any(CreditDtos.CreateCreditRequest.class))).thenReturn(response);

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(post("/api/credit")
                // Attach the JWT Token in the Authorization header (just like Postman)
                .header("Authorization", "Bearer " + token)
                // Tell the server we are sending JSON data
                .contentType(MediaType.APPLICATION_JSON)
                // Convert our Java 'request' object into a JSON String and put it in the body
                .content(objectMapper.writeValueAsString(request)))
                
                // Assert that the server responds with a 200 OK status
                .andExpect(status().isOk())
                
                // Assert that the JSON response contains the correct data
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.creditLimit").value(1000.00));
    }

    /**
     * PURPOSE: Verify that the GET /api/credit endpoint securely retrieves
     * a list of the user's credit accounts.
     */
    @Test
    public void getCreditAccounts_ReturnsOk() throws Exception {
        // 1. ARRANGE
        String token = jwtUtil.generateAccessToken("test@test.com");

        CreditDtos.CreditAccountResponse response = new CreditDtos.CreditAccountResponse(1L, BigDecimal.ZERO, new BigDecimal("1000.00"), new BigDecimal("0.15"), new BigDecimal("1000.00"));

        // Train the mock service to return a list with 1 credit account
        when(creditService.getCreditAccounts("test@test.com")).thenReturn(List.of(response));

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(get("/api/credit")
                .header("Authorization", "Bearer " + token))
                
                .andExpect(status().isOk())
                // Since it returns a List, we check the first element using $[0]
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].creditLimit").value(1000.00));
    }

    /**
     * PURPOSE: Verify that the POST /api/credit/{id}/pay endpoint successfully processes payments.
     */
    @Test
    public void payCreditLine_ReturnsOk() throws Exception {
        // 1. ARRANGE
        String token = jwtUtil.generateAccessToken("test@test.com");

        // The user wants to pay $100 towards their credit line
        CreditDtos.PayCreditRequest request = new CreditDtos.PayCreditRequest(new BigDecimal("100.00"));

        // Train the mock service to return a success message
        when(creditService.payCreditLine(eq("test@test.com"), eq(1L), any(CreditDtos.PayCreditRequest.class)))
                .thenReturn("Successfully paid $100.00 towards your credit line!");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(post("/api/credit/1/pay")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Successfully paid $100.00 towards your credit line!"));
    }

    /**
     * PURPOSE: Verify that the POST /api/credit/{id}/purchase endpoint correctly processes purchases 
     * by accepting a receiverEmail Query Parameter.
     */
    @Test
    public void purchaseWithCredit_ReturnsOk() throws Exception {
        // 1. ARRANGE
        String token = jwtUtil.generateAccessToken("test@test.com");

        // The user wants to buy something that costs $200
        CreditDtos.PayCreditRequest request = new CreditDtos.PayCreditRequest(new BigDecimal("200.00"));

        when(creditService.purchaseWithCredit(eq("test@test.com"), eq(1L), eq("receiver@test.com"), any(CreditDtos.PayCreditRequest.class)))
                .thenReturn("Successfully purchased/transferred $200.00 using credit line!");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(post("/api/credit/1/purchase")
                .header("Authorization", "Bearer " + token)
                // Attach the receiverEmail query parameter (e.g., /api/credit/1/purchase?receiverEmail=receiver@test.com)
                .param("receiverEmail", "receiver@test.com")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Successfully purchased/transferred $200.00 using credit line!"));
    }
}
