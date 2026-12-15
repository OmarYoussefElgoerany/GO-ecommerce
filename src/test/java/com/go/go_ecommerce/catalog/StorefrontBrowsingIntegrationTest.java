package com.go.go_ecommerce.catalog;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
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
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StorefrontBrowsingIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private CatalogTestSupport support;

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

    @BeforeEach
    void setUp() {
        support.cleanCatalogAndUsers();
        seedStorefrontData();
    }

    @Test
    void enforcesActiveOnlyVisibilityCategoryTreeFiltersSortsAndDetail() throws Exception {
        // Categories: inactive parent hides its active child
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug", contains("apparel", "shirts")));

        mockMvc.perform(get("/api/v1/categories/hidden-child")).andExpect(status().isNotFound());

        // Listing hides DRAFT, ARCHIVED, and no-active-variant products
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[*].slug", contains("cotton-polo", "linen-shirt")));

        // Category filter matches parent category via descendant
        mockMvc.perform(get("/api/v1/products").param("category", "apparel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // Price filter (active variants only: inactive cheap variant on linen-shirt is ignored)
        mockMvc.perform(get("/api/v1/products").param("minPrice", "40000").param("maxPrice", "50000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("linen-shirt")));

        // Attribute filter: OR within axis, AND across axes on same active variant
        mockMvc.perform(get("/api/v1/products")
                        .param("attr", "color:red")
                        .param("attr", "color:blue")
                        .param("attr", "size:m"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("linen-shirt")));

        // Keyword search
        mockMvc.perform(get("/api/v1/products").param("q", "polo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("cotton-polo")));

        // Sorting
        mockMvc.perform(get("/api/v1/products").param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("cotton-polo", "linen-shirt")));
        mockMvc.perform(get("/api/v1/products").param("sort", "price_desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("linen-shirt", "cotton-polo")));
        mockMvc.perform(get("/api/v1/products").param("sort", "title_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("cotton-polo", "linen-shirt")));
        mockMvc.perform(get("/api/v1/products").param("sort", "title_desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].slug", contains("linen-shirt", "cotton-polo")));

        // Validation errors -> 400
        mockMvc.perform(get("/api/v1/products").param("sort", "bogus"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mockMvc.perform(get("/api/v1/products").param("size", "500"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/products").param("minPrice", "5000").param("maxPrice", "1000"))
                .andExpect(status().isBadRequest());

        // Detail endpoint: active variants & media only; draft returns 404
        mockMvc.perform(get("/api/v1/products/linen-shirt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("linen-shirt"))
                .andExpect(jsonPath("$.variants", hasSize(1)))
                .andExpect(jsonPath("$.variants[0].sku").value("LINEN-RED-M"))
                .andExpect(jsonPath("$.media", hasSize(1)))
                .andExpect(jsonPath("$.attributes[*].values[*].code", hasItem("red")));

        mockMvc.perform(get("/api/v1/products/draft-jacket")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/products/archived-hat")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/products/no-active-variants")).andExpect(status().isNotFound());
    }

    private void seedStorefrontData() {
        TaxCategory vat = taxCategoryRepository.findById(support.standardTaxCategoryId()).orElseThrow();

        Category apparel = categoryRepository.save(Category.builder()
                .slug("apparel").name("Apparel").position(1).active(true).build());
        Category shirts = categoryRepository.save(Category.builder()
                .slug("shirts").name("Shirts").parent(apparel).position(2).active(true).build());
        Category hiddenParent = categoryRepository.save(Category.builder()
                .slug("hidden-parent").name("Hidden").position(3).active(false).build());
        categoryRepository.save(Category.builder()
                .slug("hidden-child").name("Hidden Child").parent(hiddenParent).position(4).active(true).build());

        Attribute color = attributeRepository.save(new Attribute("color", "Color", null, 0));
        Attribute size = attributeRepository.save(new Attribute("size", "Size", null, 1));
        AttributeValue red = attributeValueRepository.save(new AttributeValue(color, "red", "Red", null, 0));
        AttributeValue navy = attributeValueRepository.save(new AttributeValue(color, "navy", "Navy", null, 1));
        AttributeValue m = attributeValueRepository.save(new AttributeValue(size, "m", "M", null, 0));
        AttributeValue l = attributeValueRepository.save(new AttributeValue(size, "l", "L", null, 1));

        // 1. Active product: Linen Shirt (45000 active, 10000 inactive)
        Product linen = productRepository.save(Product.builder()
                .slug("linen-shirt").title("Linen Shirt").description("Cool Egyptian linen")
                .taxCategory(vat).status(ProductStatus.ACTIVE).specs(Map.of("fit", "regular"))
                .publishedAt(Instant.parse("2026-10-01T10:00:00Z")).build());
        productCategoryRepository.save(new ProductCategory(linen, shirts, 0));
        productAttributeRepository.save(new ProductAttribute(linen, color, 0));
        productAttributeRepository.save(new ProductAttribute(linen, size, 1));
        ProductVariant linenRedM = productVariantRepository.save(ProductVariant.builder()
                .product(linen).sku("LINEN-RED-M").title("Red / M").priceAmount(45000L).active(true).build());
        ProductVariant linenInactive = productVariantRepository.save(ProductVariant.builder()
                .product(linen).sku("LINEN-OLD").title("Old").priceAmount(10000L).active(false).build());
        variantAttributeValueRepository.save(new VariantAttributeValue(linenRedM, red));
        variantAttributeValueRepository.save(new VariantAttributeValue(linenRedM, m));
        productMediaRepository.save(new ProductMedia(linen, linenRedM, "https://cdn.example.eg/linen.jpg", "Linen", 0));
        productMediaRepository.save(new ProductMedia(linen, linenInactive, "https://cdn.example.eg/old.jpg", "Old", 1));

        // 2. Active product: Cotton Polo (30000 active, newer)
        Product polo = productRepository.save(Product.builder()
                .slug("cotton-polo").title("Cotton Polo").description("Classic polo")
                .taxCategory(vat).status(ProductStatus.ACTIVE)
                .publishedAt(Instant.parse("2026-11-01T10:00:00Z")).build());
        productCategoryRepository.save(new ProductCategory(polo, shirts, 0));
        productAttributeRepository.save(new ProductAttribute(polo, color, 0));
        productAttributeRepository.save(new ProductAttribute(polo, size, 1));
        ProductVariant poloNavyL = productVariantRepository.save(ProductVariant.builder()
                .product(polo).sku("POLO-NAVY-L").title("Navy / L").priceAmount(30000L).active(true).build());
        variantAttributeValueRepository.save(new VariantAttributeValue(poloNavyL, navy));
        variantAttributeValueRepository.save(new VariantAttributeValue(poloNavyL, l));
        productMediaRepository.save(new ProductMedia(polo, null, "https://cdn.example.eg/polo.jpg", "Polo", 0));

        // 3. Draft, Archived, and No-active-variant products (must stay hidden)
        productRepository.save(Product.builder()
                .slug("draft-jacket").title("Draft Jacket").taxCategory(vat).status(ProductStatus.DRAFT).build());
        productRepository.save(Product.builder()
                .slug("archived-hat").title("Archived Hat").taxCategory(vat)
                .status(ProductStatus.ARCHIVED).publishedAt(Instant.parse("2026-09-01T00:00:00Z")).build());
        Product noActive = productRepository.save(Product.builder()
                .slug("no-active-variants").title("No Active Variants").taxCategory(vat)
                .status(ProductStatus.ACTIVE).publishedAt(Instant.parse("2026-09-02T00:00:00Z")).build());
        productVariantRepository.save(ProductVariant.builder()
                .product(noActive).sku("INACTIVE-ONLY").title("Inactive").priceAmount(20000L).active(false).build());
    }
}
