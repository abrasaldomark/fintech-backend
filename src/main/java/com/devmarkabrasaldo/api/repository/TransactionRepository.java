package com.devmarkabrasaldo.api.repository;

import com.devmarkabrasaldo.api.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * The TransactionRepository handles database interactions for Transactions.
 * Just like WalletRepository, it gets all basic CRUD (Create, Read, Update, Delete)
 * functions for free from Spring Data JPA.
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Spring magically turns this insanely long method name into a complex SQL query!
    // It finds all transactions involving your wallet and sorts them from newest to oldest.
    java.util.List<Transaction> findBySenderWalletOrReceiverWalletOrderByTimestampDesc(
            com.devmarkabrasaldo.api.entity.Wallet senderWallet,
            com.devmarkabrasaldo.api.entity.Wallet receiverWallet
    );

    // FRAUD ENGINE QUERY: Count how many times this wallet sent money since a specific time
    @org.springframework.data.jpa.repository.Query("SELECT COUNT(t) FROM Transaction t WHERE t.senderWallet = :wallet AND t.timestamp > :since")
    long countRecentTransfers(
            @org.springframework.data.repository.query.Param("wallet") com.devmarkabrasaldo.api.entity.Wallet wallet,
            @org.springframework.data.repository.query.Param("since") java.time.LocalDateTime since
    );

}
