package com.go.go_ecommerce.catalog.storefront;

import com.go.go_ecommerce.shared.exception.BadRequestException;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public enum ProductSort {
    NEWEST("newest", "p.published_at DESC, p.id DESC"),
    PRICE_ASC("price_asc", "pr.min_price ASC, p.id ASC"),
    PRICE_DESC("price_desc", "pr.max_price DESC, p.id DESC"),
    TITLE_ASC("title_asc", "p.title ASC, p.id ASC"),
    TITLE_DESC("title_desc", "p.title DESC, p.id DESC");

    private final String param;
    private final String orderByClause;

    ProductSort(String param, String orderByClause) {
        this.param = param;
        this.orderByClause = orderByClause;
    }

    public String orderByClause() {
        return orderByClause;
    }

    public static ProductSort fromParam(String raw) {
        if (raw == null || raw.isBlank()) {
            return NEWEST;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (ProductSort sort : values()) {
            if (sort.param.equals(normalized)) {
                return sort;
            }
        }
        String allowed = Arrays.stream(values()).map(s -> s.param).collect(Collectors.joining(", "));
        throw new BadRequestException("sort", "Unsupported sort '" + raw + "'. Allowed: " + allowed);
    }
}
