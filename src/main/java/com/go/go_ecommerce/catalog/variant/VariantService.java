package com.go.go_ecommerce.catalog.variant;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.catalog.repository.VariantAttributeValueRepository;
import com.go.go_ecommerce.catalog.variant.dto.VariantRequest;
import com.go.go_ecommerce.catalog.variant.dto.VariantResponse;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VariantService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final VariantAttributeValueRepository variantAttributeValueRepository;
    private final VariantMapper variantMapper;

    @Transactional(readOnly = true)
    public List<VariantResponse> listVariants(Long productId) {
        ensureProductExists(productId);
        List<ProductVariant> variants = productVariantRepository.findAllByProductIdOrderByIdAsc(productId);
        if (variants.isEmpty()) {
            return List.of();
        }
        List<Long> ids = variants.stream().map(ProductVariant::getId).toList();
        Map<Long, List<VariantAttributeValue>> optionsByVariant =
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(ids).stream()
                        .collect(Collectors.groupingBy(vav -> vav.getVariant().getId()));
        return variants.stream()
                .map(v -> variantMapper.toResponse(v, optionsByVariant.get(v.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public VariantResponse getVariant(Long productId, Long variantId) {
        ProductVariant variant = findVariant(productId, variantId);
        List<VariantAttributeValue> options =
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(List.of(variantId));
        return variantMapper.toResponse(variant, options);
    }

    @Transactional
    public VariantResponse createVariant(Long productId, VariantRequest request) {
        Product product = productRepository
                .findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        String sku = request.sku().trim();
        if (productVariantRepository.existsBySku(sku)) {
            throw new ConflictException("SKU already exists: " + sku);
        }
        String barcode = CatalogConstraints.trimToNull(request.barcode());
        if (barcode != null && productVariantRepository.existsByBarcode(barcode)) {
            throw new ConflictException("Barcode already exists: " + barcode);
        }

        ProductVariant variant = ProductVariant.builder()
                .product(product)
                .sku(sku)
                .barcode(barcode)
                .title(request.title().trim())
                .priceAmount(request.priceAmount())
                .compareAtAmount(request.compareAtAmount())
                .currency(request.resolvedCurrency())
                .weightGrams(request.weightGrams())
                .active(request.isActive())
                .build();
        variant = productVariantRepository.saveAndFlush(variant);
        return variantMapper.toResponse(variant, List.of());
    }

    @Transactional
    public VariantResponse updateVariant(Long productId, Long variantId, VariantRequest request) {
        ProductVariant variant = findVariant(productId, variantId);
        String sku = request.sku().trim();
        if (productVariantRepository.existsBySkuAndIdNot(sku, variantId)) {
            throw new ConflictException("SKU already exists: " + sku);
        }
        String barcode = CatalogConstraints.trimToNull(request.barcode());
        if (barcode != null && productVariantRepository.existsByBarcodeAndIdNot(barcode, variantId)) {
            throw new ConflictException("Barcode already exists: " + barcode);
        }

        variant.setSku(sku);
        variant.setBarcode(barcode);
        variant.setTitle(request.title().trim());
        variant.setPriceAmount(request.priceAmount());
        variant.setCompareAtAmount(request.compareAtAmount());
        variant.setCurrency(request.resolvedCurrency());
        variant.setWeightGrams(request.weightGrams());
        if (request.active() != null) {
            variant.setActive(request.active());
        }
        variant = productVariantRepository.saveAndFlush(variant);
        List<VariantAttributeValue> options =
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(List.of(variantId));
        return variantMapper.toResponse(variant, options);
    }

    @Transactional
    public VariantResponse updateStatus(Long productId, Long variantId, boolean active) {
        ProductVariant variant = findVariant(productId, variantId);
        variant.setActive(active);
        variant = productVariantRepository.saveAndFlush(variant);
        List<VariantAttributeValue> options =
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(List.of(variantId));
        return variantMapper.toResponse(variant, options);
    }

    @Transactional
    public void deleteVariant(Long productId, Long variantId) {
        ProductVariant variant = findVariant(productId, variantId);
        productVariantRepository.delete(variant);
        productVariantRepository.flush();
    }

    private void ensureProductExists(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", productId);
        }
    }

    private ProductVariant findVariant(Long productId, Long variantId) {
        return productVariantRepository
                .findByIdAndProductId(variantId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant", variantId));
    }
}
