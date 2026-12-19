package com.go.go_ecommerce.catalog.storefront;

import com.go.go_ecommerce.catalog.entity.AttributeValue;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductMedia;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.product.ProductDetailLoader.LoadedProductGraph;
import com.go.go_ecommerce.catalog.repository.ProductSearchRepository.ProductListingRow;
import com.go.go_ecommerce.catalog.repository.ProductSearchRepository.ThumbnailRow;
import com.go.go_ecommerce.catalog.storefront.dto.ProductDetailResponse;
import com.go.go_ecommerce.catalog.storefront.dto.ProductSummaryResponse;
import com.go.go_ecommerce.pricing.entity.TaxCategory;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
interface StorefrontMapper {

    @Mapping(target = "slug", source = "category.slug")
    @Mapping(target = "name", source = "category.name")
    ProductSummaryResponse.CategoryRef toSummaryCategoryRef(ProductCategory pc);

    List<ProductSummaryResponse.CategoryRef> toSummaryCategoryRefs(List<ProductCategory> categories);

    @Mapping(target = "thumbnailUrl", source = "thumbnail.url")
    @Mapping(target = "thumbnailAlt", source = "thumbnail.altText")
    @Mapping(target = "categories", source = "categories")
    ProductSummaryResponse toSummaryResponse(
            ProductListingRow row, ThumbnailRow thumbnail, List<ProductCategory> categories);

    ProductDetailResponse.TaxCategoryRef toTaxCategoryRef(TaxCategory taxCategory);

    @Mapping(target = "id", source = "category.id")
    @Mapping(target = "slug", source = "category.slug")
    @Mapping(target = "name", source = "category.name")
    @Mapping(target = "nameAr", source = "category.nameAr")
    ProductDetailResponse.CategoryRef toDetailCategoryRef(ProductCategory pc);

    List<ProductDetailResponse.CategoryRef> toDetailCategoryRefs(List<ProductCategory> categories);

    ProductDetailResponse.AttributeValueRef toAttributeValueRef(AttributeValue value);

    @Mapping(target = "attributeCode", source = "attribute.code")
    @Mapping(target = "valueCode", source = "attributeValue.code")
    @Mapping(target = "label", source = "attributeValue.label")
    @Mapping(target = "labelAr", source = "attributeValue.labelAr")
    ProductDetailResponse.VariantOptionDto toVariantOptionDto(VariantAttributeValue vav);

    List<ProductDetailResponse.VariantOptionDto> toVariantOptionDtos(List<VariantAttributeValue> vavs);

    ProductDetailResponse.VariantDto toVariantDto(ProductVariant variant, List<VariantAttributeValue> options);

    @Mapping(target = "variantId", source = "variant.id")
    ProductDetailResponse.MediaDto toMediaDto(ProductMedia media);

    List<ProductDetailResponse.MediaDto> toMediaDtos(List<ProductMedia> media);

    @Mapping(target = "id", source = "product.id")
    @Mapping(target = "slug", source = "product.slug")
    @Mapping(target = "title", source = "product.title")
    @Mapping(target = "titleAr", source = "product.titleAr")
    @Mapping(target = "description", source = "product.description")
    @Mapping(target = "specs", source = "product.specs")
    @Mapping(target = "taxCategory", source = "product.taxCategory")
    @Mapping(target = "publishedAt", source = "product.publishedAt")
    @Mapping(target = "attributes", expression = "java(mapAttributes(graph))")
    @Mapping(target = "variants", expression = "java(mapVariants(graph))")
    ProductDetailResponse toDetailResponse(LoadedProductGraph graph);

    default List<ProductDetailResponse.AttributeAxisDto> mapAttributes(LoadedProductGraph graph) {
        Map<Long, Map<Long, AttributeValue>> usedValuesByAttribute = new LinkedHashMap<>();
        for (List<VariantAttributeValue> vavs : graph.variantOptions().values()) {
            for (VariantAttributeValue vav : vavs) {
                usedValuesByAttribute
                        .computeIfAbsent(vav.getAttribute().getId(), k -> new LinkedHashMap<>())
                        .putIfAbsent(vav.getAttributeValue().getId(), vav.getAttributeValue());
            }
        }

        return graph.attributes().stream()
                .map(pa -> {
                    Map<Long, AttributeValue> valueMap =
                            usedValuesByAttribute.getOrDefault(pa.getAttribute().getId(), Map.of());
                    List<ProductDetailResponse.AttributeValueRef> values = valueMap.values().stream()
                            .sorted(Comparator.comparing(AttributeValue::getPosition)
                                    .thenComparing(AttributeValue::getId))
                            .map(this::toAttributeValueRef)
                            .toList();
                    return new ProductDetailResponse.AttributeAxisDto(
                            pa.getAttribute().getCode(),
                            pa.getAttribute().getName(),
                            pa.getAttribute().getNameAr(),
                            values);
                })
                .toList();
    }

    default List<ProductDetailResponse.VariantDto> mapVariants(LoadedProductGraph graph) {
        return graph.variants().stream()
                .map(v -> toVariantDto(v, graph.variantOptions().getOrDefault(v.getId(), List.of())))
                .toList();
    }
}
