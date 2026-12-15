package com.go.go_ecommerce.catalog.media;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductMedia;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.media.dto.MediaRequest;
import com.go.go_ecommerce.catalog.media.dto.MediaResponse;
import com.go.go_ecommerce.catalog.repository.ProductMediaRepository;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MediaService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductMediaRepository productMediaRepository;

    @Transactional(readOnly = true)
    public List<MediaResponse> listMedia(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", productId);
        }
        return productMediaRepository.findAllByProductIdOrderByPositionAscIdAsc(productId).stream()
                .map(MediaResponse::from)
                .toList();
    }

    @Transactional
    public MediaResponse addMedia(Long productId, MediaRequest request) {
        Product product = productRepository
                .findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        ProductVariant variant = resolveVariantIfPresent(productId, request.variantId());

        ProductMedia media = new ProductMedia(
                product,
                variant,
                request.url().trim(),
                CatalogConstraints.trimToNull(request.altText()),
                request.position());
        return MediaResponse.from(productMediaRepository.saveAndFlush(media));
    }

    @Transactional
    public MediaResponse updateMedia(Long productId, Long mediaId, MediaRequest request) {
        ProductMedia media = productMediaRepository
                .findByIdAndProductId(mediaId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product media", mediaId));
        ProductVariant variant = resolveVariantIfPresent(productId, request.variantId());

        media.setVariant(variant);
        media.setUrl(request.url().trim());
        media.setAltText(CatalogConstraints.trimToNull(request.altText()));
        media.setPosition(request.position() != null ? request.position() : 0);
        return MediaResponse.from(productMediaRepository.saveAndFlush(media));
    }

    @Transactional
    public void deleteMedia(Long productId, Long mediaId) {
        ProductMedia media = productMediaRepository
                .findByIdAndProductId(mediaId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product media", mediaId));
        productMediaRepository.delete(media);
        productMediaRepository.flush();
    }

    private ProductVariant resolveVariantIfPresent(Long productId, Long variantId) {
        if (variantId == null) {
            return null;
        }
        return productVariantRepository
                .findByIdAndProductId(variantId, productId)
                .orElseThrow(() -> new BusinessRuleException(
                        "Variant " + variantId + " does not belong to product " + productId));
    }
}
