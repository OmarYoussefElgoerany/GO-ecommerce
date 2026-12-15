package com.go.go_ecommerce.catalog.storefront;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.catalog.entity.Category;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.product.ProductDetailLoader;
import com.go.go_ecommerce.catalog.product.ProductDetailLoader.LoadedProductGraph;
import com.go.go_ecommerce.catalog.repository.CategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductCategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.ProductSearchRepository;
import com.go.go_ecommerce.catalog.repository.ProductSearchRepository.ProductListingRow;
import com.go.go_ecommerce.catalog.repository.ProductSearchRepository.SearchResult;
import com.go.go_ecommerce.catalog.repository.ProductSearchRepository.ThumbnailRow;
import com.go.go_ecommerce.catalog.storefront.dto.ProductDetailResponse;
import com.go.go_ecommerce.catalog.storefront.dto.ProductSummaryResponse;
import com.go.go_ecommerce.catalog.storefront.dto.ProductSummaryResponse.CategoryRef;
import com.go.go_ecommerce.shared.dto.PageResponse;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StorefrontQueryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final ProductSearchRepository productSearchRepository;
    private final ProductDetailLoader productDetailLoader;

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> listProducts(ProductSearchCriteria criteria) {
        int page = criteria.resolvedPage();
        int size = criteria.resolvedSize();
        ProductSort sort = criteria.resolvedSort();

        List<Long> categoryIds = null;
        String categoryParam = CatalogConstraints.trimToNull(criteria.category());
        if (categoryParam != null) {
            categoryIds = resolveVisibleCategorySubtree(categoryParam);
            if (categoryIds.isEmpty()) {
                return new PageResponse<>(List.of(), page, size, 0L, 0, true);
            }
        }

        SearchResult searchResult = productSearchRepository.search(
                categoryIds,
                criteria.minPrice(),
                criteria.maxPrice(),
                criteria.parsedAttributes(),
                criteria.q(),
                sort,
                page,
                size);

        long totalElements = searchResult.totalElements();
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        boolean last = totalPages == 0 || page >= totalPages - 1;

        if (searchResult.rows().isEmpty()) {
            return new PageResponse<>(List.of(), page, size, totalElements, totalPages, last);
        }

        List<Long> productIds = searchResult.rows().stream().map(ProductListingRow::id).toList();
        Map<Long, ThumbnailRow> thumbnails = productSearchRepository.findThumbnailsByProductIds(productIds);
        Map<Long, List<ProductCategory>> categoriesByProduct =
                productCategoryRepository.findAllActiveWithCategoryByProductIdIn(productIds).stream()
                        .collect(Collectors.groupingBy(pc -> pc.getProduct().getId()));

        List<ProductSummaryResponse> items = searchResult.rows().stream()
                .map(row -> {
                    ThumbnailRow thumb = thumbnails.get(row.id());
                    List<CategoryRef> cats = categoriesByProduct.getOrDefault(row.id(), List.of()).stream()
                            .map(pc -> new CategoryRef(
                                    pc.getCategory().getSlug(),
                                    pc.getCategory().getName()))
                            .toList();
                    return new ProductSummaryResponse(
                            row.id(),
                            row.slug(),
                            row.title(),
                            row.titleAr(),
                            thumb != null ? thumb.url() : null,
                            thumb != null ? thumb.altText() : null,
                            row.minPriceAmount(),
                            row.maxPriceAmount(),
                            row.compareAtAmount(),
                            row.currency(),
                            cats,
                            row.publishedAt());
                })
                .toList();

        return new PageResponse<>(items, page, size, totalElements, totalPages, last);
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getProductBySlug(String slug) {
        Product product = productRepository
                .findPublishedBySlug(slug, ProductStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Product", slug));
        LoadedProductGraph graph = productDetailLoader.load(product, false);
        if (graph.variants().isEmpty()) {
            throw new ResourceNotFoundException("Product", slug);
        }
        return ProductDetailResponse.from(graph);
    }

    private List<Long> resolveVisibleCategorySubtree(String categoryParam) {
        Optional<Category> category = categoryRepository.findBySlug(categoryParam);
        if (category.isEmpty() && categoryParam.chars().allMatch(Character::isDigit)) {
            try {
                category = categoryRepository.findById(Long.parseLong(categoryParam));
            } catch (NumberFormatException ignored) {
                // Fall through to empty
            }
        }
        return category.filter(Category::isActive)
                .map(c -> categoryRepository.findVisibleSubtreeIds(c.getId()))
                .orElse(List.of());
    }
}
