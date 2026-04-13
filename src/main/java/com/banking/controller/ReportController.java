package com.banking.controller;

import com.banking.model.Account;
import com.banking.service.AlertService;
import com.banking.service.ReportService;
import com.banking.service.SpreadsheetService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "*")
public class ReportController {

    private final ReportService reportService;
    private final AlertService alertService;
    private final SpreadsheetService spreadsheetService;

    @Value("${banking.reports.output-dir:reports/}") private String outputDir;

    public ReportController(ReportService reportService, AlertService alertService,
                            SpreadsheetService spreadsheetService) {
        this.reportService = reportService;
        this.alertService = alertService;
        this.spreadsheetService = spreadsheetService;
    }

    // ── Text Reports ──────────────────────────────────────────────────────────

    @GetMapping("/account/{accountNumber}/statement")
    public ResponseEntity<Map<String, String>> generateStatement(@PathVariable String accountNumber) {
        return ResponseEntity.ok(Map.of(
            "message", "Statement generated",
            "filename", reportService.generateAccountStatement(accountNumber)));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, String>> generateSummary() {
        return ResponseEntity.ok(Map.of(
            "message", "Summary generated",
            "filename", reportService.generateBankSummaryReport()));
    }

    @GetMapping("/list")
    public ResponseEntity<List<String>> listReports() { return ResponseEntity.ok(reportService.listReports()); }

    @GetMapping("/{filename}")
    public ResponseEntity<String> readReport(@PathVariable String filename) {
        return ResponseEntity.ok(reportService.readReport(filename));
    }

    // ── Spreadsheet (XLSX) Reports ────────────────────────────────────────────

    @GetMapping("/account/{accountNumber}/statement/xlsx")
    public ResponseEntity<Map<String, String>> generateStatementXlsx(@PathVariable String accountNumber) {
        return ResponseEntity.ok(Map.of(
            "message", "Statement spreadsheet generated",
            "filename", spreadsheetService.generateAccountStatementXlsx(accountNumber)));
    }

    @GetMapping("/summary/xlsx")
    public ResponseEntity<Map<String, String>> generateSummaryXlsx() {
        return ResponseEntity.ok(Map.of(
            "message", "Summary spreadsheet generated",
            "filename", spreadsheetService.generateBankSummaryXlsx()));
    }

    @GetMapping("/list/xlsx")
    public ResponseEntity<List<String>> listSpreadsheets() {
        return ResponseEntity.ok(spreadsheetService.listSpreadsheets());
    }

    /** Download any .xlsx file from the reports directory */
    @GetMapping("/download/{filename}")
    public ResponseEntity<Resource> downloadReport(@PathVariable String filename) {
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\"))
            return ResponseEntity.badRequest().build();
        File file = new File(outputDir + filename);
        if (!file.exists()) return ResponseEntity.notFound().build();

        Resource resource = new FileSystemResource(file);
        String contentType = filename.endsWith(".xlsx")
            ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            : MediaType.TEXT_PLAIN_VALUE;

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .contentType(MediaType.parseMediaType(contentType))
            .body(resource);
    }

    // ── Alerts ────────────────────────────────────────────────────────────────

    @GetMapping("/alerts/low-balance")
    public ResponseEntity<List<Account>> getLowBalance() {
        return ResponseEntity.ok(alertService.getLowBalanceAccounts());
    }
}
