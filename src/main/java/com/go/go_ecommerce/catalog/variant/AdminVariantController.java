package com.go.go_ecommerce.catalog.variant;

import com.go.go_ecommerce.catalog.variant.dto.VariantAttributeSelectionRequest;
import com.go.go_ecommerce.catalog.variant.dto.VariantOptionResponse;
import com.go.go_ecommerce.catalog.variant.dto.VariantRequest;
import com.go.go_ecommerce.catalog.variant.dto.VariantResponse;
import com.go.go_ecommerce.catalog.variant.dto.VariantStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/products/{productId}/variants")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(
        name = "Admin - Catalog Variants",
        description = "Manage product SKUs, pricing, status and option values (ADMIN role required)")
public class AdminVariantController {

    private final VariantService variantService;
    private final VariantOptionService variantOptionService;

    @GetMapping
    @Operation(summary = "List all variants of a product")
    public List<VariantResponse> listVariants(@PathVariable Long productId) {
        return variantService.listVariants(productId);
    }

    @GetMapping("/{variantId}")
    @Operation(summary = "Get a variant by ID")
    public VariantResponse getVariant(@PathVariable Long productId, @PathVariable Long variantId) {
        return variantService.getVariant(productId, variantId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a variant for a product")
    public VariantResponse createVariant(
            @PathVariable Long productId, @Valid @RequestBody VariantRequest request) {
        return variantService.createVariant(productId, request);
    }

    @PutMapping("/{variantId}")
    @Operation(summary = "Update a variant")
    public VariantResponse updateVariant(
            @PathVariable Long productId,
            @PathVariable Long variantId,
            @Valid @RequestBody VariantRequest request) {
        return variantService.updateVariant(productId, variantId, request);
    }

    @PatchMapping("/{variantId}/status")
    @Operation(summary = "Activate or deactivate a variant")
    public VariantResponse updateStatus(
            @PathVariable Long productId,
            @PathVariable Long variantId,
            @Valid @RequestBody VariantStatusRequest request) {
        return variantService.updateStatus(productId, variantId, request.active());
    }

    @DeleteMapping("/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an unreferenced variant")
    public void deleteVariant(@PathVariable Long productId, @PathVariable Long variantId) {
        variantService.deleteVariant(productId, variantId);
    }

    @GetMapping("/{variantId}/attributes")
    @Operation(summary = "List attribute values assigned to a variant")
    public List<VariantOptionResponse> listOptions(
            @PathVariable Long productId, @PathVariable Long variantId) {
        return variantOptionService.listOptions(productId, variantId);
    }

    @PutMapping("/{variantId}/attributes")
    @Operation(summary = "Replace all attribute values assigned to a variant")
    public VariantResponse replaceOptions(
            @PathVariable Long productId,
            @PathVariable Long variantId,
            @Valid @RequestBody List<@Valid VariantAttributeSelectionRequest> selections) {
        return variantOptionService.replaceOptions(productId, variantId, selections);
    }

    @DeleteMapping("/{variantId}/attributes/{attributeId}")
    @Operation(summary = "Remove a single attribute value from a variant")
    public VariantResponse removeOption(
            @PathVariable Long productId,
            @PathVariable Long variantId,
            @PathVariable Long attributeId) {
        return variantOptionService.removeOption(productId, variantId, attributeId);
    }
}
