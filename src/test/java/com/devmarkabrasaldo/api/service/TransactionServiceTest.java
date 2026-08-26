package com.devmarkabrasaldo.api.service;

import com.devmarkabrasaldo.api.repository.TransactionRepository;
import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class TransactionServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    /**
     * PURPOSE: Verify that a valid deposit correctly updates the wallet balance
     * and saves a permanent transaction record in the database.
     */
    @org.junit.jupiter.api.Test
    public void depositFunds_Success() {
        // 1. ARRANGE: Create our fake user and the Master System Account
        String email = "mark@test.com";
        com.devmarkabrasaldo.api.entity.User user = new com.devmarkabrasaldo.api.entity.User(email, "password", "Mark");
        com.devmarkabrasaldo.api.entity.WalletAccount userWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(user, new java.math.BigDecimal("100.00"), "USD");

        com.devmarkabrasaldo.api.entity.User systemUser = new com.devmarkabrasaldo.api.entity.User("system@fintech.com", "NO_LOGIN", "SYSTEM");
        com.devmarkabrasaldo.api.entity.WalletAccount systemWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(systemUser, java.math.BigDecimal.ZERO, "USD");
        com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest request = new com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest(new java.math.BigDecimal("50.00"));
        // Train our mock repositories for BOTH accounts!
        org.mockito.Mockito.when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));
        org.mockito.Mockito.when(walletRepository.findByUser(user)).thenReturn(java.util.Optional.of(userWallet));
        org.mockito.Mockito.when(userRepository.findByEmail("system@fintech.com")).thenReturn(java.util.Optional.of(systemUser));
        org.mockito.Mockito.when(walletRepository.findByUser(systemUser)).thenReturn(java.util.Optional.of(systemWallet));
        // 2. ACT: Call the actual deposit method
        String result = transactionService.depositFunds(email, request);
        // 3. ASSERT: The math must be perfect!
        org.junit.jupiter.api.Assertions.assertEquals("Successfully deposited $50.00!", result);

        // User gains $50
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("150.00"), userWallet.getBalance());
        // System explicitly loses $50 (tracks the bank's liability)
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("-50.00"), systemWallet.getBalance());
        // Verify the system saved BOTH updated wallets
        org.mockito.Mockito.verify(walletRepository).save(userWallet);
        org.mockito.Mockito.verify(walletRepository).save(systemWallet);
        org.mockito.Mockito.verify(transactionRepository).save(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.entity.Transaction.class));
    }

    /**
     * PURPOSE: Security Check. Verify that the system instantly rejects
     * deposits of negative amounts to prevent reverse-engineering balance hacks.
     */
    @org.junit.jupiter.api.Test
    public void depositFunds_NegativeAmount_ThrowsException() {
        // 1. ARRANGE: Create a sneaky request trying to deposit negative $10
        com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest request = new com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest(new java.math.BigDecimal("-10.00"));

        // 2 & 3. ACT and ASSERT
        // We wrap the method call in assertThrows. If the service DOES NOT throw an error, this test will fail!
        Exception exception = org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> {
            transactionService.depositFunds("mark@test.com", request);
        });

        // Verify the exact error message matches our security rule
        org.junit.jupiter.api.Assertions.assertEquals("Deposit amount must be greater than zero!", exception.getMessage());
    }

    /**
     * PURPOSE: Verify the core transfer logic. Ensure the sender's balance decreases,
     * the receiver's balance increases, and the transaction is permanently logged.
     */
    @org.junit.jupiter.api.Test
    public void transferFunds_Success() {
        // 1. ARRANGE: Create two users, two wallets, and a request to transfer $75
        String senderEmail = "sender@test.com";
        String receiverEmail = "receiver@test.com";

        com.devmarkabrasaldo.api.entity.User sender = new com.devmarkabrasaldo.api.entity.User(senderEmail, "password", "Sender");
        com.devmarkabrasaldo.api.entity.User receiver = new com.devmarkabrasaldo.api.entity.User(receiverEmail, "password", "Receiver");

        com.devmarkabrasaldo.api.entity.WalletAccount senderWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(sender, new java.math.BigDecimal("200.00"), "USD");
        com.devmarkabrasaldo.api.entity.WalletAccount receiverWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(receiver, new java.math.BigDecimal("50.00"), "USD");

        com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest request = new com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest(receiverEmail, new java.math.BigDecimal("75.00"));

        // Train the mocks to return the correct fake data for BOTH users!
        org.mockito.Mockito.when(userRepository.findByEmail(senderEmail)).thenReturn(java.util.Optional.of(sender));
        org.mockito.Mockito.when(userRepository.findByEmail(receiverEmail)).thenReturn(java.util.Optional.of(receiver));

        org.mockito.Mockito.when(walletRepository.findByUser(sender)).thenReturn(java.util.Optional.of(senderWallet));
        org.mockito.Mockito.when(walletRepository.findByUser(receiver)).thenReturn(java.util.Optional.of(receiverWallet));

        // 2. ACT
        String result = transactionService.transferFunds(senderEmail, request);

        // 3. ASSERT: Did $75 actually move?
        org.junit.jupiter.api.Assertions.assertEquals("Successfully transferred $75.00 to Receiver!", result);

        // Sender: 200 - 75 = 125
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("125.00"), senderWallet.getBalance());

        // Receiver: 50 + 75 = 125
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("125.00"), receiverWallet.getBalance());

        // Verify the system saved BOTH updated wallets, and created the permanent transaction record
        org.mockito.Mockito.verify(walletRepository).save(senderWallet);
        org.mockito.Mockito.verify(walletRepository).save(receiverWallet);
        org.mockito.Mockito.verify(transactionRepository).save(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.entity.Transaction.class));
    }

    /**
     * PURPOSE: Security Check. Verify that users cannot transfer money they do not have.
     * The transaction should be blocked and an exception thrown.
     */
    @org.junit.jupiter.api.Test
    public void transferFunds_InsufficientFunds_ThrowsException() {
        // 1. ARRANGE: Create two users, but the sender only has $20
        String senderEmail = "sender@test.com";
        String receiverEmail = "receiver@test.com";

        com.devmarkabrasaldo.api.entity.User sender = new com.devmarkabrasaldo.api.entity.User(senderEmail, "password", "Sender");
        com.devmarkabrasaldo.api.entity.User receiver = new com.devmarkabrasaldo.api.entity.User(receiverEmail, "password", "Receiver");

        com.devmarkabrasaldo.api.entity.WalletAccount senderWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(sender, new java.math.BigDecimal("20.00"), "USD");
        com.devmarkabrasaldo.api.entity.WalletAccount receiverWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(receiver, new java.math.BigDecimal("50.00"), "USD");

        // The sender tries to send $75, which they don't have!
        com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest request = new com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest(receiverEmail, new java.math.BigDecimal("75.00"));

        org.mockito.Mockito.when(userRepository.findByEmail(senderEmail)).thenReturn(java.util.Optional.of(sender));
        org.mockito.Mockito.when(userRepository.findByEmail(receiverEmail)).thenReturn(java.util.Optional.of(receiver));
        org.mockito.Mockito.when(walletRepository.findByUser(sender)).thenReturn(java.util.Optional.of(senderWallet));
        org.mockito.Mockito.when(walletRepository.findByUser(receiver)).thenReturn(java.util.Optional.of(receiverWallet));

        // 2 & 3. ACT and ASSERT
        Exception exception = org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> {
            transactionService.transferFunds(senderEmail, request);
        });

        // Verify the system correctly blocked it
        org.junit.jupiter.api.Assertions.assertEquals("Insufficient funds!", exception.getMessage());
    }

    /**
     * PURPOSE: Verify that a valid withdrawal correctly deducts the wallet balance
     * and logs the transaction.
     */
    @org.junit.jupiter.api.Test
    public void withdrawFunds_Success() {
        // 1. ARRANGE
        String email = "mark@test.com";
        com.devmarkabrasaldo.api.entity.User user = new com.devmarkabrasaldo.api.entity.User(email, "password", "Mark");
        com.devmarkabrasaldo.api.entity.WalletAccount userWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(user, new java.math.BigDecimal("100.00"), "USD");

        com.devmarkabrasaldo.api.entity.User systemUser = new com.devmarkabrasaldo.api.entity.User("system@fintech.com", "NO_LOGIN", "SYSTEM");
        // Let's say the bank owes users $50 total right now
        com.devmarkabrasaldo.api.entity.WalletAccount systemWallet = new com.devmarkabrasaldo.api.entity.WalletAccount(systemUser, new java.math.BigDecimal("-50.00"), "USD");
        com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest request = new com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest(new java.math.BigDecimal("40.00"));
        org.mockito.Mockito.when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));
        org.mockito.Mockito.when(walletRepository.findByUser(user)).thenReturn(java.util.Optional.of(userWallet));

        org.mockito.Mockito.when(userRepository.findByEmail("system@fintech.com")).thenReturn(java.util.Optional.of(systemUser));
        org.mockito.Mockito.when(walletRepository.findByUser(systemUser)).thenReturn(java.util.Optional.of(systemWallet));
        // 2. ACT
        String result = transactionService.withdrawFunds(email, request);
        // 3. ASSERT
        org.junit.jupiter.api.Assertions.assertEquals("Successfully withdrew $40.00!", result);

        // User loses $40
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("60.00"), userWallet.getBalance());
        // System gains $40 (bank's liability drops from -50 to -10)
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("-10.00"), systemWallet.getBalance());
        org.mockito.Mockito.verify(walletRepository).save(userWallet);
        org.mockito.Mockito.verify(walletRepository).save(systemWallet);
        org.mockito.Mockito.verify(transactionRepository).save(org.mockito.ArgumentMatchers.any(com.devmarkabrasaldo.api.entity.Transaction.class));
    }
    /**
     * PURPOSE: Security Check. Verify that users cannot overdraft their account
     * by withdrawing more money than they currently have.
     */
    @org.junit.jupiter.api.Test
    public void withdrawFunds_InsufficientFunds_ThrowsException() {
        // 1. ARRANGE
        String email = "mark@test.com";
        com.devmarkabrasaldo.api.entity.User user = new com.devmarkabrasaldo.api.entity.User(email, "password", "Mark");
        // User only has $10
        com.devmarkabrasaldo.api.entity.WalletAccount wallet = new com.devmarkabrasaldo.api.entity.WalletAccount(user, new java.math.BigDecimal("10.00"), "USD");
        // Request to withdraw $50
        com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest request = new com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest(new java.math.BigDecimal("50.00"));

        org.mockito.Mockito.when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));
        org.mockito.Mockito.when(walletRepository.findByUser(user)).thenReturn(java.util.Optional.of(wallet));

        // 2 & 3. ACT and ASSERT
        Exception exception = org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> {
            transactionService.withdrawFunds(email, request);
        });

        org.junit.jupiter.api.Assertions.assertEquals("Insufficient funds for withdrawal!", exception.getMessage());
    }
}
