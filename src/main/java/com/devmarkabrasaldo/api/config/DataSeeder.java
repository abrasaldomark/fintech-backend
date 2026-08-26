package com.devmarkabrasaldo.api.config;

import com.devmarkabrasaldo.api.entity.User;
import com.devmarkabrasaldo.api.entity.WalletAccount;
import com.devmarkabrasaldo.api.repository.UserRepository;
import com.devmarkabrasaldo.api.repository.WalletRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.Optional;

// @Configuration tells Spring to scan this file for instructions when it boots up!
@Configuration
public class DataSeeder {

    // A CommandLineRunner is a piece of code that Spring executes automatically on startup.
    @Bean
    public CommandLineRunner initDatabase(UserRepository userRepository, WalletRepository walletRepository) {
        return args -> {
            // Check if our Master System Account already exists in the database
            Optional<User> systemUserOpt = userRepository.findByEmail("system@fintech.com");

            if (systemUserOpt.isEmpty()) {
                // 1. Create the System User (The Bank itself)
                // We scramble the password so literally nobody can ever log into this account.
                User systemUser = new User("system@fintech.com", "NO_LOGIN_ALLOWED", "SYSTEM_ACCOUNT");
                userRepository.save(systemUser);

                // 2. Create the System Wallet starting at $0.00
                // As users deposit cash, this balance will go NEGATIVE (a liability).
                // It tracks exactly how much money the bank "owes" its users!
                WalletAccount systemWallet = new WalletAccount(systemUser, BigDecimal.ZERO, "USD");
                walletRepository.save(systemWallet);

                System.out.println("✅ Master System Account Successfully Initialized!");
            }
        };
    }
}
