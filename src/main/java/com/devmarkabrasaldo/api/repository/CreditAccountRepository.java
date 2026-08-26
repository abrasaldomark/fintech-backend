package com.devmarkabrasaldo.api.repository;

import com.devmarkabrasaldo.api.entity.CreditAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CreditAccountRepository extends JpaRepository<CreditAccount, Long> {
    List<CreditAccount> findByUserId(Long userId);
}
