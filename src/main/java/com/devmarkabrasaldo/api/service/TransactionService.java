package com.devmarkabrasaldo.api.service;

import com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest;
import com.devmarkabrasaldo.api.entity.Transaction;
import com.devmarkabrasaldo.api.entity.User;
import com.devmarkabrasaldo.api.entity.Wallet;
import com.devmarkabrasaldo.api.repository.TransactionRepository;
import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

// @Service tells Spring: "This class contains our core business logic! Please create it and manage it for us."
@Service
public class TransactionService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public TransactionService(UserRepository userRepository, WalletRepository walletRepository, TransactionRepository transactionRepository) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    /**
     * @Transactional is the most important annotation in a Fintech app!
     * It ensures ACID properties. If ANY part of this method fails (like a database crash),
     * Spring will instantly "rollback" all database changes.
     * Money won't be deducted from the sender unless it successfully reaches the receiver!
     */
    @Transactional
    public String transferFunds(String senderEmail, TransferRequest request) {

        // 1. You cannot send money to yourself
        if (senderEmail.equals(request.receiverEmail())) {
            throw new RuntimeException("You cannot transfer money to yourself!");
        }

        // 2. The amount must be greater than zero
        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Transfer amount must be greater than zero!");
        }

        // 3. Find both users in the database
        User sender = userRepository.findByEmail(senderEmail)
                .orElseThrow(() -> new RuntimeException("Sender not found!"));
        User receiver = userRepository.findByEmail(request.receiverEmail())
                .orElseThrow(() -> new RuntimeException("Receiver not found!"));

        // 4. Find both wallets
        Wallet senderWallet = walletRepository.findByUser(sender)
                .orElseThrow(() -> new RuntimeException("Sender wallet not found!"));
        Wallet receiverWallet = walletRepository.findByUser(receiver)
                .orElseThrow(() -> new RuntimeException("Receiver wallet not found!"));

        // 🔥 FRAUD ENGINE: Evaluate risk BEFORE letting the transaction proceed!
        runFraudChecks(senderWallet, request.amount());

        // 5. Check if sender has enough money
        if (senderWallet.getBalance().compareTo(request.amount()) < 0) {
            throw new RuntimeException("Insufficient funds!");
        }

        // 6. Perform the transfer (Subtract from sender, Add to receiver)
        senderWallet.setBalance(senderWallet.getBalance().subtract(request.amount()));
        receiverWallet.setBalance(receiverWallet.getBalance().add(request.amount()));

        // 7. Save both updated wallets to the database
        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);

        // 8. Create a permanent transaction history record
        Transaction transaction = new Transaction(senderWallet,
                receiverWallet,
                request.amount(),
                Transaction.Status.COMPLETED,
                Transaction.Type.TRANSFER);
        transactionRepository.save(transaction);

        return "Successfully transferred $" + request.amount() + " to " + receiver.getName() + "!";
    }

    // Fetches the transaction history for a specific user
    public java.util.List<com.devmarkabrasaldo.api.dto.TransactionDtos.TransactionHistoryResponse> getTransactionHistory(String email) {

        // 1. Find the user and their wallet
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        Wallet userWallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found!"));

        // 2. Fetch all transactions involving this wallet
        java.util.List<Transaction> rawTransactions = transactionRepository
                .findBySenderWalletOrReceiverWalletOrderByTimestampDesc(userWallet, userWallet);

        // 3. Convert the raw database entities into clean DTOs
        return rawTransactions.stream().map(tx -> new com.devmarkabrasaldo.api.dto.TransactionDtos.TransactionHistoryResponse(
                tx.getId(),
                tx.getType().name(),
                tx.getSenderWallet() != null ? tx.getSenderWallet().getUser().getName() : null,

                tx.getReceiverWallet().getUser().getName(),
                tx.getAmount(),
                tx.getStatus().name(),
                tx.getTimestamp()
        )).toList();
    }

    /**
     * @Transactional guarantees that if the server crashes right after we add money to the wallet,
     * but BEFORE we save the transaction history, the database will instantly roll back the wallet balance.
     * This prevents users from getting free money without a paper trail!
     */
    @Transactional
    public String depositFunds(String email, com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest request) {

        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Deposit amount must be greater than zero!");
        }

        // 1. Look up the User
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        Wallet userWallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found!"));

        // 2. Look up the Master System Account
        User systemUser = userRepository.findByEmail("system@fintech.com")
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Account Missing!"));
        Wallet systemWallet = walletRepository.findByUser(systemUser)
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Wallet Missing!"));

        // 3. DOUBLE-ENTRY MATH: Subtract from System, Add to User
        systemWallet.setBalance(systemWallet.getBalance().subtract(request.amount()));
        userWallet.setBalance(userWallet.getBalance().add(request.amount()));

        walletRepository.save(systemWallet);
        walletRepository.save(userWallet);

        // 4. Create the Transaction (Sender = System, Receiver = User)
        Transaction transaction = new Transaction(systemWallet,
                userWallet,
                request.amount(),
                Transaction.Status.COMPLETED,
                Transaction.Type.DEPOSIT);
        transactionRepository.save(transaction);

        return "Successfully deposited $" + request.amount() + "!";
    }

    @Transactional
    public String withdrawFunds(String email, com.devmarkabrasaldo.api.dto.TransactionDtos.WithdrawRequest request) {

        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Withdrawal amount must be greater than zero!");
        }

        // 1. Look up the User
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        Wallet userWallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found!"));

        if (userWallet.getBalance().compareTo(request.amount()) < 0) {
            throw new RuntimeException("Insufficient funds for withdrawal!");
        }

        // 2. Look up the Master System Account
        User systemUser = userRepository.findByEmail("system@fintech.com")
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Account Missing!"));
        Wallet systemWallet = walletRepository.findByUser(systemUser)
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Wallet Missing!"));

        // 3. DOUBLE-ENTRY MATH: Subtract from User, Add to System
        userWallet.setBalance(userWallet.getBalance().subtract(request.amount()));
        systemWallet.setBalance(systemWallet.getBalance().add(request.amount()));

        walletRepository.save(userWallet);
        walletRepository.save(systemWallet);

        // 4. Create the Transaction (Sender = User, Receiver = System)
        Transaction transaction = new Transaction(userWallet,
                systemWallet,
                request.amount(),
                Transaction.Status.COMPLETED,
                Transaction.Type.WITHDRAWAL);
        transactionRepository.save(transaction);

        return "Successfully withdrew $" + request.amount() + "!";
    }

    /**
     * FRAUD ENGINE: Evaluates transaction risk in real-time.
     * Throws an Exception if any fraud rules are violated, instantly freezing the transaction.
     */
    private void runFraudChecks(Wallet senderWallet, BigDecimal amount) {

        // RULE 1: The High-Value Threshold ($10,000)
        if (amount.compareTo(new BigDecimal("10000.00")) > 0) {
            throw new RuntimeException("FRAUD ALERT: Transaction exceeds $10,000.00 and requires manual review.");
        }

        // RULE 2: The Velocity Check (Max 3 transfers per minute)
        // Look back exactly 60 seconds into the past
        java.time.LocalDateTime sixtySecondsAgo = java.time.LocalDateTime.now().minusSeconds(60);

        long recentTransfers = transactionRepository.countRecentTransfers(senderWallet, sixtySecondsAgo);

        if (recentTransfers >= 3) {
            throw new RuntimeException("FRAUD ALERT: Account frozen due to suspicious velocity (more than 3 transfers in 60s).");
        }
    }


}
