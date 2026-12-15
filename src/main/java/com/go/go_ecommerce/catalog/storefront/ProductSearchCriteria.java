package com.go.go_ecommerce.catalog.storefront;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ProductSearchCriteria(
        String category,

        @PositiveOrZero(message = "minPrice must be zero or positive")
        Long minPrice,

        @PositiveOrZero(message = "maxPrice must be zero or positive")
        Long maxPrice,

        List<
                        @Pattern(
                                regexp = "^[a-z][a-z0-9_]*:[a-z0-9]+(-[a-z0-9]+)*$",
                                message = "Attribute filter must be in 'code:value' format")
                        String>
                attr,

        String q,

        String sort,

        @PositiveOrZero(message = "page must be zero or positive")
        Integer page,

        @Min(value = 1, message = "size must be at least 1")
        @Max(value = 50, message = "size must not exceed 50")
        Integer size) {

    @AssertTrue(message = "minPrice must be less than or equal to maxPrice")
    public boolean isValidPriceRange() {
        return minPrice == null || maxPrice == null || minPrice <= maxPrice;
    }

    public int resolvedPage() {
        return page != null ? page : 0;
    }

    public int resolvedSize() {
        return size != null ? size : 20;
    }

    public ProductSort resolvedSort() {
        return ProductSort.fromParam(sort);
    }

    public Map<String, List<String>> parsedAttributes() {
        if (attr == null || attr.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (String entry : attr) {
            int colon = entry.indexOf(':');
            String code = entry.substring(0, colon);
            String value = entry.substring(colon + 1);
            grouped.computeIfAbsent(code, k -> new ArrayList<>()).add(value);
        }
        return grouped;
    }
}
