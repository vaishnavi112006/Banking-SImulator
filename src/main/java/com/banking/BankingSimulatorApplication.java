package com.banking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BankingSimulatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(BankingSimulatorApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("  === Banking Simulator STARTED ===");
        System.out.println("  API:        http://localhost:8080/api/accounts");
        System.out.println("  H2 Console: http://localhost:8080/h2-console");
        System.out.println("  JDBC URL:   jdbc:h2:mem:bankingdb");
        System.out.println("  Username:   sa  |  Password: (blank)");
        System.out.println("========================================\n");
    }
}
