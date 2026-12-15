package com.go.go_ecommerce.catalog.product.dto;

import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.media.dto.MediaResponse;
import com.go.go_ecommerce.catalog.product.ProductDetailLoader.LoadedProductGraph;
import com.go.go_ecommerce.catalog.variant.dto.VariantResponse;
import com.go.go_ecommerce.pricing.entity.TaxCategory;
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

    public record TaxCategoryDto(Long id, String code, String name) {
        public static TaxCategoryDto from(TaxCategory tc) {
            return new TaxCategoryDto(tc.getId(), tc.getCode(), tc.getName());
        }
    }

    public record CategoryAssignmentDto(Long id, String slug, String name, int position, boolean active) {
        public static CategoryAssignmentDto from(ProductCategory pc) {
            return new CategoryAssignmentDto(
                    pc.getCategory().getId(),
                    pc.getCategory().getSlug(),
                    pc.getCategory().getName(),
                    pc.getPosition(),
                    pc.getCategory().isActive());
        }
    }

    public static ProductAdminDetailResponse from(LoadedProductGraph graph) {
        Product p = graph.product();
        List<CategoryAssignmentDto> categories = graph.categories().stream()
                .map(CategoryAssignmentDto::from)
                .toList();
        List<ProductAxisResponse> attributes = graph.attributes().stream()
                .map(ProductAxisResponse::from)
                .toList();
        List<VariantResponse> variants = graph.variants().stream()
                .map(v -> VariantResponse.from(v, graph.variantOptions().get(v.getId())))
                .toList();
        List<MediaResponse> media = graph.media().stream()
                .map(MediaResponse::from)
                .toList();
        return new ProductAdminDetailResponse(
                p.getId(),
                p.getSlug(),
                p.getTitle(),
                p.getTitleAr(),
                p.getDescription(),
                p.getStatus(),
                p.getSpecs(),
                TaxCategoryDto.from(p.getTaxCategory()),
                p.getPublishedAt(),
                p.getCreatedAt(),
                p.getUpdatedAt(),
                categories,
                attributes,
                variants,
                media);
    }
}
