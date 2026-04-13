package com.banking.config;

import com.banking.model.Account;
import com.banking.service.AccountService;
import com.banking.service.TransactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AccountService accountService;
    private final TransactionService transactionService;

    public DataInitializer(AccountService accountService, TransactionService transactionService) {
        this.accountService = accountService;
        this.transactionService = transactionService;
    }

    @Override
    public void run(String... args) {
        try {
            Account a1 = accountService.createAccount("Raj Kumar",    "raj@example.com",   new BigDecimal("15000.00"), Account.AccountType.SAVINGS);
            Account a2 = accountService.createAccount("Priya Sharma", "priya@example.com", new BigDecimal("8500.00"),  Account.AccountType.CHECKING);
            Account a3 = accountService.createAccount("Amit Patel",   "amit@example.com",  new BigDecimal("400.00"),   Account.AccountType.CURRENT);

            transactionService.deposit(a1.getAccountNumber(),  new BigDecimal("5000.00"), "Salary credit");
            transactionService.withdraw(a1.getAccountNumber(), new BigDecimal("2000.00"), "EMI payment");
            transactionService.deposit(a2.getAccountNumber(),  new BigDecimal("3000.00"), "Freelance payment");
            transactionService.transfer(a1.getAccountNumber(), a2.getAccountNumber(), new BigDecimal("1500.00"), "Monthly rent");
            transactionService.deposit(a3.getAccountNumber(),  new BigDecimal("100.00"),  "Top-up");

            log.info("Sample data ready — Account1: {} | Account2: {} | Account3: {}", a1.getAccountNumber(), a2.getAccountNumber(), a3.getAccountNumber());
        } catch (Exception ex) {
            log.error("Seeding failed (app still starts): {}", ex.getMessage());
        }
    }
}
