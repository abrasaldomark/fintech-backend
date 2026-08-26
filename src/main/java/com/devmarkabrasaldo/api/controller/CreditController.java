package com.devmarkabrasaldo.api.controller;

import com.devmarkabrasaldo.api.dto.CreditDtos;
import com.devmarkabrasaldo.api.service.CreditService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/credit")
public class CreditController {

    private final CreditService creditService;

    public CreditController(CreditService creditService) {
        this.creditService = creditService;
    }

    @PostMapping
    public ResponseEntity<?> createCreditLine(@RequestBody CreditDtos.CreateCreditRequest request) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            CreditDtos.CreditAccountResponse response = creditService.createCreditLine(email, request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<?> getCreditAccounts() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            var accounts = creditService.getCreditAccounts(email);
            return ResponseEntity.ok(accounts);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<?> payCreditLine(@PathVariable("id") Long creditAccountId, @RequestBody CreditDtos.PayCreditRequest request) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            String result = creditService.payCreditLine(email, creditAccountId, request);
            return ResponseEntity.ok(Map.of("message", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/purchase")
    public ResponseEntity<?> purchaseWithCredit(@PathVariable("id") Long creditAccountId, 
                                                @RequestParam("receiverEmail") String receiverEmail, 
                                                @RequestBody CreditDtos.PayCreditRequest request) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            String result = creditService.purchaseWithCredit(email, creditAccountId, receiverEmail, request);
            return ResponseEntity.ok(Map.of("message", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
