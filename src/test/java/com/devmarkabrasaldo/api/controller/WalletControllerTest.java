package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.security.JwtUtil;
import com.devmarkabrasaldo.api.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @SpringBootTest tells Spring: "Boot up the ENTIRE application just like you would in production!"
// It loads all our Controllers, Services, Security configs, and Database connections so we can test how they interact.
@SpringBootTest

// @AutoConfigureMockMvc tells Spring to build a fake "Web Browser" / "Postman" (called MockMvc) for us.
// We can use this MockMvc object to shoot HTTP requests at our Controllers without actually starting a real web server on port 8080!
@AutoConfigureMockMvc
public class WalletControllerTest {

    // MockMvc is our fake web browser/Postman that we use to shoot HTTP requests at our controller
    @Autowired
    private MockMvc mockMvc;

    // We bring in our REAL JwtUtil to create a real token!
    @Autowired
    private JwtUtil jwtUtil;

    // We still use a FAKE WalletService so we don't hit the database
    @MockitoBean
    private WalletService walletService;

    /**
     * PURPOSE: Verify that the GET /api/wallet/balance endpoint requires a valid JWT token,
     * calls the wallet service, and returns HTTP 200 (OK) with the correct JSON balance.
     */
    @Test
    public void getBalance_ReturnsOk_WithBalance() throws Exception {
        // 1. ARRANGE
        when(walletService.getWalletBalance("mark@test.com")).thenReturn(new BigDecimal("999.00"));

        // Generate a REAL token using our actual secret key!
        String validToken = jwtUtil.generateAccessToken("mark@test.com");

        // 2 & 3. ACT and ASSERT
        mockMvc.perform(get("/api/wallet/balance")
                        // Pass the token exactly like Postman does!
                        .header("Authorization", "Bearer " + validToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("mark@test.com"))
                .andExpect(jsonPath("$.balance").value(999.00));
    }
}
