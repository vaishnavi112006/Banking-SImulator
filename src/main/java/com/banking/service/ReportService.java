package com.banking.service;

import com.banking.exception.ReportGenerationException;
import com.banking.exception.ReportNotFoundException;
import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AccountService accountService;

    @Value("${banking.reports.output-dir:reports/}") private String outputDir;

    public ReportService(AccountRepository accountRepository, TransactionRepository transactionRepository,
                         AccountService accountService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.accountService = accountService;
    }

    public String generateAccountStatement(String accountNumber) {
        Account account = accountService.getAccount(accountNumber);
        List<Transaction> transactions = transactionRepository.findByAccount_AccountNumberOrderByCreatedAtDesc(accountNumber);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "statement_" + accountNumber + "_" + timestamp + ".txt";
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("         BANKING SIMULATOR — ACCOUNT STATEMENT              \n");
        sb.append("============================================================\n");
        sb.append("Generated  : ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sb.append("Account No : ").append(account.getAccountNumber()).append("\n");
        sb.append("Holder     : ").append(account.getHolderName()).append("\n");
        sb.append("Type       : ").append(account.getAccountType()).append("\n");
        sb.append("Balance    : ₹").append(String.format("%.2f", account.getBalance())).append("\n");
        sb.append("Status     : ").append(account.isActive() ? "ACTIVE" : "INACTIVE").append("\n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-26s %-16s %-12s %-14s %-8s%n", "Date & Time","Type","Amount","Balance After","Status"));
        sb.append("------------------------------------------------------------\n");
        BigDecimal credited = BigDecimal.ZERO, debited = BigDecimal.ZERO;
        if (transactions.isEmpty()) {
            sb.append("  No transactions found.\n");
        } else {
            for (Transaction t : transactions) {
                sb.append(String.format("%-26s %-16s ₹%-11.2f ₹%-13.2f %-8s%n",
                        t.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                        t.getType(), t.getAmount(), t.getBalanceAfter(), t.getStatus()));
                if (t.getDescription() != null && !t.getDescription().isBlank())
                    sb.append("  Note: ").append(t.getDescription()).append("\n");
                if (t.getStatus() == Transaction.TransactionStatus.SUCCESS) {
                    if (t.getType() == Transaction.TransactionType.DEPOSIT || t.getType() == Transaction.TransactionType.TRANSFER_IN)
                        credited = credited.add(t.getAmount());
                    else debited = debited.add(t.getAmount());
                }
            }
            sb.append("------------------------------------------------------------\n");
            sb.append("Total Credited: ₹").append(String.format("%.2f", credited)).append("\n");
            sb.append("Total Debited : ₹").append(String.format("%.2f", debited)).append("\n");
        }
        sb.append("============================================================\n");
        writeFile(outputDir + filename, sb.toString());
        log.info("Statement generated: {}", filename);
        return filename;
    }

    public String generateBankSummaryReport() {
        List<Account> accounts = accountRepository.findAll();
        List<Transaction> txns = transactionRepository.findAll();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "bank_summary_" + timestamp + ".txt";
        BigDecimal totalBalance = accounts.stream().map(Account::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        long active = accounts.stream().filter(Account::isActive).count();
        long successTx = txns.stream().filter(t -> t.getStatus() == Transaction.TransactionStatus.SUCCESS).count();
        long failedTx  = txns.stream().filter(t -> t.getStatus() == Transaction.TransactionStatus.FAILED).count();
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("         BANKING SIMULATOR — BANK SUMMARY REPORT            \n");
        sb.append("============================================================\n");
        sb.append("Generated        : ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n\n");
        sb.append("ACCOUNTS\n------------------------------------------------------------\n");
        sb.append("Total Accounts   : ").append(accounts.size()).append("\n");
        sb.append("Active           : ").append(active).append("\n");
        sb.append("Inactive         : ").append(accounts.size() - active).append("\n");
        sb.append("Total Balance    : ₹").append(String.format("%.2f", totalBalance)).append("\n\n");
        sb.append("TRANSACTIONS\n------------------------------------------------------------\n");
        sb.append("Total            : ").append(txns.size()).append("\n");
        sb.append("Successful       : ").append(successTx).append("\n");
        sb.append("Failed           : ").append(failedTx).append("\n\n");
        sb.append("ACCOUNT DETAILS\n------------------------------------------------------------\n");
        sb.append(String.format("%-20s %-20s %-12s %-10s %-8s%n","Account No","Holder","Balance","Type","Status"));
        sb.append("------------------------------------------------------------\n");
        for (Account a : accounts)
            sb.append(String.format("%-20s %-20s ₹%-11.2f %-10s %-8s%n",
                    a.getAccountNumber(), a.getHolderName(), a.getBalance(),
                    a.getAccountType(), a.isActive() ? "ACTIVE" : "INACTIVE"));
        sb.append("============================================================\n");
        writeFile(outputDir + filename, sb.toString());
        log.info("Summary report generated: {}", filename);
        return filename;
    }

    public List<String> listReports() {
        File dir = new File(outputDir);
        if (!dir.exists() || !dir.isDirectory()) return List.of();
        String[] files = dir.list((d, n) -> n.endsWith(".txt"));
        return files != null ? Arrays.asList(files) : List.of();
    }

    public String readReport(String filename) {
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\"))
            throw new ReportNotFoundException(filename);
        try {
            Path path = Paths.get(outputDir).resolve(filename).normalize();
            if (!path.toAbsolutePath().startsWith(Paths.get(outputDir).toAbsolutePath().normalize()))
                throw new ReportNotFoundException(filename);
            if (!path.toFile().exists()) throw new ReportNotFoundException(filename);
            return Files.readString(path);
        } catch (ReportNotFoundException ex) {
            throw ex;
        } catch (IOException e) {
            throw new ReportGenerationException("Could not read report: " + filename, e);
        }
    }

    private void writeFile(String filepath, String content) {
        try {
            File dir = new File(outputDir);
            if (!dir.exists()) dir.mkdirs();
            try (FileWriter w = new FileWriter(filepath)) { w.write(content); }
        } catch (IOException e) {
            throw new ReportGenerationException("Could not write report: " + filepath, e);
        }
    }
}
