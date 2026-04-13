package com.banking.service;

import com.banking.exception.ReportGenerationException;
import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Service
public class SpreadsheetService {

    private static final Logger log = LoggerFactory.getLogger(SpreadsheetService.class);
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DISPLAY   = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AccountService accountService;

    @Value("${banking.reports.output-dir:reports/}") private String outputDir;

    public SpreadsheetService(AccountRepository accountRepository,
                              TransactionRepository transactionRepository,
                              AccountService accountService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.accountService = accountService;
    }

    // ─── Account Statement ────────────────────────────────────────────────────

    public String generateAccountStatementXlsx(String accountNumber) {
        Account account = accountService.getAccount(accountNumber);
        List<Transaction> txns = transactionRepository
            .findByAccount_AccountNumberOrderByCreatedAtDesc(accountNumber);

        String filename = "statement_" + accountNumber + "_" + LocalDateTime.now().format(TIMESTAMP) + ".xlsx";

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            StylePack sp = new StylePack(wb);

            // ── Sheet 1: Account Info ──
            XSSFSheet info = wb.createSheet("Account Info");
            info.setColumnWidth(0, 7000);
            info.setColumnWidth(1, 10000);

            addMergedTitle(info, wb, sp, "Banking Simulator — Account Statement", 0, 1);

            addInfoRow(info, sp, "Generated",    LocalDateTime.now().format(DISPLAY));
            addInfoRow(info, sp, "Account No",   account.getAccountNumber());
            addInfoRow(info, sp, "Holder Name",  account.getHolderName());
            addInfoRow(info, sp, "Email",         account.getEmail());
            addInfoRow(info, sp, "Account Type", account.getAccountType().name());
            addInfoRow(info, sp, "Balance",       "Rs." + String.format("%.2f", account.getBalance()));
            addInfoRow(info, sp, "Status",        account.isActive() ? "ACTIVE" : "INACTIVE");

            // ── Sheet 2: Transactions ──
            XSSFSheet sheet = wb.createSheet("Transactions");
            int[] colWidths = {5000, 8000, 6000, 6000, 8000, 8000, 10000, 6000, 10000};
            for (int i = 0; i < colWidths.length; i++) sheet.setColumnWidth(i, colWidths[i]);
            sheet.setAutoFilter(new CellRangeAddress(1, 1, 0, 8));
            sheet.createFreezePane(0, 2);

            addMergedTitle(sheet, wb, sp, "Transaction History — " + accountNumber, 0, 8);

            String[] headers = {"Date & Time","Transaction ID","Type","Amount (Rs.)","Balance Before","Balance After","Description","Status","Failure Reason"};
            Row hRow = sheet.createRow(1);
            for (int i = 0; i < headers.length; i++) {
                Cell c = hRow.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(sp.header);
            }

            BigDecimal credited = BigDecimal.ZERO, debited = BigDecimal.ZERO;
            int rowIdx = 2;
            for (Transaction t : txns) {
                Row r = sheet.createRow(rowIdx++);
                boolean success = t.getStatus() == Transaction.TransactionStatus.SUCCESS;
                CellStyle amtStyle = isCredit(t) ? sp.creditAmt : sp.debitAmt;

                setCell(r, 0, t.getCreatedAt().format(DISPLAY), sp.data);
                setCell(r, 1, t.getTransactionId(), sp.data);
                setCell(r, 2, t.getType().name(), sp.data);
                setCellNum(r, 3, t.getAmount().doubleValue(), amtStyle);
                setCellNum(r, 4, t.getBalanceBefore().doubleValue(), sp.currency);
                setCellNum(r, 5, t.getBalanceAfter().doubleValue(), sp.currency);
                setCell(r, 6, t.getDescription() != null ? t.getDescription() : "", sp.data);
                setCell(r, 7, t.getStatus().name(), success ? sp.successStatus : sp.failStatus);
                setCell(r, 8, t.getFailureReason() != null ? t.getFailureReason() : "", sp.data);

                if (success) {
                    if (isCredit(t)) credited = credited.add(t.getAmount());
                    else             debited  = debited.add(t.getAmount());
                }
            }

            // Summary row
            if (!txns.isEmpty()) {
                sheet.createRow(rowIdx++); // blank
                Row sumRow = sheet.createRow(rowIdx++);
                setCell(sumRow, 0, "Total Credited:", sp.header);
                setCellNum(sumRow, 1, credited.doubleValue(), sp.creditAmt);
                setCell(sumRow, 3, "Total Debited:", sp.header);
                setCellNum(sumRow, 4, debited.doubleValue(), sp.debitAmt);
            }

            save(wb, filename);
        } catch (IOException e) {
            throw new ReportGenerationException("Could not write spreadsheet: " + filename, e);
        }

        log.info("Statement XLSX generated: {}", filename);
        return filename;
    }

    // ─── Bank Summary ─────────────────────────────────────────────────────────

    public String generateBankSummaryXlsx() {
        List<Account> accounts = accountRepository.findAll();
        List<Transaction> txns = transactionRepository.findAll();
        String filename = "bank_summary_" + LocalDateTime.now().format(TIMESTAMP) + ".xlsx";

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            StylePack sp = new StylePack(wb);

            // ── Sheet 1: Overview ──
            XSSFSheet overview = wb.createSheet("Overview");
            overview.setColumnWidth(0, 8000);
            overview.setColumnWidth(1, 7000);

            addMergedTitle(overview, wb, sp, "Banking Simulator — Bank Summary Report", 0, 1);

            long active   = accounts.stream().filter(Account::isActive).count();
            long inactive = accounts.size() - active;
            BigDecimal totalBal = accounts.stream().map(Account::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
            long successTx = txns.stream().filter(t -> t.getStatus() == Transaction.TransactionStatus.SUCCESS).count();
            long failedTx  = txns.stream().filter(t -> t.getStatus() == Transaction.TransactionStatus.FAILED).count();

            addInfoRow(overview, sp, "Generated",        LocalDateTime.now().format(DISPLAY));
            addInfoRow(overview, sp, "Total Accounts",   String.valueOf(accounts.size()));
            addInfoRow(overview, sp, "Active Accounts",  String.valueOf(active));
            addInfoRow(overview, sp, "Inactive Accounts",String.valueOf(inactive));
            addInfoRow(overview, sp, "Total Balance",    "Rs." + String.format("%.2f", totalBal));
            addInfoRow(overview, sp, "Total Transactions",String.valueOf(txns.size()));
            addInfoRow(overview, sp, "Successful Txns",  String.valueOf(successTx));
            addInfoRow(overview, sp, "Failed Txns",      String.valueOf(failedTx));

            // ── Sheet 2: Accounts ──
            XSSFSheet accSheet = wb.createSheet("Accounts");
            int[] accWidths = {6000, 8000, 8000, 8000, 6000, 6000, 8000};
            for (int i = 0; i < accWidths.length; i++) accSheet.setColumnWidth(i, accWidths[i]);
            accSheet.setAutoFilter(new CellRangeAddress(1, 1, 0, 6));
            accSheet.createFreezePane(0, 2);

            addMergedTitle(accSheet, wb, sp, "All Accounts", 0, 6);
            String[] accHeaders = {"Account No","Holder Name","Email","Type","Balance (Rs.)","Status","Created At"};
            Row ah = accSheet.createRow(1);
            for (int i = 0; i < accHeaders.length; i++) {
                Cell c = ah.createCell(i); c.setCellValue(accHeaders[i]); c.setCellStyle(sp.header);
            }
            int ri = 2;
            for (Account a : accounts) {
                Row r = accSheet.createRow(ri++);
                setCell(r, 0, a.getAccountNumber(), sp.data);
                setCell(r, 1, a.getHolderName(), sp.data);
                setCell(r, 2, a.getEmail(), sp.data);
                setCell(r, 3, a.getAccountType().name(), sp.data);
                setCellNum(r, 4, a.getBalance().doubleValue(), sp.currency);
                setCell(r, 5, a.isActive() ? "ACTIVE" : "INACTIVE",
                    a.isActive() ? sp.successStatus : sp.failStatus);
                setCell(r, 6, a.getCreatedAt() != null ? a.getCreatedAt().format(DISPLAY) : "", sp.data);
            }

            // ── Sheet 3: All Transactions ──
            XSSFSheet txSheet = wb.createSheet("All Transactions");
            int[] txWidths = {5000, 8000, 8000, 6000, 6000, 8000, 8000, 10000, 6000};
            for (int i = 0; i < txWidths.length; i++) txSheet.setColumnWidth(i, txWidths[i]);
            txSheet.setAutoFilter(new CellRangeAddress(1, 1, 0, 8));
            txSheet.createFreezePane(0, 2);

            addMergedTitle(txSheet, wb, sp, "All Transactions", 0, 8);
            String[] txHeaders = {"Date & Time","Transaction ID","Account No","Type","Amount (Rs.)","Balance After","Description","Status","Failure Reason"};
            Row th = txSheet.createRow(1);
            for (int i = 0; i < txHeaders.length; i++) {
                Cell c = th.createCell(i); c.setCellValue(txHeaders[i]); c.setCellStyle(sp.header);
            }
            int ti = 2;
            for (Transaction t : txns) {
                Row r = txSheet.createRow(ti++);
                boolean success = t.getStatus() == Transaction.TransactionStatus.SUCCESS;
                setCell(r, 0, t.getCreatedAt().format(DISPLAY), sp.data);
                setCell(r, 1, t.getTransactionId(), sp.data);
                setCell(r, 2, t.getAccount().getAccountNumber(), sp.data);
                setCell(r, 3, t.getType().name(), sp.data);
                setCellNum(r, 4, t.getAmount().doubleValue(), isCredit(t) ? sp.creditAmt : sp.debitAmt);
                setCellNum(r, 5, t.getBalanceAfter().doubleValue(), sp.currency);
                setCell(r, 6, t.getDescription() != null ? t.getDescription() : "", sp.data);
                setCell(r, 7, t.getStatus().name(), success ? sp.successStatus : sp.failStatus);
                setCell(r, 8, t.getFailureReason() != null ? t.getFailureReason() : "", sp.data);
            }

            save(wb, filename);
        } catch (IOException e) {
            throw new ReportGenerationException("Could not write spreadsheet: " + filename, e);
        }

        log.info("Summary XLSX generated: {}", filename);
        return filename;
    }

    // ─── List spreadsheet reports ─────────────────────────────────────────────

    public List<String> listSpreadsheets() {
        File dir = new File(outputDir);
        if (!dir.exists() || !dir.isDirectory()) return List.of();
        String[] files = dir.list((d, n) -> n.endsWith(".xlsx"));
        return files != null ? Arrays.asList(files) : List.of();
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private boolean isCredit(Transaction t) {
        return t.getType() == Transaction.TransactionType.DEPOSIT
            || t.getType() == Transaction.TransactionType.TRANSFER_IN;
    }

    private void addMergedTitle(XSSFSheet sheet, XSSFWorkbook wb, StylePack sp, String text, int firstCol, int lastCol) {
        Row titleRow = sheet.createRow(0);
        titleRow.setHeightInPoints(28);
        Cell tc = titleRow.createCell(firstCol);
        tc.setCellValue(text);
        tc.setCellStyle(sp.title);
        if (firstCol < lastCol)
            sheet.addMergedRegion(new CellRangeAddress(0, 0, firstCol, lastCol));
    }

    private void addInfoRow(XSSFSheet sheet, StylePack sp, String label, String value) {
        int rowNum = sheet.getLastRowNum() + 1;
        Row r = sheet.createRow(rowNum);
        Cell lc = r.createCell(0); lc.setCellValue(label); lc.setCellStyle(sp.header);
        Cell vc = r.createCell(1); vc.setCellValue(value);  vc.setCellStyle(sp.data);
    }

    private void setCell(Row r, int col, String value, CellStyle style) {
        Cell c = r.createCell(col); c.setCellValue(value); c.setCellStyle(style);
    }

    private void setCellNum(Row r, int col, double value, CellStyle style) {
        Cell c = r.createCell(col); c.setCellValue(value); c.setCellStyle(style);
    }

    private void save(XSSFWorkbook wb, String filename) throws IOException {
        File dir = new File(outputDir);
        if (!dir.exists()) dir.mkdirs();
        try (FileOutputStream fos = new FileOutputStream(outputDir + filename)) { wb.write(fos); }
    }

    // ─── Style Pack ───────────────────────────────────────────────────────────

    private static class StylePack {
        final CellStyle title, header, data, currency, creditAmt, debitAmt, successStatus, failStatus;

        StylePack(XSSFWorkbook wb) {
            XSSFFont titleFont = wb.createFont(); titleFont.setBold(true); titleFont.setFontHeightInPoints((short)14);
            titleFont.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));

            XSSFFont headerFont = wb.createFont(); headerFont.setBold(true); headerFont.setFontHeightInPoints((short)11);
            headerFont.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));

            XSSFFont dataFont = wb.createFont(); dataFont.setFontHeightInPoints((short)10);

            XSSFFont creditFont = wb.createFont(); creditFont.setBold(true); creditFont.setFontHeightInPoints((short)10);
            creditFont.setColor(new XSSFColor(new byte[]{(byte)30,(byte)120,(byte)60}, null));

            XSSFFont debitFont = wb.createFont(); debitFont.setBold(true); debitFont.setFontHeightInPoints((short)10);
            debitFont.setColor(new XSSFColor(new byte[]{(byte)180,(byte)30,(byte)30}, null));

            // Title
            title = wb.createCellStyle();
            title.setFillForegroundColor(new XSSFColor(new byte[]{(byte)26,(byte)54,(byte)93}, null));
            title.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            title.setFont(titleFont);
            title.setAlignment(HorizontalAlignment.CENTER);
            title.setVerticalAlignment(VerticalAlignment.CENTER);
            borderAll(title);

            // Header
            header = wb.createCellStyle();
            header.setFillForegroundColor(new XSSFColor(new byte[]{(byte)43,(byte)108,(byte)176}, null));
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setFont(headerFont);
            header.setAlignment(HorizontalAlignment.LEFT);
            borderAll(header);

            // Data
            data = wb.createCellStyle(); data.setFont(dataFont); borderAll(data);
            data.setFillForegroundColor(new XSSFColor(new byte[]{(byte)247,(byte)250,(byte)252}, null));
            data.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Currency
            DataFormat fmt = wb.createDataFormat();
            currency = wb.createCellStyle(); currency.setFont(dataFont);
            currency.setDataFormat(fmt.getFormat("#,##0.00"));
            borderAll(currency);

            // Credit amount
            creditAmt = wb.createCellStyle(); creditAmt.setFont(creditFont);
            creditAmt.setDataFormat(fmt.getFormat("#,##0.00")); borderAll(creditAmt);

            // Debit amount
            debitAmt = wb.createCellStyle(); debitAmt.setFont(debitFont);
            debitAmt.setDataFormat(fmt.getFormat("#,##0.00")); borderAll(debitAmt);

            // Success status
            successStatus = wb.createCellStyle();
            successStatus.setFillForegroundColor(new XSSFColor(new byte[]{(byte)198,(byte)246,(byte)213}, null));
            successStatus.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            XSSFFont sf = wb.createFont(); sf.setBold(true); sf.setFontHeightInPoints((short)10);
            sf.setColor(new XSSFColor(new byte[]{(byte)22,(byte)101,(byte)52}, null));
            successStatus.setFont(sf); borderAll(successStatus);

            // Fail status
            failStatus = wb.createCellStyle();
            failStatus.setFillForegroundColor(new XSSFColor(new byte[]{(byte)254,(byte)215,(byte)215}, null));
            failStatus.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            XSSFFont ff = wb.createFont(); ff.setBold(true); ff.setFontHeightInPoints((short)10);
            ff.setColor(new XSSFColor(new byte[]{(byte)153,(byte)27,(byte)27}, null));
            failStatus.setFont(ff); borderAll(failStatus);
        }

        private void borderAll(CellStyle s) {
            s.setBorderTop(BorderStyle.THIN); s.setBorderBottom(BorderStyle.THIN);
            s.setBorderLeft(BorderStyle.THIN); s.setBorderRight(BorderStyle.THIN);
        }
    }
}
