package com.go.go_ecommerce.catalog.storefront;

import com.go.go_ecommerce.catalog.storefront.dto.ProductDetailResponse;
import com.go.go_ecommerce.catalog.storefront.dto.ProductSummaryResponse;
import com.go.go_ecommerce.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@SecurityRequirements
@Tag(name = "Storefront - Products", description = "Public product catalog browsing and product details")
public class StorefrontProductController {

    private final StorefrontQueryService storefrontQueryService;

    @GetMapping
    @Operation(summary = "Browse active products with category, price, attribute, search and sort options")
    public PageResponse<ProductSummaryResponse> listProducts(
            @Valid @ParameterObject @ModelAttribute ProductSearchCriteria criteria) {
        return storefrontQueryService.listProducts(criteria);
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get active product detail including variants, attributes and media")
    public ProductDetailResponse getProduct(@PathVariable String slug) {
        return storefrontQueryService.getProductBySlug(slug);
    }
}
