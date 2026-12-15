package com.go.go_ecommerce.catalog.product;

import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.product.dto.AttachProductAxisRequest;
import com.go.go_ecommerce.catalog.product.dto.CreateProductRequest;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminDetailResponse;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminDetailResponse.CategoryAssignmentDto;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminSummaryResponse;
import com.go.go_ecommerce.catalog.product.dto.ProductAxisResponse;
import com.go.go_ecommerce.catalog.product.dto.ProductCategoryLinkRequest;
import com.go.go_ecommerce.catalog.product.dto.UpdateProductAxisRequest;
import com.go.go_ecommerce.catalog.product.dto.UpdateProductRequest;
import com.go.go_ecommerce.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Catalog Products", description = "Manage products, categories and axes (ADMIN role required)")
public class AdminProductController {

    private final ProductAdminService productAdminService;
    private final ProductAxisService productAxisService;

    @GetMapping
    @Operation(summary = "List products with optional status, categoryId and title search filters")
    public PageResponse<ProductAdminSummaryResponse> listProducts(
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
                    Pageable pageable) {
        return productAdminService.listProducts(status, categoryId, q, pageable);
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get full admin product detail (including drafts and inactive variants)")
    public ProductAdminDetailResponse getProduct(@PathVariable Long productId) {
        return productAdminService.getProduct(productId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a product (starts as DRAFT)")
    public ProductAdminDetailResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productAdminService.createProduct(request);
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Update product metadata")
    public ProductAdminDetailResponse updateProduct(
            @PathVariable Long productId, @Valid @RequestBody UpdateProductRequest request) {
        return productAdminService.updateProduct(productId, request);
    }

    @PostMapping("/{productId}/publish")
    @Operation(summary = "Publish a product (requires at least one active variant)")
    public ProductAdminDetailResponse publishProduct(@PathVariable Long productId) {
        return productAdminService.publishProduct(productId);
    }

    @PostMapping("/{productId}/archive")
    @Operation(summary = "Archive a product")
    public ProductAdminDetailResponse archiveProduct(@PathVariable Long productId) {
        return productAdminService.archiveProduct(productId);
    }

    @PutMapping("/{productId}/categories")
    @Operation(summary = "Replace the product's category assignments")
    public List<CategoryAssignmentDto> replaceCategories(
            @PathVariable Long productId, @Valid @RequestBody List<@Valid ProductCategoryLinkRequest> links) {
        return productAdminService.replaceCategories(productId, links);
    }

    @GetMapping("/{productId}/attributes")
    @Operation(summary = "List attribute axes declared on a product")
    public List<ProductAxisResponse> listAxes(@PathVariable Long productId) {
        return productAxisService.listAxes(productId);
    }

    @PostMapping("/{productId}/attributes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Attach an attribute axis to a product")
    public ProductAxisResponse attachAxis(
            @PathVariable Long productId, @Valid @RequestBody AttachProductAxisRequest request) {
        return productAxisService.attachAxis(productId, request);
    }

    @PatchMapping("/{productId}/attributes/{attributeId}")
    @Operation(summary = "Reorder a product's attribute axis")
    public ProductAxisResponse updateAxisPosition(
            @PathVariable Long productId,
            @PathVariable Long attributeId,
            @Valid @RequestBody UpdateProductAxisRequest request) {
        return productAxisService.updateAxisPosition(productId, attributeId, request);
    }

    @DeleteMapping("/{productId}/attributes/{attributeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Detach an unused attribute axis from a product")
    public void detachAxis(@PathVariable Long productId, @PathVariable Long attributeId) {
        productAxisService.detachAxis(productId, attributeId);
    }
}
