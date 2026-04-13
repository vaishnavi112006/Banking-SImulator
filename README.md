# 🏦 Java Spring Boot Banking Transaction Simulator

A complete REST API-based banking application built with Spring Boot 3.2, H2 Database, Spring Data JPA, and Lombok.

---

## 🚀 Quick Start

### Prerequisites
- Java 17 JDK ([Download Eclipse Temurin](https://adoptium.net/temurin/releases/))
- Maven 3.9+ (or use the included `./mvnw` wrapper)
- IntelliJ IDEA (recommended)

### Run the Application

**Option A — IntelliJ IDEA:**
1. Open the project folder (containing `pom.xml`) in IntelliJ
2. Open `BankingSimulatorApplication.java`
3. Click the green ▶ Run button

**Option B — Terminal:**
```bash
# macOS / Linux
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

### After Startup
| Resource | URL |
|---|---|
| Accounts API | http://localhost:8080/api/accounts |
| H2 Console | http://localhost:8080/h2-console |
| JDBC URL | `jdbc:h2:mem:bankingdb` |
| Username | `sa` &nbsp; Password: *(blank)* |

3 sample accounts with transactions are auto-created on startup.

---

## 📁 Project Structure

```
banking-simulator/
├── src/main/java/com/banking/
│   ├── BankingSimulatorApplication.java
│   ├── model/           Account.java, Transaction.java
│   ├── repository/      AccountRepository.java, TransactionRepository.java
│   ├── service/         AccountService, TransactionService, ReportService, AlertService
│   ├── controller/      AccountController, TransactionController, ReportController
│   ├── exception/       GlobalExceptionHandler + custom exceptions
│   └── config/          MailConfig.java, DataInitializer.java
├── src/main/resources/
│   └── application.properties
├── src/test/
│   └── BankingSimulatorApplicationTests.java
├── reports/             (auto-created when first report is generated)
└── pom.xml
```

---

## 🔌 API Reference

### Account Management
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/accounts` | Create account |
| GET | `/api/accounts` | Get all accounts |
| GET | `/api/accounts/{accountNumber}` | Get account details |
| GET | `/api/accounts/{accountNumber}/balance` | Get balance |
| GET | `/api/accounts/summary` | Bank summary stats |
| PUT | `/api/accounts/{accountNumber}/deactivate` | Deactivate account |
| PUT | `/api/accounts/{accountNumber}/reactivate` | Reactivate account |

### Transactions
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/transactions/deposit` | Deposit money |
| POST | `/api/transactions/withdraw` | Withdraw money |
| POST | `/api/transactions/transfer` | Transfer between accounts |
| GET | `/api/transactions` | All transactions |
| GET | `/api/transactions/account/{accountNumber}` | Account transaction history |

### Reports & Alerts
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/reports/account/{accountNumber}/statement` | Generate statement file |
| GET | `/api/reports/summary` | Generate bank summary file |
| GET | `/api/reports/list` | List all report files |
| GET | `/api/reports/{filename}` | Read a report file |
| GET | `/api/reports/alerts/low-balance` | Accounts below threshold |

---

## 📦 Sample JSON Requests

### Create Account
```json
POST /api/accounts
{
  "holderName": "Raj Kumar",
  "email": "raj@example.com",
  "initialBalance": 5000.00,
  "accountType": "SAVINGS"
}
```
> `accountType` options: `SAVINGS`, `CHECKING`, `CURRENT`

### Deposit
```json
POST /api/transactions/deposit
{
  "accountNumber": "ACC123456789",
  "amount": 2000.00,
  "description": "Salary credit"
}
```

### Withdraw
```json
POST /api/transactions/withdraw
{
  "accountNumber": "ACC123456789",
  "amount": 500.00,
  "description": "ATM withdrawal"
}
```

### Transfer
```json
POST /api/transactions/transfer
{
  "fromAccountNumber": "ACC123456789",
  "toAccountNumber": "ACC987654321",
  "amount": 1500.00,
  "description": "Monthly rent"
}
```

---

## 🧪 Running Tests

```bash
# macOS / Linux
./mvnw test

# Windows
mvnw.cmd test
```

Tests cover: deposit, withdrawal, overdraft exception, transfer, invalid amounts, account activation toggle.

---

## 📧 Enable Email Alerts (Optional)

By default, low-balance alerts print to the console. To send real Gmail alerts:

1. Enable 2FA on your Google Account
2. Create an App Password (Google Account → Security → App Passwords)
3. Update `application.properties`:

```properties
banking.alert.email-enabled=true
spring.mail.username=your-email@gmail.com
spring.mail.password=your-16-char-app-password
```

---

## ⚙️ Configuration

Key settings in `src/main/resources/application.properties`:

| Property | Default | Description |
|---|---|---|
| `banking.alert.low-balance-threshold` | `500.00` | Alert trigger balance |
| `banking.alert.email-enabled` | `false` | Enable email alerts |
| `banking.reports.output-dir` | `reports/` | Report file directory |
| `server.port` | `8080` | HTTP port |
| `spring.jpa.show-sql` | `true` | Log SQL queries |

---

## 🛠️ Troubleshooting

| Error | Fix |
|---|---|
| Port 8080 in use | Add `server.port=8081` to `application.properties` |
| Lombok not working | Install Lombok plugin in IntelliJ + enable annotation processing |
| H2 console shows no tables | Ensure `spring.jpa.hibernate.ddl-auto=create-drop` is set |
| Mail autowire error | Ensure `MailConfig.java` exists and `email-enabled=false` |

---

## 🔮 Optional Enhancements

- Add Spring Security for login/auth
- Switch H2 → MySQL/PostgreSQL for persistent storage  
- Add Swagger UI at `/swagger-ui.html`
- Export reports as CSV/PDF
- Deploy to AWS, Railway, or Render
