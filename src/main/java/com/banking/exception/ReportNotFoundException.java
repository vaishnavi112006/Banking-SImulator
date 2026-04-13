package com.banking.exception;

public class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException(String filename) {
        super("Report file not found: " + filename);
    }
}
