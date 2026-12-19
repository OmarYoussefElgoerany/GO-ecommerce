package com.go.go_ecommerce.catalog.product.dto;

import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.media.dto.MediaResponse;
import com.go.go_ecommerce.catalog.variant.dto.VariantResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductAdminDetailResponse(
        Long id,
        String slug,
        String title,
        String titleAr,
        String description,
        ProductStatus status,
        Map<String, Object> specs,
        TaxCategoryDto taxCategory,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt,
        List<CategoryAssignmentDto> categories,
        List<ProductAxisResponse> attributes,
        List<VariantResponse> variants,
        List<MediaResponse> media) {

    public ProductAdminDetailResponse {
        specs = specs == null ? Map.of() : Map.copyOf(specs);
        categories = categories == null ? List.of() : List.copyOf(categories);
        attributes = attributes == null ? List.of() : List.copyOf(attributes);
        variants = variants == null ? List.of() : List.copyOf(variants);
        media = media == null ? List.of() : List.copyOf(media);
    }

    public record TaxCategoryDto(Long id, String code, String name) {}

    public record CategoryAssignmentDto(Long id, String slug, String name, int position, boolean active) {}
}
