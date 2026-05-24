package ai.genesis.budgeting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the GENESIS budgeting platform.
 *
 * <p>System ID (atlas-master/system-registry): {@code budgeting-platform}.
 * Owning OKR: {@code OKR-2026-Q3-001}. This is the runtime that ARIA-decomposed
 * stories (GEN-50, GEN-51, GEN-53, GEN-82..86) target — FORGE writes features
 * here, SENTINEL reviews, VULCAN deploys.
 */
@SpringBootApplication
public class BudgetingPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(BudgetingPlatformApplication.class, args);
    }
}
