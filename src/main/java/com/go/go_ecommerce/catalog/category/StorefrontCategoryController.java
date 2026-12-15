package com.go.go_ecommerce.catalog.category;

import com.go.go_ecommerce.catalog.category.dto.PublicCategoryDetailResponse;
import com.go.go_ecommerce.catalog.category.dto.PublicCategoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@SecurityRequirements
@Tag(name = "Storefront - Categories", description = "Public category browsing")
public class StorefrontCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "List visible categories as a flat tree (parentId), ordered by position")
    public List<PublicCategoryResponse> listCategories() {
        return categoryService.listVisibleCategories();
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get a visible category by slug with its active children")
    public PublicCategoryDetailResponse getCategory(@PathVariable String slug) {
        return categoryService.getVisibleCategory(slug);
    }
}
