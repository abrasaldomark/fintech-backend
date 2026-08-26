package com.devmarkabrasaldo.api.service;

import com.devmarkabrasaldo.api.dto.TransactionDtos.TransferRequest;
import com.devmarkabrasaldo.api.entity.Account;
import com.devmarkabrasaldo.api.entity.Transaction;
import com.devmarkabrasaldo.api.entity.User;
import com.devmarkabrasaldo.api.entity.WalletAccount;
import com.devmarkabrasaldo.api.repository.TransactionRepository;
import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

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

    @Transactional
    public String transferFunds(String senderEmail, TransferRequest request) {
        if (senderEmail.equals(request.receiverEmail())) {
            throw new RuntimeException("You cannot transfer money to yourself!");
        }

        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Transfer amount must be greater than zero!");
        }

        User sender = userRepository.findByEmail(senderEmail)
                .orElseThrow(() -> new RuntimeException("Sender not found!"));
        User receiver = userRepository.findByEmail(request.receiverEmail())
                .orElseThrow(() -> new RuntimeException("Receiver not found!"));

        WalletAccount senderWallet = walletRepository.findByUser(sender)
                .orElseThrow(() -> new RuntimeException("Sender wallet not found!"));
        WalletAccount receiverWallet = walletRepository.findByUser(receiver)
                .orElseThrow(() -> new RuntimeException("Receiver wallet not found!"));

        runFraudChecks(senderWallet, request.amount());

        if (senderWallet.getBalance().compareTo(request.amount()) < 0) {
            throw new RuntimeException("Insufficient funds!");
        }

        senderWallet.setBalance(senderWallet.getBalance().subtract(request.amount()));
        receiverWallet.setBalance(receiverWallet.getBalance().add(request.amount()));

        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);

        Transaction transaction = new Transaction(senderWallet,
                receiverWallet,
                request.amount(),
                Transaction.Status.COMPLETED,
                Transaction.Type.TRANSFER);
        transactionRepository.save(transaction);

        return "Successfully transferred $" + request.amount() + " to " + receiver.getName() + "!";
    }

    public java.util.List<com.devmarkabrasaldo.api.dto.TransactionDtos.TransactionHistoryResponse> getTransactionHistory(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        WalletAccount userWallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found!"));

        java.util.List<Transaction> rawTransactions = transactionRepository
                .findBySenderAccountOrReceiverAccountOrderByTimestampDesc(userWallet, userWallet);

        return rawTransactions.stream().map(tx -> new com.devmarkabrasaldo.api.dto.TransactionDtos.TransactionHistoryResponse(
                tx.getId(),
                tx.getType().name(),
                tx.getSenderAccount() != null ? tx.getSenderAccount().getUser().getName() : null,
                tx.getReceiverAccount().getUser().getName(),
                tx.getAmount(),
                tx.getStatus().name(),
                tx.getTimestamp()
        )).toList();
    }

    @Transactional
    public String depositFunds(String email, com.devmarkabrasaldo.api.dto.TransactionDtos.DepositRequest request) {
        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Deposit amount must be greater than zero!");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        WalletAccount userWallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found!"));

        User systemUser = userRepository.findByEmail("system@fintech.com")
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Account Missing!"));
        WalletAccount systemWallet = walletRepository.findByUser(systemUser)
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Wallet Missing!"));

        systemWallet.setBalance(systemWallet.getBalance().subtract(request.amount()));
        userWallet.setBalance(userWallet.getBalance().add(request.amount()));

        walletRepository.save(systemWallet);
        walletRepository.save(userWallet);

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

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found!"));
        WalletAccount userWallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found!"));

        if (userWallet.getBalance().compareTo(request.amount()) < 0) {
            throw new RuntimeException("Insufficient funds for withdrawal!");
        }

        User systemUser = userRepository.findByEmail("system@fintech.com")
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Account Missing!"));
        WalletAccount systemWallet = walletRepository.findByUser(systemUser)
                .orElseThrow(() -> new RuntimeException("CRITICAL ERROR: System Wallet Missing!"));

        userWallet.setBalance(userWallet.getBalance().subtract(request.amount()));
        systemWallet.setBalance(systemWallet.getBalance().add(request.amount()));

        walletRepository.save(userWallet);
        walletRepository.save(systemWallet);

        Transaction transaction = new Transaction(userWallet,
                systemWallet,
                request.amount(),
                Transaction.Status.COMPLETED,
                Transaction.Type.WITHDRAWAL);
        transactionRepository.save(transaction);

        return "Successfully withdrew $" + request.amount() + "!";
    }

    private void runFraudChecks(Account senderAccount, BigDecimal amount) {
        if (amount.compareTo(new BigDecimal("10000.00")) > 0) {
            throw new RuntimeException("FRAUD ALERT: Transaction exceeds $10,000.00 and requires manual review.");
        }

        java.time.LocalDateTime sixtySecondsAgo = java.time.LocalDateTime.now().minusSeconds(60);
        long recentTransfers = transactionRepository.countRecentTransfers(senderAccount, sixtySecondsAgo);

        if (recentTransfers >= 3) {
            throw new RuntimeException("FRAUD ALERT: Account frozen due to suspicious velocity (more than 3 transfers in 60s).");
        }
    }
}
