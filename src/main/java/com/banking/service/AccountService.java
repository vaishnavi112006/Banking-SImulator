package com.banking.service;

import com.banking.exception.AccountInactiveException;
import com.banking.exception.AccountNotFoundException;
import com.banking.model.Account;
import com.banking.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account createAccount(String holderName, String email, BigDecimal initialBalance, Account.AccountType accountType) {
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) initialBalance = BigDecimal.ZERO;
        String accountNumber = generateUniqueAccountNumber();
        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setHolderName(holderName);
        account.setEmail(email);
        account.setBalance(initialBalance);
        account.setAccountType(accountType != null ? accountType : Account.AccountType.SAVINGS);
        account.setActive(true);
        Account saved = accountRepository.save(account);
        log.info("Created account: {} for {}", accountNumber, holderName);
        return saved;
    }

    public Account getAccount(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
    }

    public List<Account> getAllAccounts() { return accountRepository.findAll(); }

    public BigDecimal getBalance(String accountNumber) { return getAccount(accountNumber).getBalance(); }

    @Transactional
    public Account deactivateAccount(String accountNumber) {
        Account a = getAccount(accountNumber); a.setActive(false);
        log.info("Account deactivated: {}", accountNumber);
        return accountRepository.save(a);
    }

    @Transactional
    public Account reactivateAccount(String accountNumber) {
        Account a = getAccount(accountNumber); a.setActive(true);
        log.info("Account reactivated: {}", accountNumber);
        return accountRepository.save(a);
    }

    public void validateActiveAccount(Account account) {
        if (!account.isActive()) throw new AccountInactiveException(account.getAccountNumber());
    }

    public Map<String, Object> getBankSummary() {
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalAccounts", accountRepository.count());
        summary.put("activeAccounts", accountRepository.countActiveAccounts());
        BigDecimal total = accountRepository.sumAllBalances();
        summary.put("totalBalance", total != null ? total : BigDecimal.ZERO);
        return summary;
    }

    private String generateUniqueAccountNumber() {
        String accountNumber;
        do {
            long num = (long)(Math.random() * 900_000_000L) + 100_000_000L;
            accountNumber = "ACC" + num;
        } while (accountRepository.existsByAccountNumber(accountNumber));
        return accountNumber;
    }
}
