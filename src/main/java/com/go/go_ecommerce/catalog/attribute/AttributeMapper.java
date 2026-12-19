package com.go.go_ecommerce.catalog.attribute;

import com.go.go_ecommerce.catalog.attribute.dto.AttributeResponse;
import com.go.go_ecommerce.catalog.attribute.dto.AttributeValueResponse;
import com.go.go_ecommerce.catalog.entity.Attribute;
import com.go.go_ecommerce.catalog.entity.AttributeValue;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
interface AttributeMapper {

    AttributeResponse toResponse(Attribute attribute);

    @Mapping(target = "attributeId", source = "attribute.id")
    AttributeValueResponse toValueResponse(AttributeValue value);

    List<AttributeValueResponse> toValueResponses(List<AttributeValue> values);
}
