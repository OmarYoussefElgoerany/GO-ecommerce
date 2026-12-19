package com.go.go_ecommerce.shared.seed;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Runs {@link DevDataSeeder} at application startup when the {@code dev} or {@code local} profile is active.
 */
@Slf4j
@Component
@Profile({"dev", "local"})
@RequiredArgsConstructor
public class DevDataSeedRunner implements ApplicationRunner {

    private final DevSeedProperties properties;
    private final DevDataSeeder devDataSeeder;

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            log.info("Dev data seeding is disabled via app.dev.seed.enabled=false");
            return;
        }
        DevSeedSummary summary = devDataSeeder.seed();
        log.info(
                "Dev seed completed in {} ms — inserted {} users, {} addresses, {} categories, {} attributes, "
                        + "{} attributeValues, {} products, {} variants, {} media, {} inventoryLevels, "
                        + "{} inventoryMovements, {} promotions (total {} new rows)",
                summary.elapsedMillis(),
                summary.usersInserted(),
                summary.addressesInserted(),
                summary.categoriesInserted(),
                summary.attributesInserted(),
                summary.attributeValuesInserted(),
                summary.productsInserted(),
                summary.variantsInserted(),
                summary.mediaInserted(),
                summary.inventoryLevelsInserted(),
                summary.inventoryMovementsInserted(),
                summary.promotionsInserted(),
                summary.totalInserted());
        log.info(
                "Dev credentials — ADMIN: {} / {} | CUSTOMERS: customer001@go-ecommerce.local..customer{}@go-ecommerce.local / {}",
                properties.adminEmail(),
                properties.adminPassword(),
                String.format("%03d", properties.customerCount()),
                properties.customerPassword());
    }
}
