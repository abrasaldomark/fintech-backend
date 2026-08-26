package com.devmarkabrasaldo.api.repository;

import com.devmarkabrasaldo.api.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    java.util.List<Transaction> findBySenderAccountOrReceiverAccountOrderByTimestampDesc(
            com.devmarkabrasaldo.api.entity.Account senderAccount,
            com.devmarkabrasaldo.api.entity.Account receiverAccount
    );

    // FRAUD ENGINE QUERY: Count how many times this account sent money since a specific time
    @org.springframework.data.jpa.repository.Query("SELECT COUNT(t) FROM Transaction t WHERE t.senderAccount = :account AND t.timestamp > :since")
    long countRecentTransfers(
            @org.springframework.data.repository.query.Param("account") com.devmarkabrasaldo.api.entity.Account account,
            @org.springframework.data.repository.query.Param("since") java.time.LocalDateTime since
    );
}
