package com.go.go_ecommerce.catalog.storefront.dto;

import com.go.go_ecommerce.catalog.entity.AttributeValue;
import com.go.go_ecommerce.catalog.entity.Category;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductMedia;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.product.ProductDetailLoader.LoadedProductGraph;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    public record CategoryRef(Long id, String slug, String name, String nameAr) {
        public static CategoryRef from(ProductCategory pc) {
            Category c = pc.getCategory();
            return new CategoryRef(c.getId(), c.getSlug(), c.getName(), c.getNameAr());
        }
    }

    public record AttributeValueRef(String code, String label, String labelAr) {
        public static AttributeValueRef from(AttributeValue av) {
            return new AttributeValueRef(av.getCode(), av.getLabel(), av.getLabelAr());
        }
    }

    public record AttributeAxisDto(String code, String name, String nameAr, List<AttributeValueRef> values) {
        public AttributeAxisDto {
            values = values == null ? List.of() : List.copyOf(values);
        }
    }

    public record VariantOptionDto(String attributeCode, String valueCode, String label, String labelAr) {
        public static VariantOptionDto from(VariantAttributeValue vav) {
            return new VariantOptionDto(
                    vav.getAttribute().getCode(),
                    vav.getAttributeValue().getCode(),
                    vav.getAttributeValue().getLabel(),
                    vav.getAttributeValue().getLabelAr());
        }
    }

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

    public record MediaDto(Long id, String url, String altText, int position, Long variantId) {
        public static MediaDto from(ProductMedia media) {
            return new MediaDto(
                    media.getId(),
                    media.getUrl(),
                    media.getAltText(),
                    media.getPosition(),
                    media.getVariant() != null ? media.getVariant().getId() : null);
        }
    }

    public static ProductDetailResponse from(LoadedProductGraph graph) {
        Product p = graph.product();
        Map<Long, Map<Long, AttributeValue>> usedValuesByAttribute = new LinkedHashMap<>();
        for (List<VariantAttributeValue> vavs : graph.variantOptions().values()) {
            for (VariantAttributeValue vav : vavs) {
                usedValuesByAttribute
                        .computeIfAbsent(vav.getAttribute().getId(), k -> new LinkedHashMap<>())
                        .putIfAbsent(vav.getAttributeValue().getId(), vav.getAttributeValue());
            }
        }

        List<AttributeAxisDto> attributes = graph.attributes().stream()
                .map(pa -> {
                    Map<Long, AttributeValue> valueMap =
                            usedValuesByAttribute.getOrDefault(pa.getAttribute().getId(), Map.of());
                    List<AttributeValueRef> values = valueMap.values().stream()
                            .sorted(Comparator.comparing(AttributeValue::getPosition)
                                    .thenComparing(AttributeValue::getId))
                            .map(AttributeValueRef::from)
                            .toList();
                    return new AttributeAxisDto(
                            pa.getAttribute().getCode(),
                            pa.getAttribute().getName(),
                            pa.getAttribute().getNameAr(),
                            values);
                })
                .toList();

        List<VariantDto> variants = graph.variants().stream()
                .map(v -> {
                    List<VariantOptionDto> opts = graph.variantOptions().getOrDefault(v.getId(), List.of()).stream()
                            .map(VariantOptionDto::from)
                            .toList();
                    return new VariantDto(
                            v.getId(),
                            v.getSku(),
                            v.getTitle(),
                            v.getOptionSignature(),
                            v.getPriceAmount(),
                            v.getCompareAtAmount(),
                            v.getCurrency(),
                            v.getWeightGrams(),
                            opts);
                })
                .toList();

        return new ProductDetailResponse(
                p.getId(),
                p.getSlug(),
                p.getTitle(),
                p.getTitleAr(),
                p.getDescription(),
                p.getSpecs(),
                new TaxCategoryRef(p.getTaxCategory().getCode(), p.getTaxCategory().getName()),
                p.getPublishedAt(),
                graph.categories().stream().map(CategoryRef::from).toList(),
                attributes,
                variants,
                graph.media().stream().map(MediaDto::from).toList());
    }
}
