package com.banking.exception;

import java.math.BigDecimal;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String accountNumber, BigDecimal requested, BigDecimal available) {
        super(String.format("Insufficient funds in account %s. Requested: %.2f, Available: %.2f",
                accountNumber, requested, available));
    }
}
