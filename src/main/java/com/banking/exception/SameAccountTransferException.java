package com.banking.exception;

public class SameAccountTransferException extends RuntimeException {
    public SameAccountTransferException(String accountNumber) {
        super("Cannot transfer funds to the same account: " + accountNumber);
    }
}
