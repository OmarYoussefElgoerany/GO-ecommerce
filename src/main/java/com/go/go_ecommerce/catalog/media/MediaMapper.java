package com.go.go_ecommerce.catalog.media;

import com.go.go_ecommerce.catalog.entity.ProductMedia;
import com.go.go_ecommerce.catalog.media.dto.MediaResponse;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MediaMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "variantId", source = "variant.id")
    MediaResponse toResponse(ProductMedia media);

    List<MediaResponse> toResponses(List<ProductMedia> media);
}
