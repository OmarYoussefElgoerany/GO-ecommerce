package com.go.go_ecommerce.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.go.go_ecommerce.catalog.attribute.dto.CreateAttributeRequest;
import com.go.go_ecommerce.catalog.category.dto.CategoryRequest;
import com.go.go_ecommerce.catalog.storefront.ProductSearchCriteria;
import com.go.go_ecommerce.catalog.variant.dto.VariantRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CatalogDtoValidationTest {

    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void validatesSlugCodeAndSkuRegexes() {
        Set<ConstraintViolation<CategoryRequest>> badCat = validator.validate(
                new CategoryRequest("Bad_Slug!", "Name", null, null, null, 0, true));
        assertThat(badCat).extracting(v -> v.getPropertyPath().toString()).contains("slug");

        Set<ConstraintViolation<CreateAttributeRequest>> badAttr =
                validator.validate(new CreateAttributeRequest("1color", "Color", null, 0));
        assertThat(badAttr).extracting(v -> v.getPropertyPath().toString()).contains("code");

        Set<ConstraintViolation<VariantRequest>> badSku = validator.validate(
                new VariantRequest("bad-sku", null, "Title", 1000L, null, "EGP", 100, true));
        assertThat(badSku).extracting(v -> v.getPropertyPath().toString()).contains("sku");
    }

    @Test
    void validatesCompareAtGreaterThanPrice() {
        Set<ConstraintViolation<VariantRequest>> equalPrices = validator.validate(
                new VariantRequest("SKU-1", null, "Title", 1000L, 1000L, "EGP", 100, true));
        assertThat(equalPrices).isNotEmpty();

        Set<ConstraintViolation<VariantRequest>> validPrices = validator.validate(
                new VariantRequest("SKU-1", null, "Title", 1000L, 1500L, "EGP", 100, true));
        assertThat(validPrices).isEmpty();
    }

    @Test
    void validatesSearchCriteriaPriceRangeAttrFormatAndPageSizeCap() {
        ProductSearchCriteria badCriteria = new ProductSearchCriteria(
                null, 5000L, 1000L, List.of("invalid-attr"), null, null, 0, 200);
        Set<ConstraintViolation<ProductSearchCriteria>> violations = validator.validate(badCriteria);

        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .contains("validPriceRange", "attr[0].<list element>", "size");
    }
}
