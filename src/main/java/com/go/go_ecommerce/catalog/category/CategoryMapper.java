package com.go.go_ecommerce.catalog.category;

import com.go.go_ecommerce.catalog.category.dto.CategoryResponse;
import com.go.go_ecommerce.catalog.category.dto.PublicCategoryDetailResponse;
import com.go.go_ecommerce.catalog.category.dto.PublicCategoryResponse;
import com.go.go_ecommerce.catalog.entity.Category;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
interface CategoryMapper {

    @Mapping(target = "parentId", source = "parent.id")
    CategoryResponse toResponse(Category category);

    @Mapping(target = "parentId", source = "parent.id")
    PublicCategoryResponse toPublicResponse(Category category);

    List<PublicCategoryResponse> toPublicResponses(List<Category> categories);

    default PublicCategoryDetailResponse toPublicDetailResponse(Category category, List<Category> children) {
        return new PublicCategoryDetailResponse(toPublicResponse(category), toPublicResponses(children));
    }
}
