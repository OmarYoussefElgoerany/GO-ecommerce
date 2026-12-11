package com.go.go_ecommerce.shared.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Stable API pagination envelope avoiding direct serialization of Spring Data {@code PageImpl}.
 */
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last) {

    public PageResponse {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast());
    }
}
