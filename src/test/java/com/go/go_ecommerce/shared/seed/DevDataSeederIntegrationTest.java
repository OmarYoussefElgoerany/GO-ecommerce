package com.go.go_ecommerce.shared.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.go.go_ecommerce.BaseIntegrationTest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@ActiveProfiles({"test", "dev"})
@TestPropertySource(properties = "app.dev.seed.enabled=false")
class DevDataSeederIntegrationTest extends BaseIntegrationTest {

    private static final List<String> SEEDED_TABLES = List.of(
            "users",
            "user_addresses",
            "categories",
            "attributes",
            "attribute_values",
            "products",
            "product_categories",
            "product_attributes",
            "product_variants",
            "variant_attribute_values",
            "product_media",
            "inventory_levels",
            "inventory_movements",
            "promotions");

    @Autowired
    private DevDataSeeder devDataSeeder;

    @Autowired
    private DevSeedProperties properties;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute(
                """
                TRUNCATE TABLE
                    promotions,
                    inventory_movements,
                    inventory_levels,
                    product_media,
                    variant_attribute_values,
                    product_variants,
                    product_attributes,
                    product_categories,
                    products,
                    attribute_values,
                    attributes,
                    categories,
                    refresh_tokens,
                    user_addresses,
                    users
                RESTART IDENTITY CASCADE
                """);
    }

    @Test
    void seedsOver1000ProductsAcrossModulesAndIsStrictlyIdempotentAcrossConsecutiveRuns() throws Exception {
        // First run
        DevSeedSummary firstRun = devDataSeeder.seed();
        Map<String, Long> countsAfterFirstRun = snapshotTableCounts();

        assertThat(firstRun.productsInserted()).isEqualTo(1020);
        assertThat(countsAfterFirstRun.get("products")).isEqualTo(1020L);
        assertThat(queryLong("SELECT COUNT(*) FROM products WHERE status = 'active'")).isEqualTo(1000L);
        assertThat(queryLong("SELECT COUNT(*) FROM products WHERE status = 'draft'")).isEqualTo(12L);
        assertThat(queryLong("SELECT COUNT(*) FROM products WHERE status = 'archived'")).isEqualTo(8L);

        assertThat(countsAfterFirstRun.get("users")).isEqualTo(101L);
        assertThat(countsAfterFirstRun.get("user_addresses")).isGreaterThanOrEqualTo(100L);
        assertThat(countsAfterFirstRun.get("categories")).isEqualTo(26L);
        assertThat(countsAfterFirstRun.get("attributes")).isEqualTo(6L);
        assertThat(countsAfterFirstRun.get("attribute_values")).isEqualTo(31L);
        assertThat(countsAfterFirstRun.get("product_variants")).isGreaterThanOrEqualTo(2040L);
        assertThat(countsAfterFirstRun.get("product_media")).isGreaterThanOrEqualTo(2000L);
        assertThat(countsAfterFirstRun.get("inventory_levels"))
                .isEqualTo(countsAfterFirstRun.get("product_variants"));
        assertThat(countsAfterFirstRun.get("promotions")).isEqualTo(6L);

        // Verify trigger populated option_signature on seeded variants
        assertThat(queryLong("SELECT COUNT(*) FROM product_variants WHERE option_signature IS NOT NULL"))
                .isEqualTo(countsAfterFirstRun.get("product_variants"));

        // Verify inventory edge cases (out-of-stock, low-stock <= 5, healthy > 5) & matching initial_stock movements
        assertThat(queryLong("SELECT COUNT(*) FROM inventory_levels WHERE on_hand = 0")).isGreaterThan(0L);
        assertThat(queryLong("SELECT COUNT(*) FROM inventory_levels WHERE on_hand BETWEEN 1 AND 5")).isGreaterThan(0L);
        assertThat(queryLong("SELECT COUNT(*) FROM inventory_levels WHERE on_hand > 5")).isGreaterThan(0L);
        assertThat(countsAfterFirstRun.get("inventory_movements"))
                .isEqualTo(queryLong("SELECT COUNT(*) FROM inventory_levels WHERE on_hand > 0"));

        // Verify seeded ADMIN and CUSTOMER can authenticate via /api/v1/auth/login
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(properties.adminEmail(), properties.adminPassword())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "customer001@go-ecommerce.local", "password": "%s"}
                                """.formatted(properties.customerPassword())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));

        // Verify public storefront listing sees the 1,000 active products with pagination
        mockMvc.perform(get("/api/v1/products").param("size", "20").param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1000))
                .andExpect(jsonPath("$.totalPages").value(50))
                .andExpect(jsonPath("$.items.length()").value(20));

        // Second consecutive run — must insert zero new rows and keep exact counts
        DevSeedSummary secondRun = devDataSeeder.seed();
        Map<String, Long> countsAfterSecondRun = snapshotTableCounts();

        assertThat(secondRun.totalInserted()).isZero();
        assertThat(countsAfterSecondRun).containsExactlyEntriesOf(countsAfterFirstRun);
    }

    private Map<String, Long> snapshotTableCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String table : SEEDED_TABLES) {
            counts.put(table, queryLong("SELECT COUNT(*) FROM " + table));
        }
        return counts;
    }

    private Long queryLong(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }
}
