package com.go.go_ecommerce.catalog.attribute;

import com.go.go_ecommerce.catalog.attribute.dto.AttributeResponse;
import com.go.go_ecommerce.catalog.attribute.dto.AttributeValueResponse;
import com.go.go_ecommerce.catalog.attribute.dto.CreateAttributeRequest;
import com.go.go_ecommerce.catalog.attribute.dto.CreateAttributeValueRequest;
import com.go.go_ecommerce.catalog.attribute.dto.UpdateAttributeRequest;
import com.go.go_ecommerce.catalog.attribute.dto.UpdateAttributeValueRequest;
import com.go.go_ecommerce.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/attributes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Catalog Attributes", description = "Manage variant axes and their values (ADMIN role required)")
public class AdminAttributeController {

    private final AttributeService attributeService;

    @GetMapping
    @Operation(summary = "List attributes (paginated)")
    public PageResponse<AttributeResponse> listAttributes(
            @ParameterObject @PageableDefault(size = 50, sort = {"position", "id"}) Pageable pageable) {
        return attributeService.listAttributes(pageable);
    }

    @GetMapping("/{attributeId}")
    @Operation(summary = "Get an attribute by ID")
    public AttributeResponse getAttribute(@PathVariable Long attributeId) {
        return attributeService.getAttribute(attributeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an attribute (e.g. color, size)")
    public AttributeResponse createAttribute(@Valid @RequestBody CreateAttributeRequest request) {
        return attributeService.createAttribute(request);
    }

    @PutMapping("/{attributeId}")
    @Operation(summary = "Update an attribute's name and position (code is immutable)")
    public AttributeResponse updateAttribute(
            @PathVariable Long attributeId, @Valid @RequestBody UpdateAttributeRequest request) {
        return attributeService.updateAttribute(attributeId, request);
    }

    @DeleteMapping("/{attributeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an unused attribute")
    public void deleteAttribute(@PathVariable Long attributeId) {
        attributeService.deleteAttribute(attributeId);
    }

    @GetMapping("/{attributeId}/values")
    @Operation(summary = "List values of an attribute")
    public List<AttributeValueResponse> listValues(@PathVariable Long attributeId) {
        return attributeService.listValues(attributeId);
    }

    @PostMapping("/{attributeId}/values")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a value for an attribute")
    public AttributeValueResponse createValue(
            @PathVariable Long attributeId, @Valid @RequestBody CreateAttributeValueRequest request) {
        return attributeService.createValue(attributeId, request);
    }

    @PutMapping("/{attributeId}/values/{valueId}")
    @Operation(summary = "Update an attribute value's label and position (code is immutable)")
    public AttributeValueResponse updateValue(
            @PathVariable Long attributeId,
            @PathVariable Long valueId,
            @Valid @RequestBody UpdateAttributeValueRequest request) {
        return attributeService.updateValue(attributeId, valueId, request);
    }

    @DeleteMapping("/{attributeId}/values/{valueId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an attribute value not used by any variant")
    public void deleteValue(@PathVariable Long attributeId, @PathVariable Long valueId) {
        attributeService.deleteValue(attributeId, valueId);
    }
}
