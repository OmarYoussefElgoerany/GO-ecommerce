package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.catalog.storefront.ProductSort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ProductSearchRepository {

    private final EntityManager entityManager;

    public SearchResult search(
            List<Long> categoryIds,
            Long minPrice,
            Long maxPrice,
            Map<String, List<String>> attrFilters,
            String rawQuery,
            ProductSort sort,
            int page,
            int size) {
        Map<String, Object> params = new HashMap<>();
        StringBuilder whereClauses = new StringBuilder();
        whereClauses.append(" WHERE p.status = 'active' AND p.published_at IS NOT NULL ");

        if (categoryIds != null && !categoryIds.isEmpty()) {
            whereClauses.append(
                    " AND EXISTS (SELECT 1 FROM product_categories pc "
                            + "WHERE pc.product_id = p.id AND pc.category_id IN (:categoryIds)) ");
            params.put("categoryIds", categoryIds);
        }

        whereClauses.append(" AND EXISTS (SELECT 1 FROM product_variants v WHERE v.product_id = p.id AND v.is_active ");
        if (minPrice != null) {
            whereClauses.append(" AND v.price_amount >= :minPrice ");
            params.put("minPrice", minPrice);
        }
        if (maxPrice != null) {
            whereClauses.append(" AND v.price_amount <= :maxPrice ");
            params.put("maxPrice", maxPrice);
        }
        if (attrFilters != null && !attrFilters.isEmpty()) {
            int idx = 0;
            for (Map.Entry<String, List<String>> entry : attrFilters.entrySet()) {
                String codeParam = "attrCode" + idx;
                String valuesParam = "attrVals" + idx;
                whereClauses
                        .append(" AND EXISTS (SELECT 1 FROM variant_attribute_values x ")
                        .append("JOIN attributes a ON a.id = x.attribute_id ")
                        .append("JOIN attribute_values av ON av.id = x.attribute_value_id ")
                        .append("WHERE x.variant_id = v.id AND a.code = :")
                        .append(codeParam)
                        .append(" AND av.code IN (:")
                        .append(valuesParam)
                        .append(")) ");
                params.put(codeParam, entry.getKey());
                params.put(valuesParam, entry.getValue());
                idx++;
            }
        }
        whereClauses.append(") ");

        String q = CatalogConstraints.trimToNull(rawQuery);
        if (q != null) {
            String escaped = q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            whereClauses.append(
                    " AND (p.search_vector @@ plainto_tsquery('simple', :q) "
                            + "OR p.title ILIKE :likeQ ESCAPE '\\') ");
            params.put("q", q);
            params.put("likeQ", "%" + escaped + "%");
        }

        Query countQuery = entityManager.createNativeQuery("SELECT COUNT(*) FROM products p" + whereClauses);
        params.forEach(countQuery::setParameter);
        long totalElements = ((Number) countQuery.getSingleResult()).longValue();
        if (totalElements == 0) {
            return new SearchResult(List.of(), 0L);
        }

        String selectSql = "SELECT p.id, p.slug, p.title, p.title_ar, p.published_at, "
                + "pr.min_price, pr.max_price, pr.min_compare_at, pr.currency "
                + "FROM products p "
                + "JOIN LATERAL ("
                + "  SELECT min(v.price_amount) AS min_price, "
                + "         max(v.price_amount) AS max_price, "
                + "         min(v.compare_at_amount) AS min_compare_at, "
                + "         min(v.currency) AS currency "
                + "  FROM product_variants v "
                + "  WHERE v.product_id = p.id AND v.is_active"
                + ") pr ON pr.min_price IS NOT NULL "
                + whereClauses
                + " ORDER BY "
                + sort.orderByClause()
                + " LIMIT :limit OFFSET :offset";

        Query dataQuery = entityManager.createNativeQuery(selectSql);
        params.forEach(dataQuery::setParameter);
        dataQuery.setParameter("limit", size);
        dataQuery.setParameter("offset", (long) page * size);

        @SuppressWarnings("unchecked")
        List<Object[]> rawRows = dataQuery.getResultList();
        List<ProductListingRow> rows = rawRows.stream()
                .map(row -> new ProductListingRow(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (String) row[2],
                        (String) row[3],
                        toInstant(row[4]),
                        ((Number) row[5]).longValue(),
                        ((Number) row[6]).longValue(),
                        row[7] != null ? ((Number) row[7]).longValue() : null,
                        (String) row[8]))
                .toList();
        return new SearchResult(rows, totalElements);
    }

    public Map<Long, ThumbnailRow> findThumbnailsByProductIds(List<Long> productIds) {
        if (productIds.isEmpty()) {
            return Map.of();
        }
        String sql = """
                SELECT DISTINCT ON (pm.product_id) pm.product_id, pm.url, pm.alt_text
                FROM product_media pm
                LEFT JOIN product_variants pv ON pv.id = pm.variant_id
                WHERE pm.product_id IN (:productIds)
                  AND (pm.variant_id IS NULL OR pv.is_active)
                ORDER BY pm.product_id, pm.position ASC, pm.id ASC
                """;
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager
                .createNativeQuery(sql)
                .setParameter("productIds", productIds)
                .getResultList();
        Map<Long, ThumbnailRow> result = new HashMap<>(rows.size());
        for (Object[] row : rows) {
            Long productId = ((Number) row[0]).longValue();
            result.put(productId, new ThumbnailRow((String) row[1], (String) row[2]));
        }
        return result;
    }

    private Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof OffsetDateTime odt) {
            return odt.toInstant();
        }
        if (value instanceof Timestamp ts) {
            return ts.toInstant();
        }
        throw new IllegalStateException("Unexpected timestamp type: " + value.getClass());
    }

    public record SearchResult(List<ProductListingRow> rows, long totalElements) {}

    public record ProductListingRow(
            Long id,
            String slug,
            String title,
            String titleAr,
            Instant publishedAt,
            long minPriceAmount,
            long maxPriceAmount,
            Long compareAtAmount,
            String currency) {}

    public record ThumbnailRow(String url, String altText) {}
}
