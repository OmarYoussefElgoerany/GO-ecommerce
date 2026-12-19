package com.go.go_ecommerce.catalog.product;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.catalog.entity.Category;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.product.dto.CreateProductRequest;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminDetailResponse;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminDetailResponse.CategoryAssignmentDto;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminSummaryResponse;
import com.go.go_ecommerce.catalog.product.dto.ProductCategoryLinkRequest;
import com.go.go_ecommerce.catalog.product.dto.UpdateProductRequest;
import com.go.go_ecommerce.catalog.repository.CategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductCategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.pricing.entity.TaxCategory;
import com.go.go_ecommerce.pricing.repository.TaxCategoryRepository;
import com.go.go_ecommerce.shared.dto.PageResponse;
import com.go.go_ecommerce.shared.exception.BadRequestException;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductAdminService {

    private static final Set<String> SORTABLE = Set.of("id", "slug", "title", "status", "publishedAt", "createdAt");

    private final ProductRepository productRepository;
    private final TaxCategoryRepository taxCategoryRepository;
    private final CategoryRepository categoryRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductDetailLoader productDetailLoader;
    private final ProductMapper productMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<ProductAdminSummaryResponse> listProducts(
            ProductStatus status, Long categoryId, String q, Pageable pageable) {
        Pageable validated = CatalogConstraints.validatePageable(pageable, SORTABLE);
        Specification<Product> spec = Specification.where((root, query, cb) -> cb.conjunction());
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (categoryId != null) {
            spec = spec.and((root, query, cb) -> {
                Subquery<Long> subquery = query.subquery(Long.class);
                Root<ProductCategory> pc = subquery.from(ProductCategory.class);
                subquery.select(pc.get("product").get("id"))
                        .where(cb.equal(pc.get("category").get("id"), categoryId));
                return root.get("id").in(subquery);
            });
        }
        String trimmedQuery = CatalogConstraints.trimToNull(q);
        if (trimmedQuery != null) {
            String escaped = trimmedQuery
                    .toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            String pattern = "%" + escaped + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("title")), pattern, '\\'));
        }
        return PageResponse.from(
                productRepository.findAll(spec, validated).map(productMapper::toSummaryResponse));
    }

    @Transactional(readOnly = true)
    public ProductAdminDetailResponse getProduct(Long productId) {
        Product product = findProductWithTaxCategory(productId);
        return productMapper.toDetailResponse(productDetailLoader.load(product, true));
    }

    @Transactional
    public ProductAdminDetailResponse createProduct(CreateProductRequest request) {
        if (request.shouldPublish()) {
            throw new BusinessRuleException("Cannot publish a product without at least one active variant");
        }
        String slug = request.slug().trim();
        if (productRepository.existsBySlug(slug)) {
            throw new ConflictException("Product slug already exists: " + slug);
        }
        TaxCategory taxCategory = resolveTaxCategory(request.taxCategoryId());

        Product product = Product.builder()
                .slug(slug)
                .title(request.title().trim())
                .titleAr(CatalogConstraints.trimToNull(request.titleAr()))
                .description(CatalogConstraints.trimToNull(request.description()))
                .taxCategory(taxCategory)
                .status(ProductStatus.DRAFT)
                .specs(request.specs())
                .build();
        product = productRepository.saveAndFlush(product);

        if (request.categoryIds() != null && !request.categoryIds().isEmpty()) {
            List<Long> uniqueIds = new ArrayList<>(new LinkedHashSet<>(request.categoryIds()));
            Map<Long, Category> categories = resolveCategories(uniqueIds);
            List<ProductCategory> links = new ArrayList<>(uniqueIds.size());
            for (int i = 0; i < uniqueIds.size(); i++) {
                links.add(new ProductCategory(product, categories.get(uniqueIds.get(i)), i));
            }
            productCategoryRepository.saveAll(links);
            productCategoryRepository.flush();
        }

        return productMapper.toDetailResponse(productDetailLoader.load(product, true));
    }

    @Transactional
    public ProductAdminDetailResponse updateProduct(Long productId, UpdateProductRequest request) {
        Product product = findProductWithTaxCategory(productId);
        String slug = request.slug().trim();
        if (productRepository.existsBySlugAndIdNot(slug, productId)) {
            throw new ConflictException("Product slug already exists: " + slug);
        }
        TaxCategory taxCategory = resolveTaxCategory(request.taxCategoryId());

        product.setSlug(slug);
        product.setTitle(request.title().trim());
        product.setTitleAr(CatalogConstraints.trimToNull(request.titleAr()));
        product.setDescription(CatalogConstraints.trimToNull(request.description()));
        product.setTaxCategory(taxCategory);
        product.setSpecs(request.specs());

        product = productRepository.saveAndFlush(product);
        return productMapper.toDetailResponse(productDetailLoader.load(product, true));
    }

    @Transactional
    public ProductAdminDetailResponse publishProduct(Long productId) {
        Product product = findProductWithTaxCategory(productId);
        if (!productVariantRepository.existsByProductIdAndActiveTrue(productId)) {
            throw new BusinessRuleException("Cannot publish a product without at least one active variant");
        }
        product.publish(clock.instant());
        product = productRepository.saveAndFlush(product);
        return productMapper.toDetailResponse(productDetailLoader.load(product, true));
    }

    @Transactional
    public ProductAdminDetailResponse archiveProduct(Long productId) {
        Product product = findProductWithTaxCategory(productId);
        product.archive();
        product = productRepository.saveAndFlush(product);
        return productMapper.toDetailResponse(productDetailLoader.load(product, true));
    }

    @Transactional
    public List<CategoryAssignmentDto> replaceCategories(Long productId, List<ProductCategoryLinkRequest> links) {
        Product product = productRepository
                .findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        Set<Long> seenIds = new HashSet<>();
        List<Long> requestedIds = new ArrayList<>(links.size());
        for (ProductCategoryLinkRequest link : links) {
            if (!seenIds.add(link.categoryId())) {
                throw new BadRequestException("categories", "Duplicate categoryId: " + link.categoryId());
            }
            requestedIds.add(link.categoryId());
        }

        Map<Long, Category> categories = requestedIds.isEmpty() ? Map.of() : resolveCategories(requestedIds);

        productCategoryRepository.deleteAllByProductId(productId);
        productCategoryRepository.flush();

        if (!links.isEmpty()) {
            List<ProductCategory> newLinks = links.stream()
                    .map(l -> new ProductCategory(product, categories.get(l.categoryId()), l.position()))
                    .toList();
            productCategoryRepository.saveAll(newLinks);
            productCategoryRepository.flush();
        }

        return productMapper.toCategoryAssignmentDtos(
                productCategoryRepository.findAllWithCategoryByProductId(productId));
    }

    private Product findProductWithTaxCategory(Long productId) {
        return productRepository
                .findWithTaxCategoryById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
    }

    private TaxCategory resolveTaxCategory(Long taxCategoryId) {
        return taxCategoryRepository
                .findById(taxCategoryId)
                .orElseThrow(() -> new BusinessRuleException("Unknown tax category ID: " + taxCategoryId));
    }

    private Map<Long, Category> resolveCategories(List<Long> categoryIds) {
        Map<Long, Category> byId = categoryRepository.findAllByIdIn(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        for (Long id : categoryIds) {
            if (!byId.containsKey(id)) {
                throw new BusinessRuleException("Category does not exist: " + id);
            }
        }
        return byId;
    }
}
