package com.banking;

import com.banking.exception.AccountInactiveException;
import com.banking.exception.InsufficientFundsException;
import com.banking.exception.InvalidAmountException;
import com.banking.exception.ReportNotFoundException;
import com.banking.exception.SameAccountTransferException;
import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.service.AccountService;
import com.banking.service.ReportService;
import com.banking.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BankingSimulatorApplicationTests {

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private ReportService reportService;

    private Account createTestAccount(String name, String email, double initialBalance) {
        return accountService.createAccount(name, email,
                BigDecimal.valueOf(initialBalance), Account.AccountType.SAVINGS);
    }

    @Test
    void contextLoads() {
        assertNotNull(accountService);
        assertNotNull(transactionService);
        assertNotNull(reportService);
    }

    @Test
    void testCreateAccount() {
        Account account = createTestAccount("Test User", "test@example.com", 1000.00);
        assertNotNull(account.getId());
        assertNotNull(account.getAccountNumber());
        assertTrue(account.getAccountNumber().startsWith("ACC"));
        assertEquals("Test User", account.getHolderName());
        assertEquals(0, BigDecimal.valueOf(1000.00).compareTo(account.getBalance()));
        assertTrue(account.isActive());
    }

    @Test
    void testDeposit() {
        Account account = createTestAccount("Deposit User", "deposit@example.com", 1000.00);
        Transaction tx = transactionService.deposit(
                account.getAccountNumber(), BigDecimal.valueOf(500.00), "Test deposit");

        assertEquals(Transaction.TransactionStatus.SUCCESS, tx.getStatus());
        assertEquals(Transaction.TransactionType.DEPOSIT, tx.getType());
        assertEquals(0, BigDecimal.valueOf(1500.00).compareTo(
                accountService.getBalance(account.getAccountNumber())));
    }

    @Test
    void testWithdrawal() {
        Account account = createTestAccount("Withdraw User", "withdraw@example.com", 2000.00);
        Transaction tx = transactionService.withdraw(
                account.getAccountNumber(), BigDecimal.valueOf(800.00), "Test withdrawal");

        assertEquals(Transaction.TransactionStatus.SUCCESS, tx.getStatus());
        assertEquals(Transaction.TransactionType.WITHDRAWAL, tx.getType());
        assertEquals(0, BigDecimal.valueOf(1200.00).compareTo(
                accountService.getBalance(account.getAccountNumber())));
    }

    @Test
    void testOverdraftThrowsException() {
        Account account = createTestAccount("Overdraft User", "overdraft@example.com", 500.00);

        assertThrows(InsufficientFundsException.class, () ->
                transactionService.withdraw(account.getAccountNumber(),
                        BigDecimal.valueOf(1000.00), "Overdraft test")
        );

        // Balance must remain unchanged after failed withdrawal
        assertEquals(0, BigDecimal.valueOf(500.00).compareTo(
                accountService.getBalance(account.getAccountNumber())));
    }

    @Test
    void testTransfer() {
        Account sender = createTestAccount("Sender", "sender@example.com", 3000.00);
        Account receiver = createTestAccount("Receiver", "receiver@example.com", 1000.00);

        List<Transaction> txList = transactionService.transfer(
                sender.getAccountNumber(), receiver.getAccountNumber(),
                BigDecimal.valueOf(1500.00), "Test transfer"
        );

        assertEquals(2, txList.size());
        assertEquals(0, BigDecimal.valueOf(1500.00).compareTo(
                accountService.getBalance(sender.getAccountNumber())));
        assertEquals(0, BigDecimal.valueOf(2500.00).compareTo(
                accountService.getBalance(receiver.getAccountNumber())));
    }

    @Test
    void testInvalidAmountThrowsException() {
        Account account = createTestAccount("Invalid Amount User", "invalid@example.com", 1000.00);

        assertThrows(InvalidAmountException.class, () ->
                transactionService.deposit(account.getAccountNumber(),
                        BigDecimal.valueOf(-100.00), "Negative deposit")
        );
        assertThrows(InvalidAmountException.class, () ->
                transactionService.withdraw(account.getAccountNumber(),
                        BigDecimal.ZERO, "Zero withdrawal")
        );
    }

    @Test
    void testSameAccountTransferThrowsException() {
        Account account = createTestAccount("Same Account User", "same@example.com", 5000.00);

        assertThrows(SameAccountTransferException.class, () ->
                transactionService.transfer(
                        account.getAccountNumber(), account.getAccountNumber(),
                        BigDecimal.valueOf(100.00), "Self transfer"
                )
        );
    }

    @Test
    void testDeactivateAndReactivateAccount() {
        Account account = createTestAccount("Toggle User", "toggle@example.com", 1000.00);
        assertTrue(account.isActive());

        Account deactivated = accountService.deactivateAccount(account.getAccountNumber());
        assertFalse(deactivated.isActive());

        Account reactivated = accountService.reactivateAccount(account.getAccountNumber());
        assertTrue(reactivated.isActive());
    }

    @Test
    void testTransactionOnInactiveAccountThrowsException() {
        Account account = createTestAccount("Inactive User", "inactive@example.com", 1000.00);
        accountService.deactivateAccount(account.getAccountNumber());

        assertThrows(AccountInactiveException.class, () ->
                transactionService.deposit(account.getAccountNumber(),
                        BigDecimal.valueOf(500.00), "Deposit to inactive account")
        );
    }

    @Test
    void testGetAccountTransactions() {
        Account account = createTestAccount("History User", "history@example.com", 5000.00);
        transactionService.deposit(account.getAccountNumber(), BigDecimal.valueOf(1000.00), "Dep 1");
        transactionService.deposit(account.getAccountNumber(), BigDecimal.valueOf(2000.00), "Dep 2");
        transactionService.withdraw(account.getAccountNumber(), BigDecimal.valueOf(500.00), "Wdw 1");

        List<Transaction> txList = transactionService.getAccountTransactions(account.getAccountNumber());
        assertEquals(3, txList.size());
    }

    @Test
    void testReportNotFoundThrowsException() {
        assertThrows(ReportNotFoundException.class, () ->
                reportService.readReport("nonexistent_report.txt")
        );
    }

    @Test
    void testPathTraversalIsBlocked() {
        assertThrows(ReportNotFoundException.class, () ->
                reportService.readReport("../../etc/passwd")
        );
    }
}
