package com.devmarkabrasaldo.api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * The Wallet entity represents a user's financial account.
 * In Spring Boot, an @Entity is mapped to a table in the database.
 */
@Entity
@Table(name = "wallets") // Tells PostgreSQL to name this table 'wallets'
public class Wallet {

    @Id // Marks this field as the Primary Key
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Tells PostgreSQL to auto-generate this (1, 2, 3...)
    private Long id;

    /**
     * @OneToOne means a User has exactly ONE Wallet, and a Wallet belongs to exactly ONE User.
     * fetch = FetchType.LAZY means we don't load the User from the database until we actually ask for it.
     * @JoinColumn creates a foreign key column called "user_id" in the wallets table.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // We use BigDecimal for money to prevent precision errors
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(nullable = false)
    private String currency = "USD";

    public Wallet() {}

    public Wallet(User user, BigDecimal balance, String currency) {
        this.user = user;
        this.balance = balance;
        this.currency = currency;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
}
