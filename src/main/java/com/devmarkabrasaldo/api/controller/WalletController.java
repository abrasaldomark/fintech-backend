package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.util.Map;

@RestController // Tells Spring this class handles web requests and returns JSON data
@RequestMapping("/api/wallet") // ALL URLs in this file will start with /api/wallet
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    // This creates the URL: GET http://localhost:8080/api/wallet/balance
    // @GetMapping means this endpoint only accepts GET requests (used for reading data, not modifying it)
    @GetMapping("/balance")
    public ResponseEntity<?> getBalance() {

        // 1. Grab the currently logged-in user's email directly from Spring Security's memory!
        // (Our JwtAuthenticationFilter put it there earlier)
        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        // 2. Ask the WalletService for the balance
        BigDecimal balance = walletService.getWalletBalance(email);

        // 3. Send it back to the user (e.g., the Flutter app)
        return ResponseEntity.ok(Map.of(
                "email", email,
                "balance", balance
        ));
    }
}
