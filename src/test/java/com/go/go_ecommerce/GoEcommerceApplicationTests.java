package com.go.go_ecommerce;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class GoEcommerceApplicationTests extends BaseIntegrationTest {

    @Autowired
    private Flyway flyway;

    @Test
    void contextLoadsAndValidatesSchema() {
        assertThat(flyway.info().applied()).hasSize(10);
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(em.getEntityManagerFactory().getMetamodel().getEntities()).hasSize(37);
    }
}
