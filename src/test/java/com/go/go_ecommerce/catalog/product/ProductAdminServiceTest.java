package com.go.go_ecommerce.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.media.MediaMapper;
import com.go.go_ecommerce.catalog.product.ProductDetailLoader.LoadedProductGraph;
import com.go.go_ecommerce.catalog.product.dto.ProductAdminDetailResponse;
import com.go.go_ecommerce.catalog.repository.CategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductCategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.pricing.entity.TaxCategory;
import com.go.go_ecommerce.pricing.repository.TaxCategoryRepository;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ProductAdminServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private TaxCategoryRepository taxCategoryRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductCategoryRepository productCategoryRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductDetailLoader productDetailLoader;

    private ProductAdminService productAdminService;
    private final Instant fixedNow = Instant.parse("2026-12-14T12:00:00Z");

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        ProductMapper productMapper = new ProductMapperImpl(Mappers.getMapper(MediaMapper.class));
        productAdminService = new ProductAdminService(
                productRepository,
                taxCategoryRepository,
                categoryRepository,
                productCategoryRepository,
                productVariantRepository,
                productDetailLoader,
                productMapper,
                fixedClock);
    }

    @Test
    void publishRejectsProductWithoutActiveVariant() {
        Product draft = buildProduct(1L, ProductStatus.DRAFT, null);
        when(productRepository.findWithTaxCategoryById(1L)).thenReturn(Optional.of(draft));
        when(productVariantRepository.existsByProductIdAndActiveTrue(1L)).thenReturn(false);

        assertThatThrownBy(() -> productAdminService.publishProduct(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("active variant");
    }

    @Test
    void publishSetsPublishedAtOnceAndPreservesOriginalTimestampOnRepublish() {
        Instant originalPublishedAt = Instant.parse("2026-01-01T00:00:00Z");
        Product archived = buildProduct(2L, ProductStatus.ARCHIVED, originalPublishedAt);
        when(productRepository.findWithTaxCategoryById(2L)).thenReturn(Optional.of(archived));
        when(productVariantRepository.existsByProductIdAndActiveTrue(2L)).thenReturn(true);
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productDetailLoader.load(archived, true))
                .thenReturn(new LoadedProductGraph(archived, List.of(), List.of(), List.of(), Map.of(), List.of()));

        ProductAdminDetailResponse response = productAdminService.publishProduct(2L);

        assertThat(response.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(response.publishedAt()).isEqualTo(originalPublishedAt);

        // Fresh draft receives fixedNow
        Product draft = buildProduct(3L, ProductStatus.DRAFT, null);
        when(productRepository.findWithTaxCategoryById(3L)).thenReturn(Optional.of(draft));
        when(productVariantRepository.existsByProductIdAndActiveTrue(3L)).thenReturn(true);
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productDetailLoader.load(draft, true))
                .thenReturn(new LoadedProductGraph(draft, List.of(), List.of(), List.of(), Map.of(), List.of()));

        ProductAdminDetailResponse firstPublish = productAdminService.publishProduct(3L);
        assertThat(firstPublish.publishedAt()).isEqualTo(fixedNow);
    }

    private Product buildProduct(Long id, ProductStatus status, Instant publishedAt) {
        TaxCategory tc = new TaxCategory("standard", "Standard VAT");
        ReflectionTestUtils.setField(tc, "id", 1L);
        Product product = Product.builder()
                .slug("linen-shirt-" + id)
                .title("Linen Shirt")
                .taxCategory(tc)
                .status(status)
                .publishedAt(publishedAt)
                .build();
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }
}
