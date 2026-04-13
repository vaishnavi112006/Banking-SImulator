package com.banking.controller;

import com.banking.model.Transaction;
import com.banking.service.TransactionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {

    private final TransactionService transactionService;
    public TransactionController(TransactionService transactionService) { this.transactionService = transactionService; }

    @PostMapping("/deposit")
    public ResponseEntity<Transaction> deposit(@Valid @RequestBody DepositRequest req) {
        return ResponseEntity.ok(transactionService.deposit(req.accountNumber, req.amount, req.description));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<Transaction> withdraw(@Valid @RequestBody WithdrawRequest req) {
        return ResponseEntity.ok(transactionService.withdraw(req.accountNumber, req.amount, req.description));
    }

    @PostMapping("/transfer")
    public ResponseEntity<List<Transaction>> transfer(@Valid @RequestBody TransferRequest req) {
        return ResponseEntity.ok(transactionService.transfer(req.fromAccountNumber, req.toAccountNumber, req.amount, req.description));
    }

    @GetMapping
    public ResponseEntity<List<Transaction>> getAll() { return ResponseEntity.ok(transactionService.getAllTransactions()); }

    @GetMapping("/account/{accountNumber}")
    public ResponseEntity<List<Transaction>> getByAccount(@PathVariable String accountNumber) {
        return ResponseEntity.ok(transactionService.getAccountTransactions(accountNumber));
    }

    public static class DepositRequest {
        @NotBlank(message = "Account number is required") public String accountNumber;
        @NotNull @Positive(message = "Amount must be positive") public BigDecimal amount;
        public String description;
    }
    public static class WithdrawRequest {
        @NotBlank(message = "Account number is required") public String accountNumber;
        @NotNull @Positive(message = "Amount must be positive") public BigDecimal amount;
        public String description;
    }
    public static class TransferRequest {
        @NotBlank(message = "From account is required") public String fromAccountNumber;
        @NotBlank(message = "To account is required")   public String toAccountNumber;
        @NotNull @Positive(message = "Amount must be positive") public BigDecimal amount;
        public String description;
    }
}
