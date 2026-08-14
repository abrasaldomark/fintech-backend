package com.devmarkabrasaldo.api.repository;

import com.devmarkabrasaldo.api.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * A Repository is a Spring Boot interface that handles all Database operations.
 * By extending JpaRepository, we instantly get tools to save, delete, and find Wallets,
 * without writing a single line of SQL!
 */
public interface WalletRepository extends JpaRepository<Wallet, Long> {
    
    // Finds a Wallet by looking up the User who owns it!
    Optional<Wallet> findByUser(com.devmarkabrasaldo.api.entity.User user);
}
