package com.go.go_ecommerce.shared.seed;

import com.go.go_ecommerce.shared.seed.DevSeedCatalogTemplates.AttributeSpec;
import com.go.go_ecommerce.shared.seed.DevSeedCatalogTemplates.CategorySpec;
import com.go.go_ecommerce.shared.seed.DevSeedCatalogTemplates.LocationSpec;
import com.go.go_ecommerce.shared.seed.DevSeedCatalogTemplates.ValueSpec;
import com.go.go_ecommerce.shared.seed.DevSeedCatalogTemplates.VerticalBlueprint;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Idempotent development data seeder populating realistic records across {@code identity},
 * {@code catalog}, {@code inventory}, and {@code pricing} using batched JDBC inserts.
 */
@Service
@Profile({"dev", "local"})
@RequiredArgsConstructor
public class DevDataSeeder {

    private static final int BATCH_SIZE = 500;
    private static final long DETERMINISTIC_SEED = 42L;

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final DevSeedProperties properties;
    private final Clock clock;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Transactional
    public DevSeedSummary seed() {
        long startNanos = System.nanoTime();
        Instant now = clock.instant();

        // 1. Identity: Admin + Customers + Addresses
        int usersInserted = seedUsers(now);
        int addressesInserted = seedAddresses(new Random(DETERMINISTIC_SEED + 1));

        // 2. Catalog: Categories
        int categoriesInserted = seedCategories();
        Map<String, Long> categoryIdsBySlug = loadIdMap("SELECT slug, id FROM categories");

        // 3. Catalog: Attributes & Values
        int[] attrCounts = seedAttributesAndValues();
        int attributesInserted = attrCounts[0];
        int attributeValuesInserted = attrCounts[1];
        Map<String, Long> attributeIdsByCode = loadIdMap("SELECT code, id FROM attributes");
        Map<String, AttributeValueRef> valueRefs = loadAttributeValueRefs();

        // 4. Catalog: Products, Categories, Axes
        List<PlannedProduct> plannedProducts = planProducts(new Random(DETERMINISTIC_SEED + 2), now);
        int productsInserted = seedProducts(plannedProducts);
        Map<String, Long> productIdsBySlug = loadIdMap("SELECT slug, id FROM products");

        int productCategoriesInserted = seedProductCategories(plannedProducts, productIdsBySlug, categoryIdsBySlug);
        int productAttributesInserted = seedProductAttributes(plannedProducts, productIdsBySlug, attributeIdsByCode);

        // 5. Catalog: Variants & VariantAttributeValues (DB trigger populates option_signature)
        List<PlannedVariant> plannedVariants =
                planVariants(new Random(DETERMINISTIC_SEED + 3), plannedProducts, productIdsBySlug, valueRefs);
        int variantsInserted = seedVariants(plannedVariants);
        Map<String, Long> variantIdsBySku = loadIdMap("SELECT sku, id FROM product_variants WHERE sku LIKE 'DEV-%'");
        int vavInserted = seedVariantAttributeValues(plannedVariants, variantIdsBySku, attributeIdsByCode);

        // 6. Catalog: Product Media
        int mediaInserted = seedMedia(plannedProducts, plannedVariants, productIdsBySlug, variantIdsBySku);

        // 7. Inventory: Stock Levels & Initial Stock Movements
        int[] invCounts = seedInventory(new Random(DETERMINISTIC_SEED + 4), plannedVariants, variantIdsBySku);
        int inventoryLevelsInserted = invCounts[0];
        int inventoryMovementsInserted = invCounts[1];

        // 8. Pricing: Promotions
        int promotionsInserted = seedPromotions(now);

        long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000L;
        return new DevSeedSummary(
                usersInserted,
                addressesInserted,
                categoriesInserted,
                attributesInserted,
                attributeValuesInserted,
                productsInserted,
                productCategoriesInserted,
                productAttributesInserted,
                variantsInserted,
                vavInserted,
                mediaInserted,
                inventoryLevelsInserted,
                inventoryMovementsInserted,
                promotionsInserted,
                elapsedMillis);
    }

    private int seedUsers(Instant now) {
        String adminHash = passwordEncoder.encode(properties.adminPassword());
        String customerHash = passwordEncoder.encode(properties.customerPassword());
        Timestamp verifiedAt = Timestamp.from(now);

        List<UserRow> rows = new ArrayList<>(1 + properties.customerCount());
        rows.add(new UserRow(
                properties.adminEmail(),
                "+201099000000",
                adminHash,
                "System",
                "Admin",
                "active",
                "admin",
                verifiedAt,
                verifiedAt));

        int totalCustomers = properties.customerCount();
        for (int i = 1; i <= totalCustomers; i++) {
            String first = DevSeedCatalogTemplates.FIRST_NAMES.get((i - 1) % DevSeedCatalogTemplates.FIRST_NAMES.size());
            String last = DevSeedCatalogTemplates.LAST_NAMES.get(((i - 1) / 3) % DevSeedCatalogTemplates.LAST_NAMES.size());
            String status = "active";
            Timestamp emailVerified = verifiedAt;
            Timestamp phoneVerified = verifiedAt;
            if (totalCustomers >= 10) {
                if (i >= totalCustomers - 4 && i <= totalCustomers - 2) {
                    status = "pending_verification";
                    emailVerified = null;
                    phoneVerified = null;
                } else if (i >= totalCustomers - 1) {
                    status = "suspended";
                }
            }
            rows.add(new UserRow(
                    String.format("customer%03d@go-ecommerce.local", i),
                    String.format("+201099%06d", i),
                    customerHash,
                    first,
                    last,
                    status,
                    "customer",
                    emailVerified,
                    phoneVerified));
        }

        String sql = """
                INSERT INTO users (
                    email, phone, password_hash, first_name, last_name,
                    status, role, email_verified_at, phone_verified_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (email) DO NOTHING
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, u) -> {
            ps.setString(1, u.email());
            ps.setString(2, u.phone());
            ps.setString(3, u.passwordHash());
            ps.setString(4, u.firstName());
            ps.setString(5, u.lastName());
            ps.setString(6, u.status());
            ps.setString(7, u.role());
            ps.setTimestamp(8, u.emailVerifiedAt());
            ps.setTimestamp(9, u.phoneVerifiedAt());
        });
        return countAffected(results);
    }

    private int seedAddresses(Random rng) {
        Set<Long> usersWithAddress = new HashSet<>(jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM user_addresses", Long.class));

        List<SeededUser> customers = jdbcTemplate.query(
                """
                SELECT id, first_name, last_name, phone
                FROM users
                WHERE email LIKE 'customer%@go-ecommerce.local'
                ORDER BY id
                """,
                (rs, rowNum) -> new SeededUser(
                        rs.getLong("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("phone")));

        List<AddressRow> addresses = new ArrayList<>();
        List<LocationSpec> locations = DevSeedCatalogTemplates.EGYPTIAN_LOCATIONS;
        for (int i = 0; i < customers.size(); i++) {
            SeededUser user = customers.get(i);
            if (usersWithAddress.contains(user.id())) {
                continue;
            }
            String fullName = user.firstName() + " " + user.lastName();
            LocationSpec home = locations.get(i % locations.size());
            addresses.add(new AddressRow(
                    user.id(),
                    "Home",
                    fullName,
                    user.phone(),
                    home.governorateCode(),
                    home.city(),
                    home.district(),
                    home.street(),
                    String.valueOf(10 + rng.nextInt(80)),
                    String.valueOf(1 + rng.nextInt(8)),
                    String.valueOf(101 + rng.nextInt(40)),
                    home.landmark(),
                    home.postalCode(),
                    true));

            if (i % 2 == 0) {
                LocationSpec work = locations.get((i + 5) % locations.size());
                addresses.add(new AddressRow(
                        user.id(),
                        "Work",
                        fullName,
                        user.phone(),
                        work.governorateCode(),
                        work.city(),
                        work.district(),
                        work.street(),
                        String.valueOf(20 + rng.nextInt(60)),
                        String.valueOf(2 + rng.nextInt(10)),
                        String.valueOf(201 + rng.nextInt(25)),
                        work.landmark(),
                        work.postalCode(),
                        false));
            }
        }

        if (addresses.isEmpty()) {
            return 0;
        }
        String sql = """
                INSERT INTO user_addresses (
                    user_id, label, recipient_name, phone, governorate_code, city, district,
                    street, building, floor, apartment, landmark, postal_code, is_default
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, addresses, BATCH_SIZE, (ps, a) -> {
            ps.setLong(1, a.userId());
            ps.setString(2, a.label());
            ps.setString(3, a.recipientName());
            ps.setString(4, a.phone());
            ps.setString(5, a.governorateCode());
            ps.setString(6, a.city());
            ps.setString(7, a.district());
            ps.setString(8, a.street());
            ps.setString(9, a.building());
            ps.setString(10, a.floor());
            ps.setString(11, a.apartment());
            ps.setString(12, a.landmark());
            ps.setString(13, a.postalCode());
            ps.setBoolean(14, a.isDefault());
        });
        return countAffected(results);
    }

    private int seedCategories() {
        int inserted = 0;
        // Insert in passes until all parentSlugs are resolved (3 levels max)
        List<CategorySpec> remaining = new ArrayList<>(DevSeedCatalogTemplates.CATEGORIES);
        Map<String, Long> slugToId = loadIdMap("SELECT slug, id FROM categories");

        while (!remaining.isEmpty()) {
            List<CategorySpec> ready = new ArrayList<>();
            List<CategorySpec> next = new ArrayList<>();
            for (CategorySpec spec : remaining) {
                if (spec.parentSlug() == null || slugToId.containsKey(spec.parentSlug())) {
                    ready.add(spec);
                } else {
                    next.add(spec);
                }
            }
            if (ready.isEmpty()) {
                throw new IllegalStateException("Unresolvable category parent slugs: " + next);
            }
            Map<String, Long> parentLookup = slugToId;
            String sql = """
                    INSERT INTO categories (parent_id, slug, name, name_ar, description, position, is_active)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT (slug) DO NOTHING
                    """;
            int[][] results = jdbcTemplate.batchUpdate(sql, ready, BATCH_SIZE, (ps, c) -> {
                Long parentId = c.parentSlug() != null ? parentLookup.get(c.parentSlug()) : null;
                if (parentId != null) {
                    ps.setLong(1, parentId);
                } else {
                    ps.setNull(1, java.sql.Types.BIGINT);
                }
                ps.setString(2, c.slug());
                ps.setString(3, c.name());
                ps.setString(4, c.nameAr());
                ps.setString(5, c.name() + " collection");
                ps.setInt(6, c.position());
                ps.setBoolean(7, c.active());
            });
            inserted += countAffected(results);
            slugToId = loadIdMap("SELECT slug, id FROM categories");
            remaining = next;
        }
        return inserted;
    }

    private int[] seedAttributesAndValues() {
        List<AttributeSpec> specs = DevSeedCatalogTemplates.ATTRIBUTES;
        String attrSql = """
                INSERT INTO attributes (code, name, name_ar, position)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (code) DO NOTHING
                """;
        int attrInserted = countAffected(jdbcTemplate.batchUpdate(attrSql, specs, BATCH_SIZE, (ps, a) -> {
            ps.setString(1, a.code());
            ps.setString(2, a.name());
            ps.setString(3, a.nameAr());
            ps.setInt(4, a.position());
        }));

        Map<String, Long> attrIds = loadIdMap("SELECT code, id FROM attributes");
        List<AttributeValueInsert> valueInserts = new ArrayList<>();
        for (AttributeSpec a : specs) {
            Long attrId = attrIds.get(a.code());
            for (ValueSpec v : a.values()) {
                valueInserts.add(new AttributeValueInsert(attrId, v.code(), v.label(), v.labelAr(), v.position()));
            }
        }
        String valSql = """
                INSERT INTO attribute_values (attribute_id, code, label, label_ar, position)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (attribute_id, code) DO NOTHING
                """;
        int valuesInserted = countAffected(jdbcTemplate.batchUpdate(valSql, valueInserts, BATCH_SIZE, (ps, v) -> {
            ps.setLong(1, v.attributeId());
            ps.setString(2, v.code());
            ps.setString(3, v.label());
            ps.setString(4, v.labelAr());
            ps.setInt(5, v.position());
        }));
        return new int[] {attrInserted, valuesInserted};
    }

    private List<PlannedProduct> planProducts(Random rng, Instant now) {
        int activeCount = properties.activeProductCount();
        int draftCount = properties.draftProductCount();
        int archivedCount = properties.archivedProductCount();
        int total = activeCount + draftCount + archivedCount;

        List<VerticalBlueprint> verticals = DevSeedCatalogTemplates.VERTICALS;
        List<PlannedProduct> planned = new ArrayList<>(total);

        for (int i = 0; i < total; i++) {
            VerticalBlueprint v = verticals.get(i % verticals.size());
            int nounIdx = (i / verticals.size()) % v.nouns().size();
            int adjIdx = ((i / (verticals.size() * v.nouns().size())) + i) % v.adjectives().size();
            String adj = v.adjectives().get(adjIdx);
            String noun = v.nouns().get(nounIdx);
            String arabicNoun = v.arabicNouns().get(nounIdx);

            String slugBase = (v.key() + "-" + adj + "-" + noun)
                    .toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9]+", "-")
                    .replaceAll("^-|-$", "");
            String slug = String.format("%s-%04d", slugBase, i + 1);
            String title = String.format("%s %s %s #%04d", v.brandPrefix(), adj, noun, i + 1);
            String titleAr = String.format("%s %s #%04d", arabicNoun, v.brandPrefix(), i + 1);
            String description = String.format(
                    "%s by %s. Authentic Egyptian storefront item crafted for daily reliability and fast Cairo/Alexandria delivery.",
                    title, v.brandPrefix());

            String status;
            Timestamp publishedAt;
            if (i < activeCount) {
                status = "active";
                long ageMinutes = rng.nextInt(180 * 24 * 60);
                publishedAt = Timestamp.from(now.minus(ageMinutes, ChronoUnit.MINUTES));
            } else if (i < activeCount + draftCount) {
                status = "draft";
                publishedAt = null;
            } else {
                status = "archived";
                long ageMinutes = (30L + rng.nextInt(170)) * 24 * 60;
                publishedAt = Timestamp.from(now.minus(ageMinutes, ChronoUnit.MINUTES));
            }

            List<String> catSlugs = new ArrayList<>(2);
            int catIdx = i % v.leafCategorySlugs().size();
            catSlugs.add(v.leafCategorySlugs().get(catIdx));
            if (i % 5 == 0 && v.leafCategorySlugs().size() > 1) {
                catSlugs.add(v.leafCategorySlugs().get((catIdx + 1) % v.leafCategorySlugs().size()));
            }

            Map<String, Object> specsMap = new LinkedHashMap<>();
            specsMap.put("brand", v.brandPrefix());
            specsMap.put("series", adj);
            specsMap.put("warrantyMonths", v.key().equals("electronics") ? 24 : 12);
            specsMap.put("origin", "EG");
            String specsJson = jsonMapper.writeValueAsString(specsMap);

            planned.add(new PlannedProduct(
                    i,
                    slug,
                    title,
                    titleAr,
                    description,
                    v.exemptTax() ? "exempt" : "standard",
                    status,
                    specsJson,
                    publishedAt,
                    catSlugs,
                    v));
        }
        return planned;
    }

    private int seedProducts(List<PlannedProduct> plannedProducts) {
        Map<String, Long> taxCategoryIds = loadIdMap("SELECT code, id FROM tax_categories");
        String sql = """
                INSERT INTO products (
                    slug, title, title_ar, description, tax_category_id, status, specs, published_at
                ) VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
                ON CONFLICT (slug) DO NOTHING
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, plannedProducts, BATCH_SIZE, (ps, p) -> {
            ps.setString(1, p.slug());
            ps.setString(2, p.title());
            ps.setString(3, p.titleAr());
            ps.setString(4, p.description());
            ps.setLong(5, taxCategoryIds.get(p.taxCategoryCode()));
            ps.setString(6, p.status());
            ps.setString(7, p.specsJson());
            ps.setTimestamp(8, p.publishedAt());
        });
        return countAffected(results);
    }

    private int seedProductCategories(
            List<PlannedProduct> plannedProducts,
            Map<String, Long> productIdsBySlug,
            Map<String, Long> categoryIdsBySlug) {
        List<long[]> rows = new ArrayList<>();
        for (PlannedProduct p : plannedProducts) {
            Long productId = productIdsBySlug.get(p.slug());
            for (int pos = 0; pos < p.categorySlugs().size(); pos++) {
                Long categoryId = categoryIdsBySlug.get(p.categorySlugs().get(pos));
                if (productId != null && categoryId != null) {
                    rows.add(new long[] {productId, categoryId, pos});
                }
            }
        }
        String sql = """
                INSERT INTO product_categories (product_id, category_id, position)
                VALUES (?, ?, ?)
                ON CONFLICT (product_id, category_id) DO NOTHING
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setLong(1, r[0]);
            ps.setLong(2, r[1]);
            ps.setInt(3, (int) r[2]);
        });
        return countAffected(results);
    }

    private int seedProductAttributes(
            List<PlannedProduct> plannedProducts,
            Map<String, Long> productIdsBySlug,
            Map<String, Long> attributeIdsByCode) {
        List<long[]> rows = new ArrayList<>();
        for (PlannedProduct p : plannedProducts) {
            Long productId = productIdsBySlug.get(p.slug());
            VerticalBlueprint v = p.vertical();
            rows.add(new long[] {productId, attributeIdsByCode.get(v.firstAxis()), 0});
            if (v.secondAxis() != null) {
                rows.add(new long[] {productId, attributeIdsByCode.get(v.secondAxis()), 1});
            }
        }
        String sql = """
                INSERT INTO product_attributes (product_id, attribute_id, position)
                VALUES (?, ?, ?)
                ON CONFLICT (product_id, attribute_id) DO NOTHING
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setLong(1, r[0]);
            ps.setLong(2, r[1]);
            ps.setInt(3, (int) r[2]);
        });
        return countAffected(results);
    }

    private List<PlannedVariant> planVariants(
            Random rng,
            List<PlannedProduct> plannedProducts,
            Map<String, Long> productIdsBySlug,
            Map<String, AttributeValueRef> valueRefs) {
        Map<String, List<AttributeValueRef>> valuesByAxis = new HashMap<>();
        for (AttributeSpec attr : DevSeedCatalogTemplates.ATTRIBUTES) {
            List<AttributeValueRef> list = new ArrayList<>(attr.values().size());
            for (ValueSpec val : attr.values()) {
                list.add(valueRefs.get(attr.code() + ":" + val.code()));
            }
            valuesByAxis.put(attr.code(), list);
        }

        List<PlannedVariant> planned = new ArrayList<>(plannedProducts.size() * 3);
        for (PlannedProduct p : plannedProducts) {
            Long productId = productIdsBySlug.get(p.slug());
            VerticalBlueprint v = p.vertical();
            List<AttributeValueRef> axis1Values = valuesByAxis.get(v.firstAxis());
            List<AttributeValueRef> axis2Values = v.secondAxis() != null ? valuesByAxis.get(v.secondAxis()) : null;

            // Build all unique option combinations for this product, then deterministically shuffle and take 2..4
            List<List<AttributeValueRef>> combinations = new ArrayList<>();
            for (AttributeValueRef val1 : axis1Values) {
                if (axis2Values == null) {
                    combinations.add(List.of(val1));
                } else {
                    for (AttributeValueRef val2 : axis2Values) {
                        combinations.add(List.of(val1, val2));
                    }
                }
            }
            Collections.shuffle(combinations, rng);
            int count = Math.min(2 + rng.nextInt(3), combinations.size()); // 2..4 variants

            long span = Math.max(100L, (v.maxPricePt() - v.minPricePt()) / 100L);
            long basePrice = v.minPricePt() + (Math.abs(rng.nextLong()) % span) * 100L;

            for (int k = 0; k < count; k++) {
                List<AttributeValueRef> combo = combinations.get(k);
                String sku = String.format("DEV-%04d-V%d", p.index() + 1, k + 1);
                String barcode = String.format("6221000%06d", (long) p.index() * 10L + k + 1);
                String title = combo.size() == 1
                        ? combo.get(0).label()
                        : combo.get(0).label() + " / " + combo.get(1).label();

                long price = basePrice + k * 500L;
                Long compareAt = (p.index() + k) % 5 < 2 ? price + Math.max(1000L, (price / 500L) * 100L) : null;
                boolean active = !(p.index() % 20 == 0 && count >= 3 && k == count - 1);
                int weight = v.baseWeightGrams() + k * 25;

                planned.add(new PlannedVariant(
                        p.index(),
                        productId,
                        p.slug(),
                        sku,
                        barcode,
                        title,
                        price,
                        compareAt,
                        weight,
                        active,
                        combo));
            }
        }
        return planned;
    }

    private int seedVariants(List<PlannedVariant> plannedVariants) {
        Map<String, Long> existingBySku = loadIdMap("SELECT sku, id FROM product_variants WHERE sku LIKE 'DEV-%'");
        List<PlannedVariant> toInsert = plannedVariants.stream()
                .filter(v -> !existingBySku.containsKey(v.sku()))
                .toList();
        if (toInsert.isEmpty()) {
            return 0;
        }
        String sql = """
                INSERT INTO product_variants (
                    product_id, sku, barcode, title, price_amount, compare_at_amount,
                    currency, weight_grams, is_active
                ) VALUES (?, ?, ?, ?, ?, ?, 'EGP', ?, ?)
                ON CONFLICT (sku) DO NOTHING
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, toInsert, BATCH_SIZE, (ps, v) -> {
            ps.setLong(1, v.productId());
            ps.setString(2, v.sku());
            ps.setString(3, v.barcode());
            ps.setString(4, v.title());
            ps.setLong(5, v.priceAmount());
            if (v.compareAtAmount() != null) {
                ps.setLong(6, v.compareAtAmount());
            } else {
                ps.setNull(6, java.sql.Types.BIGINT);
            }
            ps.setInt(7, v.weightGrams());
            ps.setBoolean(8, v.active());
        });
        return countAffected(results);
    }

    private int seedVariantAttributeValues(
            List<PlannedVariant> plannedVariants,
            Map<String, Long> variantIdsBySku,
            Map<String, Long> attributeIdsByCode) {
        Set<Long> variantsWithOptions = new HashSet<>(
                jdbcTemplate.queryForList("SELECT DISTINCT variant_id FROM variant_attribute_values", Long.class));

        List<long[]> rows = new ArrayList<>(plannedVariants.size() * 2);
        for (PlannedVariant v : plannedVariants) {
            Long variantId = variantIdsBySku.get(v.sku());
            if (variantId == null || variantsWithOptions.contains(variantId)) {
                continue;
            }
            for (AttributeValueRef opt : v.options()) {
                Long attrId = attributeIdsByCode.get(opt.attributeCode());
                rows.add(new long[] {variantId, v.productId(), attrId, opt.id()});
            }
        }
        if (rows.isEmpty()) {
            return 0;
        }
        String sql = """
                INSERT INTO variant_attribute_values (variant_id, product_id, attribute_id, attribute_value_id)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (variant_id, attribute_id) DO NOTHING
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setLong(1, r[0]);
            ps.setLong(2, r[1]);
            ps.setLong(3, r[2]);
            ps.setLong(4, r[3]);
        });
        return countAffected(results);
    }

    private int seedMedia(
            List<PlannedProduct> plannedProducts,
            List<PlannedVariant> plannedVariants,
            Map<String, Long> productIdsBySlug,
            Map<String, Long> variantIdsBySku) {
        Set<Long> productsWithMedia = new HashSet<>(
                jdbcTemplate.queryForList("SELECT DISTINCT product_id FROM product_media", Long.class));

        Map<Long, List<PlannedVariant>> variantsByProduct = new HashMap<>();
        for (PlannedVariant v : plannedVariants) {
            variantsByProduct.computeIfAbsent(v.productId(), k -> new ArrayList<>()).add(v);
        }

        List<MediaRow> mediaRows = new ArrayList<>(plannedProducts.size() * 3);
        for (PlannedProduct p : plannedProducts) {
            Long productId = productIdsBySlug.get(p.slug());
            if (productId == null || productsWithMedia.contains(productId)) {
                continue;
            }
            mediaRows.add(new MediaRow(
                    productId,
                    null,
                    "https://cdn.go-ecommerce.local/products/" + p.slug() + "/hero.webp",
                    p.title(),
                    0));

            List<PlannedVariant> pVariants = variantsByProduct.getOrDefault(productId, List.of());
            int limit = Math.min(2, pVariants.size());
            for (int i = 0; i < limit; i++) {
                PlannedVariant pv = pVariants.get(i);
                Long variantId = variantIdsBySku.get(pv.sku());
                mediaRows.add(new MediaRow(
                        productId,
                        variantId,
                        "https://cdn.go-ecommerce.local/products/" + p.slug() + "/" + pv.sku().toLowerCase(Locale.ROOT) + ".webp",
                        p.title() + " - " + pv.title(),
                        i + 1));
            }
        }

        if (mediaRows.isEmpty()) {
            return 0;
        }
        String sql = """
                INSERT INTO product_media (product_id, variant_id, url, alt_text, position)
                VALUES (?, ?, ?, ?, ?)
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, mediaRows, BATCH_SIZE, (ps, m) -> {
            ps.setLong(1, m.productId());
            if (m.variantId() != null) {
                ps.setLong(2, m.variantId());
            } else {
                ps.setNull(2, java.sql.Types.BIGINT);
            }
            ps.setString(3, m.url());
            ps.setString(4, m.altText());
            ps.setInt(5, m.position());
        });
        return countAffected(results);
    }

    private int[] seedInventory(
            Random rng, List<PlannedVariant> plannedVariants, Map<String, Long> variantIdsBySku) {
        Set<Long> existingLevelVariants = new HashSet<>(
                jdbcTemplate.queryForList("SELECT variant_id FROM inventory_levels", Long.class));

        List<long[]> levels = new ArrayList<>(plannedVariants.size());
        List<long[]> movements = new ArrayList<>(plannedVariants.size());

        for (int i = 0; i < plannedVariants.size(); i++) {
            PlannedVariant v = plannedVariants.get(i);
            Long variantId = variantIdsBySku.get(v.sku());
            if (variantId == null || existingLevelVariants.contains(variantId)) {
                continue;
            }
            int bucket = i % 20;
            int onHand;
            if (bucket == 0) {
                onHand = 0; // ~5% out-of-stock
            } else if (bucket <= 3) {
                onHand = 1 + rng.nextInt(5); // ~15% low stock (1..5)
            } else {
                onHand = 15 + rng.nextInt(136); // ~80% healthy stock (15..150)
            }
            levels.add(new long[] {variantId, onHand});
            if (onHand > 0) {
                movements.add(new long[] {variantId, onHand});
            }
        }

        int levelsInserted = 0;
        int movementsInserted = 0;
        if (!levels.isEmpty()) {
            String levelSql = """
                    INSERT INTO inventory_levels (variant_id, on_hand)
                    VALUES (?, ?)
                    ON CONFLICT (variant_id) DO NOTHING
                    """;
            levelsInserted = countAffected(jdbcTemplate.batchUpdate(levelSql, levels, BATCH_SIZE, (ps, l) -> {
                ps.setLong(1, l[0]);
                ps.setInt(2, (int) l[1]);
            }));
        }
        if (!movements.isEmpty()) {
            String movementSql = """
                    INSERT INTO inventory_movements (
                        variant_id, delta_on_hand, delta_reserved, reason, note, created_by
                    ) VALUES (?, ?, 0, 'initial_stock', 'Dev seed initial stock', 'dev-seeder')
                    """;
            movementsInserted = countAffected(
                    jdbcTemplate.batchUpdate(movementSql, movements, BATCH_SIZE, (ps, m) -> {
                        ps.setLong(1, m[0]);
                        ps.setInt(2, (int) m[1]);
                    }));
        }
        return new int[] {levelsInserted, movementsInserted};
    }

    private int seedPromotions(Instant now) {
        List<PromotionRow> promos = List.of(
                new PromotionRow(
                        "WELCOME10",
                        "10% off orders over 500 EGP",
                        "percentage",
                        1000L,
                        50_000L,
                        Timestamp.from(now.minus(7, ChronoUnit.DAYS)),
                        Timestamp.from(now.plus(180, ChronoUnit.DAYS)),
                        1000,
                        1,
                        true),
                new PromotionRow(
                        "SAVE100EGP",
                        "100 EGP off orders over 1,000 EGP",
                        "fixed_amount",
                        10_000L,
                        100_000L,
                        Timestamp.from(now.minus(3, ChronoUnit.DAYS)),
                        Timestamp.from(now.plus(90, ChronoUnit.DAYS)),
                        500,
                        2,
                        true),
                new PromotionRow(
                        "FREESHIP",
                        "Free shipping on orders over 750 EGP",
                        "free_shipping",
                        0L,
                        75_000L,
                        Timestamp.from(now.minus(1, ChronoUnit.DAYS)),
                        Timestamp.from(now.plus(120, ChronoUnit.DAYS)),
                        null,
                        5,
                        true),
                new PromotionRow(
                        "VIP25",
                        "25% off orders over 2,500 EGP",
                        "percentage",
                        2500L,
                        250_000L,
                        Timestamp.from(now),
                        Timestamp.from(now.plus(60, ChronoUnit.DAYS)),
                        200,
                        1,
                        true),
                new PromotionRow(
                        "EXPIRED2025",
                        "Expired seasonal promotion",
                        "percentage",
                        1500L,
                        0L,
                        Timestamp.from(now.minus(120, ChronoUnit.DAYS)),
                        Timestamp.from(now.minus(30, ChronoUnit.DAYS)),
                        100,
                        1,
                        false),
                new PromotionRow(
                        "UPCOMING15",
                        "Upcoming 15% holiday promotion",
                        "percentage",
                        1500L,
                        50_000L,
                        Timestamp.from(now.plus(15, ChronoUnit.DAYS)),
                        Timestamp.from(now.plus(45, ChronoUnit.DAYS)),
                        500,
                        1,
                        true));

        String sql = """
                INSERT INTO promotions (
                    code, description, type, value, min_subtotal_amount,
                    starts_at, ends_at, usage_limit, per_user_limit, is_active
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (code) DO NOTHING
                """;
        int[][] results = jdbcTemplate.batchUpdate(sql, promos, BATCH_SIZE, (ps, p) -> {
            ps.setString(1, p.code());
            ps.setString(2, p.description());
            ps.setString(3, p.type());
            ps.setLong(4, p.value());
            ps.setLong(5, p.minSubtotalAmount());
            ps.setTimestamp(6, p.startsAt());
            ps.setTimestamp(7, p.endsAt());
            if (p.usageLimit() != null) {
                ps.setInt(8, p.usageLimit());
            } else {
                ps.setNull(8, java.sql.Types.INTEGER);
            }
            ps.setInt(9, p.perUserLimit());
            ps.setBoolean(10, p.active());
        });
        return countAffected(results);
    }

    private Map<String, Long> loadIdMap(String sql) {
        Map<String, Long> map = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getString(1), rs.getLong(2));
        });
        return map;
    }

    private Map<String, AttributeValueRef> loadAttributeValueRefs() {
        Map<String, AttributeValueRef> map = new HashMap<>();
        jdbcTemplate.query(
                """
                SELECT av.id, a.code AS attr_code, av.code AS val_code, av.label
                FROM attribute_values av
                JOIN attributes a ON a.id = av.attribute_id
                """,
                rs -> {
                    String attrCode = rs.getString("attr_code");
                    String valCode = rs.getString("val_code");
                    map.put(
                            attrCode + ":" + valCode,
                            new AttributeValueRef(
                                    rs.getLong("id"), attrCode, valCode, rs.getString("label")));
                });
        return map;
    }

    private static int countAffected(int[][] batches) {
        int sum = 0;
        for (int[] batch : batches) {
            for (int count : batch) {
                if (count > 0) {
                    sum += count;
                }
            }
        }
        return sum;
    }

    private record UserRow(
            String email,
            String phone,
            String passwordHash,
            String firstName,
            String lastName,
            String status,
            String role,
            Timestamp emailVerifiedAt,
            Timestamp phoneVerifiedAt) {}

    private record SeededUser(Long id, String firstName, String lastName, String phone) {}

    private record AddressRow(
            Long userId,
            String label,
            String recipientName,
            String phone,
            String governorateCode,
            String city,
            String district,
            String street,
            String building,
            String floor,
            String apartment,
            String landmark,
            String postalCode,
            boolean isDefault) {}

    private record AttributeValueInsert(Long attributeId, String code, String label, String labelAr, int position) {}

    private record AttributeValueRef(Long id, String attributeCode, String valueCode, String label) {}

    private record PlannedProduct(
            int index,
            String slug,
            String title,
            String titleAr,
            String description,
            String taxCategoryCode,
            String status,
            String specsJson,
            Timestamp publishedAt,
            List<String> categorySlugs,
            VerticalBlueprint vertical) {}

    private record PlannedVariant(
            int productIndex,
            Long productId,
            String productSlug,
            String sku,
            String barcode,
            String title,
            long priceAmount,
            Long compareAtAmount,
            int weightGrams,
            boolean active,
            List<AttributeValueRef> options) {}

    private record MediaRow(Long productId, Long variantId, String url, String altText, int position) {}

    private record PromotionRow(
            String code,
            String description,
            String type,
            long value,
            long minSubtotalAmount,
            Timestamp startsAt,
            Timestamp endsAt,
            Integer usageLimit,
            int perUserLimit,
            boolean active) {}
}
