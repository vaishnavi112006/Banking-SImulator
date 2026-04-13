package com.banking.repository;

import com.banking.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNumber(String accountNumber);

    boolean existsByAccountNumber(String accountNumber);

    List<Account> findByActiveTrue();

    List<Account> findByActiveFalse();

    @Query("SELECT a FROM Account a WHERE a.balance < :threshold AND a.active = true")
    List<Account> findAccountsBelowThreshold(@Param("threshold") BigDecimal threshold);

    @Query("SELECT COUNT(a) FROM Account a WHERE a.active = true")
    long countActiveAccounts();

    @Query("SELECT SUM(a.balance) FROM Account a WHERE a.active = true")
    BigDecimal sumAllBalances();
}
