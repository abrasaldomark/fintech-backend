package com.devmarkabrasaldo.api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "wallets")
@PrimaryKeyJoinColumn(name = "account_id")
public class WalletAccount extends Account {

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO;

    public WalletAccount() {}

    public WalletAccount(User user, BigDecimal balance, String currency) {
        super(user, currency);
        this.balance = balance;
    }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}
