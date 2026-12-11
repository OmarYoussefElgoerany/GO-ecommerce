package com.go.go_ecommerce.shared.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void convertsBetweenPiastersAndMajorUnits() {
        assertThat(Money.toMajorUnits(45000L)).isEqualByComparingTo("450.00");
        assertThat(Money.toMajorUnits(null)).isNull();
        assertThat(Money.fromMajorUnits(new BigDecimal("450.00"))).isEqualTo(45000L);
        assertThat(Money.fromMajorUnits(null)).isNull();

        assertThatThrownBy(() -> Money.fromMajorUnits(new BigDecimal("10.123")))
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void extractsVatInclusiveTaxMatchingPostgresFormula() {
        // 570.00 EGP gross at 14% VAT -> 70.00 EGP VAT (500.00 net + 70.00 VAT = 570.00)
        assertThat(Money.extractVatInclusiveTax(57000L, new BigDecimal("0.140000"))).isEqualTo(7000L);
        // Seeded order item in 02_checkout_concurrency_test.sql: 102600 pt -> round(102600 * 0.14 / 1.14) = 12600 pt
        assertThat(Money.extractVatInclusiveTax(102600L, new BigDecimal("0.140000"))).isEqualTo(12600L);
        assertThat(Money.extractVatInclusiveTax(19900L, BigDecimal.ZERO)).isZero();
    }

    @Test
    void appliesBasisPointsDiscount() {
        // 1000 bps = 10.00% of 45000 pt = 4500 pt
        assertThat(Money.applyBasisPoints(45000L, 1000L)).isEqualTo(4500L);
        assertThat(Money.applyBasisPoints(1005L, 1000L)).isEqualTo(101L);
    }
}
