package com.banking.repository;

import com.banking.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccount_AccountNumberOrderByCreatedAtDesc(String accountNumber);

    Optional<Transaction> findByTransactionId(String transactionId);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.account.accountNumber = :accountNumber AND t.type = 'DEPOSIT' AND t.status = 'SUCCESS'")
    BigDecimal sumDepositsByAccount(@Param("accountNumber") String accountNumber);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.account.accountNumber = :accountNumber AND t.type = 'WITHDRAWAL' AND t.status = 'SUCCESS'")
    BigDecimal sumWithdrawalsByAccount(@Param("accountNumber") String accountNumber);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.account.accountNumber = :accountNumber")
    long countByAccountNumber(@Param("accountNumber") String accountNumber);

    List<Transaction> findByCreatedAtBetween(LocalDateTime from, LocalDateTime to);
}
