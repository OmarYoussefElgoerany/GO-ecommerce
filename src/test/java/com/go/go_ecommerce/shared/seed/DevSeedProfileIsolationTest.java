package com.go.go_ecommerce.shared.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.go.go_ecommerce.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

class DevSeedProfileIsolationTest extends BaseIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void devSeederBeansAreNotRegisteredOutsideDevOrLocalProfiles() {
        assertThat(applicationContext.getBeansOfType(DevDataSeeder.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(DevDataSeedRunner.class)).isEmpty();
    }
}
