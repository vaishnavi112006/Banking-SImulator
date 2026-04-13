package com.banking.service;

import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    private final AccountRepository accountRepository;
    private final JavaMailSender mailSender;

    @Value("${banking.alert.email-enabled:false}") private boolean emailEnabled;
    @Value("${banking.alert.low-balance-threshold:500.00}") private BigDecimal lowBalanceThreshold;
    @Value("${spring.mail.username:noreply@banking.com}") private String fromAddress;

    public AlertService(AccountRepository accountRepository, JavaMailSender mailSender) {
        this.accountRepository = accountRepository;
        this.mailSender = mailSender;
    }

    // ─── Low Balance ──────────────────────────────────────────────────────────

    public void checkAndAlert(Account account) {
        if (account.getBalance().compareTo(lowBalanceThreshold) < 0) sendLowBalanceAlert(account);
    }

    @Scheduled(fixedRate = 3_600_000)
    public void scheduledLowBalanceCheck() {
        List<Account> low = accountRepository.findAccountsBelowThreshold(lowBalanceThreshold);
        if (!low.isEmpty()) low.forEach(this::sendLowBalanceAlert);
    }

    public List<Account> getLowBalanceAccounts() {
        return accountRepository.findAccountsBelowThreshold(lowBalanceThreshold);
    }

    private void sendLowBalanceAlert(Account account) {
        String subject = "Low Balance Alert — " + account.getAccountNumber();
        String html = buildHtml(
            "Low Balance Warning",
            account.getHolderName(),
            "<p>Your account balance has fallen below the minimum threshold.</p>" +
            "<table style='border-collapse:collapse;width:100%;'>" +
            row("Account Number", account.getAccountNumber()) +
            row("Current Balance", "Rs." + String.format("%.2f", account.getBalance())) +
            row("Threshold", "Rs." + String.format("%.2f", lowBalanceThreshold)) +
            "</table>" +
            "<p style='color:#e53e3e;font-weight:600;margin-top:16px;'>Please deposit funds to avoid service disruption.</p>"
        );
        sendEmail(account.getEmail(), subject, html,
            "[LOW BALANCE] Account: " + account.getAccountNumber() + " | Balance: " + account.getBalance());
    }

    // ─── Transaction Notifications ────────────────────────────────────────────

    public void sendTransactionNotification(Account account, Transaction tx) {
        String typeLabel = switch (tx.getType()) {
            case DEPOSIT      -> "Deposit";
            case WITHDRAWAL   -> "Withdrawal";
            case TRANSFER_OUT -> "Transfer Sent";
            case TRANSFER_IN  -> "Transfer Received";
        };

        boolean success = tx.getStatus() == Transaction.TransactionStatus.SUCCESS;
        String statusColor = success ? "#38a169" : "#e53e3e";
        String statusLabel = success ? "Successful" : "Failed";
        String subject = typeLabel + " " + statusLabel + " — " + account.getAccountNumber();

        StringBuilder details = new StringBuilder("<table style='border-collapse:collapse;width:100%;'>");
        details.append(row("Transaction ID", tx.getTransactionId()));
        details.append(row("Type", typeLabel));
        details.append(row("Amount", "Rs." + String.format("%.2f", tx.getAmount())));
        details.append(row("Status", "<span style='color:" + statusColor + ";font-weight:600;'>" + statusLabel + "</span>"));
        details.append(row("Balance Before", "Rs." + String.format("%.2f", tx.getBalanceBefore())));
        if (success) details.append(row("Balance After", "Rs." + String.format("%.2f", tx.getBalanceAfter())));
        if (tx.getRelatedAccountNumber() != null) {
            String relLabel = tx.getType() == Transaction.TransactionType.TRANSFER_OUT ? "To Account" : "From Account";
            details.append(row(relLabel, tx.getRelatedAccountNumber()));
        }
        if (tx.getDescription() != null && !tx.getDescription().isBlank())
            details.append(row("Note", tx.getDescription()));
        if (!success && tx.getFailureReason() != null)
            details.append(row("Failure Reason", "<span style='color:#e53e3e;'>" + tx.getFailureReason() + "</span>"));
        details.append(row("Date & Time", tx.getCreatedAt().format(FMT)));
        details.append("</table>");

        String html = buildHtml(typeLabel + " Notification", account.getHolderName(), details.toString());
        String plain = typeLabel + " | " + tx.getTransactionId() + " | Rs." + tx.getAmount() + " | " + tx.getStatus();
        sendEmail(account.getEmail(), subject, html, plain);
    }

    // ─── Email Sending ────────────────────────────────────────────────────────

    private void sendEmail(String to, String subject, String html, String logMessage) {
        if (emailEnabled) {
            try {
                MimeMessage msg = mailSender.createMimeMessage();
                MimeMessageHelper h = new MimeMessageHelper(msg, true, "UTF-8");
                h.setFrom(fromAddress);
                h.setTo(to);
                h.setSubject(subject);
                h.setText(html, true);
                mailSender.send(msg);
                log.info("Email sent to {} | {}", to, subject);
            } catch (Exception e) {
                log.error("Failed to send email to {}: {}", to, e.getMessage());
            }
        } else {
            log.warn("[EMAIL-DISABLED] {}", logMessage);
        }
    }

    // ─── HTML Template Helpers ─────────────────────────────────────────────────

    private String buildHtml(String title, String holderName, String body) {
        return "<!DOCTYPE html><html><body style='font-family:Arial,sans-serif;background:#f7fafc;margin:0;padding:20px;'>" +
            "<div style='max-width:560px;margin:0 auto;background:#fff;border-radius:10px;overflow:hidden;" +
            "box-shadow:0 2px 8px rgba(0,0,0,0.08);'>" +
            "<div style='background:linear-gradient(135deg,#1a365d,#2b6cb0);padding:24px 30px;'>" +
            "<h2 style='color:#fff;margin:0;font-size:20px;'>" + title + "</h2>" +
            "<p style='color:#bee3f8;margin:6px 0 0;font-size:13px;'>Banking Simulator</p>" +
            "</div><div style='padding:24px 30px;'>" +
            "<p style='color:#4a5568;margin:0 0 16px;'>Dear <strong>" + holderName + "</strong>,</p>" +
            body +
            "</div><div style='background:#f7fafc;padding:16px 30px;border-top:1px solid #e2e8f0;'>" +
            "<p style='color:#a0aec0;font-size:12px;margin:0;'>This is an automated message from Banking Simulator." +
            " Please do not reply to this email.</p></div></div></body></html>";
    }

    private String row(String label, String value) {
        return "<tr><td style='padding:8px 12px;background:#f7fafc;color:#718096;font-size:13px;" +
            "border:1px solid #e2e8f0;white-space:nowrap;'><strong>" + label + "</strong></td>" +
            "<td style='padding:8px 12px;color:#2d3748;font-size:13px;border:1px solid #e2e8f0;'>" + value + "</td></tr>";
    }
}
