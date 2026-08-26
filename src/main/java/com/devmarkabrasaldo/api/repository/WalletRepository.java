package com.devmarkabrasaldo.api.repository;

import com.devmarkabrasaldo.api.entity.WalletAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<WalletAccount, Long> {
    
    // Finds a Wallet by looking up the User who owns it!
    Optional<WalletAccount> findByUser(com.devmarkabrasaldo.api.entity.User user);
}
