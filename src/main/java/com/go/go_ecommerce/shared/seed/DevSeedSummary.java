package com.go.go_ecommerce.shared.seed;

/**
 * Summary of rows inserted during a {@link DevDataSeeder#seed()} execution.
 */
public record DevSeedSummary(
        int usersInserted,
        int addressesInserted,
        int categoriesInserted,
        int attributesInserted,
        int attributeValuesInserted,
        int productsInserted,
        int productCategoriesInserted,
        int productAttributesInserted,
        int variantsInserted,
        int variantAttributeValuesInserted,
        int mediaInserted,
        int inventoryLevelsInserted,
        int inventoryMovementsInserted,
        int promotionsInserted,
        long elapsedMillis) {

    public int totalInserted() {
        return usersInserted
                + addressesInserted
                + categoriesInserted
                + attributeValuesInserted
                + attributesInserted
                + productsInserted
                + productCategoriesInserted
                + productAttributesInserted
                + variantsInserted
                + variantAttributeValuesInserted
                + mediaInserted
                + inventoryLevelsInserted
                + inventoryMovementsInserted
                + promotionsInserted;
    }
}
