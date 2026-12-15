package com.go.go_ecommerce.catalog.category.dto;

import java.util.List;

public record PublicCategoryDetailResponse(PublicCategoryResponse category, List<PublicCategoryResponse> children) {

    public PublicCategoryDetailResponse {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
