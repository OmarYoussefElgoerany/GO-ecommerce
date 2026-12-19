package com.go.go_ecommerce.catalog.storefront.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductDetailResponse(
        Long id,
        String slug,
        String title,
        String titleAr,
        String description,
        Map<String, Object> specs,
        TaxCategoryRef taxCategory,
        Instant publishedAt,
        List<CategoryRef> categories,
        List<AttributeAxisDto> attributes,
        List<VariantDto> variants,
        List<MediaDto> media) {

    public ProductDetailResponse {
        specs = specs == null ? Map.of() : Map.copyOf(specs);
        categories = categories == null ? List.of() : List.copyOf(categories);
        attributes = attributes == null ? List.of() : List.copyOf(attributes);
        variants = variants == null ? List.of() : List.copyOf(variants);
        media = media == null ? List.of() : List.copyOf(media);
    }

    public record TaxCategoryRef(String code, String name) {}

    public record CategoryRef(Long id, String slug, String name, String nameAr) {}

    public record AttributeValueRef(String code, String label, String labelAr) {}

    public record AttributeAxisDto(String code, String name, String nameAr, List<AttributeValueRef> values) {
        public AttributeAxisDto {
            values = values == null ? List.of() : List.copyOf(values);
        }
    }

    public record VariantOptionDto(String attributeCode, String valueCode, String label, String labelAr) {}

    public record VariantDto(
            Long id,
            String sku,
            String title,
            String optionSignature,
            Long priceAmount,
            Long compareAtAmount,
            String currency,
            Integer weightGrams,
            List<VariantOptionDto> options) {
        public VariantDto {
            options = options == null ? List.of() : List.copyOf(options);
        }
    }

    public record MediaDto(Long id, String url, String altText, int position, Long variantId) {}
}
