package com.devmarkabrasaldo.api.dto;

import java.math.BigDecimal;

public class TransactionDtos {

    // The Flutter app will send us the receiver's email and the amount to send!
    public record TransferRequest(String receiverEmail, BigDecimal amount) {}

    // A clean, simplified view of a transaction for the Flutter app
    public record TransactionHistoryResponse(
            Long id,
            String type,
            String senderName,
            String receiverName,
            BigDecimal amount,
            String status,
            java.time.LocalDateTime timestamp
    ) {}

    // What the Flutter app sends us when a user deposits money.
    // By using a DTO instead of a raw BigDecimal, we can easily add more fields later
    // (like "paymentMethod" or "currency") without breaking the app!
    public record DepositRequest(BigDecimal amount) {}

    // Sent by Flutter when taking money out of the app
    public record WithdrawRequest(
            java.math.BigDecimal amount
    ) {}

}
