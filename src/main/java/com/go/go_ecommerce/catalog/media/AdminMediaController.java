package com.go.go_ecommerce.catalog.media;

import com.go.go_ecommerce.catalog.media.dto.MediaRequest;
import com.go.go_ecommerce.catalog.media.dto.MediaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/api/v1/admin/products/{productId}/media")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Catalog Media", description = "Manage product and variant media links (ADMIN role required)")
public class AdminMediaController {

    private final MediaService mediaService;

    @GetMapping
    @Operation(summary = "List media links of a product ordered by position")
    public List<MediaResponse> listMedia(@PathVariable Long productId) {
        return mediaService.listMedia(productId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a media link to a product or one of its variants")
    public MediaResponse addMedia(@PathVariable Long productId, @Valid @RequestBody MediaRequest request) {
        return mediaService.addMedia(productId, request);
    }

    @PutMapping("/{mediaId}")
    @Operation(summary = "Update a product media link")
    public MediaResponse updateMedia(
            @PathVariable Long productId,
            @PathVariable Long mediaId,
            @Valid @RequestBody MediaRequest request) {
        return mediaService.updateMedia(productId, mediaId, request);
    }

    @DeleteMapping("/{mediaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a product media link")
    public void deleteMedia(@PathVariable Long productId, @PathVariable Long mediaId) {
        mediaService.deleteMedia(productId, mediaId);
    }
}
