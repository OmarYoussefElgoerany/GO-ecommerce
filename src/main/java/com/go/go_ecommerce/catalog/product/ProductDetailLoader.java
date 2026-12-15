package com.go.go_ecommerce.catalog.product;

import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductMedia;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.repository.ProductAttributeRepository;
import com.go.go_ecommerce.catalog.repository.ProductCategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductMediaRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.catalog.repository.VariantAttributeValueRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Loads a product's categories, declared attribute axes, variants, variant attribute values, and media
 * using a constant number of flat queries (at most 5 queries after the product itself is loaded), avoiding
 * Hibernate {@code MultipleBagFetchException} and N+1 queries.
 */
@Component
@RequiredArgsConstructor
public class ProductDetailLoader {

    private final ProductCategoryRepository productCategoryRepository;
    private final ProductAttributeRepository productAttributeRepository;
    private final ProductVariantRepository productVariantRepository;
    private final VariantAttributeValueRepository variantAttributeValueRepository;
    private final ProductMediaRepository productMediaRepository;

    public LoadedProductGraph load(Product product, boolean includeInactive) {
        Long productId = product.getId();

        List<ProductCategory> categories = includeInactive
                ? productCategoryRepository.findAllWithCategoryByProductId(productId)
                : productCategoryRepository.findAllActiveWithCategoryByProductId(productId);

        List<ProductAttribute> attributes = productAttributeRepository.findAllWithAttributeByProductId(productId);

        List<ProductVariant> variants = includeInactive
                ? productVariantRepository.findAllByProductIdOrderByIdAsc(productId)
                : productVariantRepository.findAllByProductIdAndActiveTrueOrderByIdAsc(productId);

        Map<Long, List<VariantAttributeValue>> variantOptions;
        if (variants.isEmpty()) {
            variantOptions = Map.of();
        } else {
            List<Long> variantIds = variants.stream().map(ProductVariant::getId).toList();
            variantOptions = variantAttributeValueRepository.findAllWithValuesByVariantIdIn(variantIds).stream()
                    .collect(Collectors.groupingBy(vav -> vav.getVariant().getId()));
        }

        List<ProductMedia> media = productMediaRepository.findAllByProductIdOrderByPositionAscIdAsc(productId);
        if (!includeInactive) {
            media = media.stream()
                    .filter(m -> m.getVariant() == null || m.getVariant().isActive())
                    .toList();
        }

        return new LoadedProductGraph(product, categories, attributes, variants, variantOptions, media);
    }

    public record LoadedProductGraph(
            Product product,
            List<ProductCategory> categories,
            List<ProductAttribute> attributes,
            List<ProductVariant> variants,
            Map<Long, List<VariantAttributeValue>> variantOptions,
            List<ProductMedia> media) {}
}
