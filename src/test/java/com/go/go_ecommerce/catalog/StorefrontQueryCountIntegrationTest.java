package com.go.go_ecommerce.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.go.go_ecommerce.BaseIntegrationTest;
import com.go.go_ecommerce.catalog.entity.Attribute;
import com.go.go_ecommerce.catalog.entity.AttributeValue;
import com.go.go_ecommerce.catalog.entity.Category;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductMedia;
import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.repository.AttributeRepository;
import com.go.go_ecommerce.catalog.repository.AttributeValueRepository;
import com.go.go_ecommerce.catalog.repository.CategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductAttributeRepository;
import com.go.go_ecommerce.catalog.repository.ProductCategoryRepository;
import com.go.go_ecommerce.catalog.repository.ProductMediaRepository;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.catalog.repository.VariantAttributeValueRepository;
import com.go.go_ecommerce.pricing.entity.TaxCategory;
import com.go.go_ecommerce.pricing.repository.TaxCategoryRepository;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StorefrontQueryCountIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private CatalogTestSupport support;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private TaxCategoryRepository taxCategoryRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AttributeRepository attributeRepository;

    @Autowired
    private AttributeValueRepository attributeValueRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    @Autowired
    private ProductAttributeRepository productAttributeRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private VariantAttributeValueRepository variantAttributeValueRepository;

    @Autowired
    private ProductMediaRepository productMediaRepository;

    private Statistics statistics;

    @BeforeEach
    void setUp() {
        support.cleanCatalogAndUsers();
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
    }

    @Test
    void listingAndDetailUseConstantQueryCountRegardlessOfCatalogSize() throws Exception {
        seedProducts(1, 3);

        statistics.clear();
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
        long smallListingQueries = statistics.getPrepareStatementCount();

        statistics.clear();
        mockMvc.perform(get("/api/v1/products/prod-1")).andExpect(status().isOk());
        long smallDetailQueries = statistics.getPrepareStatementCount();

        assertThat(smallListingQueries).isLessThanOrEqualTo(4);
        assertThat(smallDetailQueries).isLessThanOrEqualTo(6);

        // Seed 9 more products (total 12), each with multiple variants & media
        seedProducts(4, 12);

        statistics.clear();
        mockMvc.perform(get("/api/v1/products").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(12));
        long largeListingQueries = statistics.getPrepareStatementCount();

        statistics.clear();
        mockMvc.perform(get("/api/v1/products/prod-12")).andExpect(status().isOk());
        long largeDetailQueries = statistics.getPrepareStatementCount();

        assertThat(largeListingQueries).isEqualTo(smallListingQueries);
        assertThat(largeDetailQueries).isEqualTo(smallDetailQueries);
    }

    private void seedProducts(int fromIdx, int toIdx) {
        TaxCategory vat = taxCategoryRepository.findById(support.standardTaxCategoryId()).orElseThrow();
        Category cat = categoryRepository
                .findBySlug("perf-cat")
                .orElseGet(() -> categoryRepository.save(
                        Category.builder().slug("perf-cat").name("Perf").active(true).build()));
        Attribute color = attributeRepository.findAll().stream()
                .filter(a -> "color".equals(a.getCode()))
                .findFirst()
                .orElseGet(() -> attributeRepository.save(new Attribute("color", "Color", null, 0)));
        List<AttributeValue> colors = attributeValueRepository.findAllByAttributeIdOrderByPositionAscIdAsc(color.getId());
        if (colors.isEmpty()) {
            colors = List.of(
                    attributeValueRepository.save(new AttributeValue(color, "red", "Red", null, 0)),
                    attributeValueRepository.save(new AttributeValue(color, "blue", "Blue", null, 1)),
                    attributeValueRepository.save(new AttributeValue(color, "green", "Green", null, 2)));
        }

        for (int i = fromIdx; i <= toIdx; i++) {
            Product product = productRepository.save(Product.builder()
                    .slug("prod-" + i)
                    .title("Product " + i)
                    .taxCategory(vat)
                    .status(ProductStatus.ACTIVE)
                    .publishedAt(Instant.parse("2026-10-01T00:00:00Z").plusSeconds(i))
                    .build());
            productCategoryRepository.save(new ProductCategory(product, cat, 0));
            productAttributeRepository.save(new ProductAttribute(product, color, 0));

            for (int v = 0; v < colors.size(); v++) {
                ProductVariant variant = productVariantRepository.save(ProductVariant.builder()
                        .product(product)
                        .sku("SKU-" + i + "-" + v)
                        .title("Var " + v)
                        .priceAmount(10000L + v * 1000L)
                        .active(true)
                        .build());
                variantAttributeValueRepository.save(new VariantAttributeValue(variant, colors.get(v)));
                productMediaRepository.save(new ProductMedia(
                        product, variant, "https://cdn.example.eg/p" + i + "-" + v + ".jpg", "Img", v));
            }
        }
    }
}
