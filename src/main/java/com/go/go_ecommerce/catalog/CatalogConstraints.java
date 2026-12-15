package com.go.go_ecommerce.catalog;

import com.go.go_ecommerce.shared.exception.BadRequestException;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Shared validation rules and constants for the catalog module, mirroring the {@code CHECK} constraints in
 * {@code V3__catalog.sql}.
 */
public final class CatalogConstraints {

    public static final String SLUG_REGEX = "^[a-z0-9]+(-[a-z0-9]+)*$";
    public static final String SLUG_MESSAGE = "must be lowercase alphanumeric words separated by single hyphens";

    public static final String ATTRIBUTE_CODE_REGEX = "^[a-z][a-z0-9_]*$";
    public static final String ATTRIBUTE_CODE_MESSAGE =
            "must start with a lowercase letter and contain only lowercase letters, digits and underscores";

    public static final String SKU_REGEX = "^[A-Z0-9]+(-[A-Z0-9]+)*$";
    public static final String SKU_MESSAGE = "must be uppercase alphanumeric words separated by single hyphens";

    public static final String CURRENCY_REGEX = "^[A-Z]{3}$";
    public static final String URL_REGEX = "^https?://\\S+$";

    public static final int MAX_ADMIN_PAGE_SIZE = 100;

    private CatalogConstraints() {}

    /**
     * Rejects unsupported sort properties and caps the page size for admin listings.
     */
    public static Pageable validatePageable(Pageable pageable, Set<String> allowedSortProperties) {
        for (Sort.Order order : pageable.getSort()) {
            if (!allowedSortProperties.contains(order.getProperty())) {
                throw new BadRequestException(
                        "sort",
                        "Unsupported sort property '" + order.getProperty() + "'. Allowed: "
                                + String.join(", ", allowedSortProperties.stream().sorted().toList()));
            }
        }
        if (pageable.getPageSize() > MAX_ADMIN_PAGE_SIZE) {
            return PageRequest.of(pageable.getPageNumber(), MAX_ADMIN_PAGE_SIZE, pageable.getSort());
        }
        return pageable;
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
