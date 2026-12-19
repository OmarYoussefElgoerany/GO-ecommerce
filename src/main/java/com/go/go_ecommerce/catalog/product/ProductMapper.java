package com.go.go_ecommerce.catalog.product;

import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.media.MediaMapper;
import com.go.go_ecommerce.catalog.product.ProductDetailLoader.LoadedProductGraph;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminDetailResponse;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminSummaryResponse;
import com.go.go_ecommerce.catalog.product.dto.ProductAxisResponse;
import com.go.go_ecommerce.catalog.variant.VariantMapper;
import com.go.go_ecommerce.catalog.variant.dto.VariantResponse;
import com.go.go_ecommerce.pricing.entity.TaxCategory;
import java.util.List;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MediaMapper.class},
        unmappedTargetPolicy = ReportingPolicy.ERROR)
interface ProductMapper {

    VariantMapper VARIANT_MAPPER = Mappers.getMapper(VariantMapper.class);

    ProductAdminSummaryResponse toSummaryResponse(Product product);

    @Mapping(target = "attributeId", source = "attribute.id")
    @Mapping(target = "code", source = "attribute.code")
    @Mapping(target = "name", source = "attribute.name")
    @Mapping(target = "nameAr", source = "attribute.nameAr")
    ProductAxisResponse toAxisResponse(ProductAttribute pa);

    List<ProductAxisResponse> toAxisResponses(List<ProductAttribute> attributes);

    ProductAdminDetailResponse.TaxCategoryDto toTaxCategoryDto(TaxCategory taxCategory);

    @Mapping(target = "id", source = "category.id")
    @Mapping(target = "slug", source = "category.slug")
    @Mapping(target = "name", source = "category.name")
    @Mapping(target = "active", source = "category.active")
    ProductAdminDetailResponse.CategoryAssignmentDto toCategoryAssignmentDto(ProductCategory pc);

    List<ProductAdminDetailResponse.CategoryAssignmentDto> toCategoryAssignmentDtos(List<ProductCategory> categories);

    @Mapping(target = "id", source = "product.id")
    @Mapping(target = "slug", source = "product.slug")
    @Mapping(target = "title", source = "product.title")
    @Mapping(target = "titleAr", source = "product.titleAr")
    @Mapping(target = "description", source = "product.description")
    @Mapping(target = "status", source = "product.status")
    @Mapping(target = "specs", source = "product.specs")
    @Mapping(target = "taxCategory", source = "product.taxCategory")
    @Mapping(target = "publishedAt", source = "product.publishedAt")
    @Mapping(target = "createdAt", source = "product.createdAt")
    @Mapping(target = "updatedAt", source = "product.updatedAt")
    @Mapping(target = "variants", expression = "java(mapVariants(graph))")
    ProductAdminDetailResponse toDetailResponse(LoadedProductGraph graph);

    default List<VariantResponse> mapVariants(LoadedProductGraph graph) {
        return graph.variants().stream()
                .map(v -> VARIANT_MAPPER.toResponse(v, graph.variantOptions().get(v.getId())))
                .toList();
    }
}
