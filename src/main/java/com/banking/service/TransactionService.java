package com.banking.service;

import com.banking.exception.InsufficientFundsException;
import com.banking.exception.InvalidAmountException;
import com.banking.exception.SameAccountTransferException;
import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AccountService accountService;
    private final AlertService alertService;

    public TransactionService(AccountRepository accountRepository, TransactionRepository transactionRepository,
                              AccountService accountService, AlertService alertService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.accountService = accountService;
        this.alertService = alertService;
    }

    @Transactional
    public Transaction deposit(String accountNumber, BigDecimal amount, String description) {
        validateAmount(amount);
        Account account = accountService.getAccount(accountNumber);
        accountService.validateActiveAccount(account);
        BigDecimal before = account.getBalance();
        account.setBalance(before.add(amount));
        accountRepository.save(account);
        Transaction tx = build(account, Transaction.TransactionType.DEPOSIT, amount, before, account.getBalance(),
                description, null, Transaction.TransactionStatus.SUCCESS, null);
        Transaction saved = transactionRepository.save(tx);
        log.info("Deposit OK: {} +{}", accountNumber, amount);
        // Send transaction email notification
        alertService.sendTransactionNotification(account, saved);
        // Send low-balance alert if needed
        alertService.checkAndAlert(account);
        return saved;
    }

    @Transactional(noRollbackFor = InsufficientFundsException.class)
    public Transaction withdraw(String accountNumber, BigDecimal amount, String description) {
        validateAmount(amount);
        Account account = accountService.getAccount(accountNumber);
        accountService.validateActiveAccount(account);
        BigDecimal before = account.getBalance();
        if (before.compareTo(amount) < 0) {
            Transaction failed = transactionRepository.save(build(account, Transaction.TransactionType.WITHDRAWAL, amount,
                    before, before, description, null, Transaction.TransactionStatus.FAILED, "Insufficient funds"));
            // Notify about failed withdrawal too
            alertService.sendTransactionNotification(account, failed);
            throw new InsufficientFundsException(accountNumber, amount, before);
        }
        account.setBalance(before.subtract(amount));
        accountRepository.save(account);
        Transaction saved = transactionRepository.save(build(account, Transaction.TransactionType.WITHDRAWAL, amount,
                before, account.getBalance(), description, null, Transaction.TransactionStatus.SUCCESS, null));
        log.info("Withdrawal OK: {} -{}", accountNumber, amount);
        alertService.sendTransactionNotification(account, saved);
        alertService.checkAndAlert(account);
        return saved;
    }

    @Transactional(noRollbackFor = InsufficientFundsException.class)
    public List<Transaction> transfer(String fromAcc, String toAcc, BigDecimal amount, String description) {
        validateAmount(amount);
        if (fromAcc.equalsIgnoreCase(toAcc)) throw new SameAccountTransferException(fromAcc);
        Account from = accountService.getAccount(fromAcc);
        Account to   = accountService.getAccount(toAcc);
        accountService.validateActiveAccount(from);
        accountService.validateActiveAccount(to);
        BigDecimal fromBefore = from.getBalance();
        BigDecimal toBefore   = to.getBalance();
        if (fromBefore.compareTo(amount) < 0) {
            Transaction failed = transactionRepository.save(build(from, Transaction.TransactionType.TRANSFER_OUT, amount,
                    fromBefore, fromBefore, description, toAcc, Transaction.TransactionStatus.FAILED, "Insufficient funds"));
            alertService.sendTransactionNotification(from, failed);
            throw new InsufficientFundsException(fromAcc, amount, fromBefore);
        }
        from.setBalance(fromBefore.subtract(amount));
        to.setBalance(toBefore.add(amount));
        accountRepository.save(from);
        accountRepository.save(to);
        Transaction out = transactionRepository.save(build(from, Transaction.TransactionType.TRANSFER_OUT, amount,
                fromBefore, from.getBalance(), description, toAcc, Transaction.TransactionStatus.SUCCESS, null));
        Transaction in  = transactionRepository.save(build(to, Transaction.TransactionType.TRANSFER_IN, amount,
                toBefore, to.getBalance(), description, fromAcc, Transaction.TransactionStatus.SUCCESS, null));
        log.info("Transfer OK: {} -> {} amount={}", fromAcc, toAcc, amount);
        alertService.sendTransactionNotification(from, out);
        alertService.sendTransactionNotification(to, in);
        alertService.checkAndAlert(from);
        alertService.checkAndAlert(to);
        return List.of(out, in);
    }

    public List<Transaction> getAllTransactions() { return transactionRepository.findAll(); }

    public List<Transaction> getAccountTransactions(String accountNumber) {
        return transactionRepository.findByAccount_AccountNumberOrderByCreatedAtDesc(accountNumber);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new InvalidAmountException("Amount must be greater than zero. Got: " + amount);
    }

    private Transaction build(Account account, Transaction.TransactionType type, BigDecimal amount,
                              BigDecimal before, BigDecimal after, String desc, String related,
                              Transaction.TransactionStatus status, String failReason) {
        Transaction t = new Transaction();
        t.setTransactionId("TXN" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().replace("-","").substring(0,6).toUpperCase());
        t.setAccount(account);
        t.setType(type);
        t.setAmount(amount);
        t.setBalanceBefore(before);
        t.setBalanceAfter(after);
        t.setDescription(desc);
        t.setRelatedAccountNumber(related);
        t.setStatus(status);
        t.setFailureReason(failReason);
        return t;
    }
}
