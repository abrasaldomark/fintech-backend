package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest;
import com.devmarkabrasaldo.api.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// @RestController tells Spring this class receives web requests and returns JSON data.
@RestController
// @RequestMapping sets the prefix URL for this file. Every endpoint will start with /api/transactions
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    // @PostMapping means this endpoint only accepts POST requests (used for sending data/creating things).
    // The final URL will be: POST http://localhost:8080/api/transactions/transfer
    // @RequestBody tells Spring to grab the JSON data from the request body and convert it into a TransferRequest object.
    @PostMapping("/transfer")
    public ResponseEntity<?> transferMoney(@RequestBody TransferRequest request) {
        try {
            // Grab the currently logged-in sender's email from the JWT!
            String senderEmail = SecurityContextHolder.getContext().getAuthentication().getName();

            // Run the transfer
            String result = transactionService.transferFunds(senderEmail, request);

            return ResponseEntity.ok(Map.of("message", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // URL: GET http://localhost:8080/api/transactions/history
    // @GetMapping tells Spring this endpoint is for fetching/reading data using an HTTP GET request
    @GetMapping("/history")
    public ResponseEntity<?> getTransactionHistory() {
        try {
            // Grab the currently logged-in user's email
            String email = SecurityContextHolder.getContext().getAuthentication().getName();

            // Ask the service for the history
            var history = transactionService.getTransactionHistory(email);

            return ResponseEntity.ok(history);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // URL: POST http://localhost:8080/api/transactions/deposit
    // @PostMapping is used because a deposit creates a new transaction record and modifies the database.
    @PostMapping("/deposit")
    public ResponseEntity<?> depositMoney(@RequestBody com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest request) {
        try {
            // 1. Securely grab the email of the person making the request from their JWT token
            String email = SecurityContextHolder.getContext().getAuthentication().getName();

            // 2. Hand the request off to our TransactionService to do the heavy lifting
            String result = transactionService.depositFunds(email, request);

            // 3. Return an HTTP 200 (OK) status with the success message formatted as JSON
            return ResponseEntity.ok(Map.of("message", result));

        } catch (Exception e) {
            // If the service throws an error (like trying to deposit -$50), catch it and return an HTTP 400 (Bad Request)
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // URL: POST http://localhost:8080/api/transactions/withdraw
    // @PostMapping is used because we are modifying the database (removing money).
    @PostMapping("/withdraw")
    public ResponseEntity<?> withdrawMoney(@RequestBody com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest request) {
        try {
            // 1. Securely grab the email of the person making the request from their JWT token
            String email = SecurityContextHolder.getContext().getAuthentication().getName();

            // 2. Hand the request off to our TransactionService
            String result = transactionService.withdrawFunds(email, request);

            // 3. Return an HTTP 200 (OK) status with the success message formatted as JSON
            return ResponseEntity.ok(Map.of("message", result));

        } catch (Exception e) {
            // If the service throws an error (like trying to withdraw more than they have), return an HTTP 400
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}
