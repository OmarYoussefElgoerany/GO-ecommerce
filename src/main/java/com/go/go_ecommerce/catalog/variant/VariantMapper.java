package com.go.go_ecommerce.catalog.variant;

import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.variant.dto.VariantOptionResponse;
import com.go.go_ecommerce.catalog.variant.dto.VariantResponse;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface VariantMapper {

    @Mapping(target = "attributeId", source = "attribute.id")
    @Mapping(target = "attributeCode", source = "attribute.code")
    @Mapping(target = "attributeName", source = "attribute.name")
    @Mapping(target = "attributeValueId", source = "attributeValue.id")
    @Mapping(target = "valueCode", source = "attributeValue.code")
    @Mapping(target = "label", source = "attributeValue.label")
    @Mapping(target = "labelAr", source = "attributeValue.labelAr")
    VariantOptionResponse toOptionResponse(VariantAttributeValue vav);

    List<VariantOptionResponse> toOptionResponses(List<VariantAttributeValue> vavs);

    @Mapping(target = "productId", source = "variant.product.id")
    @Mapping(target = "options", source = "options")
    VariantResponse toResponse(ProductVariant variant, List<VariantAttributeValue> options);
}
