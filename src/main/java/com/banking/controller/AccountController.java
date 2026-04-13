package com.banking.controller;

import com.banking.model.Account;
import com.banking.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "*")
public class AccountController {

    private final AccountService accountService;
    public AccountController(AccountService accountService) { this.accountService = accountService; }

    @PostMapping
    public ResponseEntity<Account> createAccount(@Valid @RequestBody CreateAccountRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accountService.createAccount(req.holderName, req.email, req.initialBalance, req.accountType));
    }

    @GetMapping
    public ResponseEntity<List<Account>> getAllAccounts() { return ResponseEntity.ok(accountService.getAllAccounts()); }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<Account> getAccount(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.getAccount(accountNumber));
    }

    @GetMapping("/{accountNumber}/balance")
    public ResponseEntity<Map<String, Object>> getBalance(@PathVariable String accountNumber) {
        return ResponseEntity.ok(Map.of("accountNumber", accountNumber, "balance", accountService.getBalance(accountNumber)));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() { return ResponseEntity.ok(accountService.getBankSummary()); }

    @PutMapping("/{accountNumber}/deactivate")
    public ResponseEntity<Account> deactivate(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.deactivateAccount(accountNumber));
    }

    @PutMapping("/{accountNumber}/reactivate")
    public ResponseEntity<Account> reactivate(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.reactivateAccount(accountNumber));
    }

    public static class CreateAccountRequest {
        @NotBlank(message = "Holder name is required") public String holderName;
        @NotBlank(message = "Email is required")       public String email;
        public BigDecimal initialBalance = BigDecimal.ZERO;
        public Account.AccountType accountType = Account.AccountType.SAVINGS;
    }
}
