package com.banking.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<Map<String,Object>> handleAccountNotFound(AccountNotFoundException ex) {
        log.warn(ex.getMessage()); return error(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", ex.getMessage());
    }
    @ExceptionHandler(ReportNotFoundException.class)
    public ResponseEntity<Map<String,Object>> handleReportNotFound(ReportNotFoundException ex) {
        log.warn(ex.getMessage()); return error(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND", ex.getMessage());
    }
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String,Object>> handleNoResource(NoResourceFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "ENDPOINT_NOT_FOUND", "No endpoint: " + ex.getResourcePath());
    }
    @ExceptionHandler(InsufficientFundsException.class)
    public ResponseEntity<Map<String,Object>> handleInsufficient(InsufficientFundsException ex) {
        log.warn(ex.getMessage()); return error(HttpStatus.BAD_REQUEST, "INSUFFICIENT_FUNDS", ex.getMessage());
    }
    @ExceptionHandler(InvalidAmountException.class)
    public ResponseEntity<Map<String,Object>> handleInvalidAmount(InvalidAmountException ex) {
        log.warn(ex.getMessage()); return error(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", ex.getMessage());
    }
    @ExceptionHandler(SameAccountTransferException.class)
    public ResponseEntity<Map<String,Object>> handleSameAccount(SameAccountTransferException ex) {
        log.warn(ex.getMessage()); return error(HttpStatus.BAD_REQUEST, "SAME_ACCOUNT_TRANSFER", ex.getMessage());
    }
    @ExceptionHandler(AccountInactiveException.class)
    public ResponseEntity<Map<String,Object>> handleInactive(AccountInactiveException ex) {
        log.warn(ex.getMessage()); return error(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", ex.getMessage());
    }
    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<Map<String,Object>> handleDuplicate(DuplicateAccountException ex) {
        log.warn(ex.getMessage()); return error(HttpStatus.CONFLICT, "DUPLICATE_ACCOUNT", ex.getMessage());
    }
    @ExceptionHandler(ReportGenerationException.class)
    public ResponseEntity<Map<String,Object>> handleReportGen(ReportGenerationException ex) {
        log.error(ex.getMessage(), ex.getCause()); return error(HttpStatus.INTERNAL_SERVER_ERROR, "REPORT_ERROR", ex.getMessage());
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String,Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String,String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField,
                        fe -> fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "Invalid",
                        (a,b) -> a, LinkedHashMap::new));
        Map<String,Object> body = base(HttpStatus.BAD_REQUEST);
        body.put("error","VALIDATION_FAILED"); body.put("message","One or more fields are invalid");
        body.put("fieldErrors", fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String,Object>> handleUnreadable(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "MALFORMED_JSON", "Request body is missing or contains invalid JSON.");
    }
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String,Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, "TYPE_MISMATCH",
                String.format("Parameter '%s' got invalid value '%s'", ex.getName(), ex.getValue()));
    }
    @ExceptionHandler(MissingPathVariableException.class)
    public ResponseEntity<Map<String,Object>> handleMissingPath(MissingPathVariableException ex) {
        return error(HttpStatus.BAD_REQUEST, "MISSING_PATH_VARIABLE", "Missing: " + ex.getVariableName());
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String,Object>> handleGeneral(Exception ex) {
        log.error("Unhandled [{}]: {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred.");
    }

    private Map<String,Object> base(HttpStatus s) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("timestamp", LocalDateTime.now().toString()); m.put("status", s.value()); return m;
    }
    private ResponseEntity<Map<String,Object>> error(HttpStatus s, String code, String msg) {
        Map<String,Object> m = base(s); m.put("error", code); m.put("message", msg);
        return ResponseEntity.status(s).body(m);
    }
}
