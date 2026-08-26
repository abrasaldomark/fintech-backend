package com.devmarkabrasaldo.api.dto;

import java.math.BigDecimal;

public class CreditDtos {
    
    public record CreateCreditRequest(
            BigDecimal creditLimit,
            BigDecimal interestRate
    ) {}

    public record PayCreditRequest(
            BigDecimal amount
    ) {}

    public record CreditAccountResponse(
            Long id,
            BigDecimal balance, // Will be negative if they owe money
            BigDecimal creditLimit,
            BigDecimal interestRate,
            BigDecimal availableCredit
    ) {}
}
