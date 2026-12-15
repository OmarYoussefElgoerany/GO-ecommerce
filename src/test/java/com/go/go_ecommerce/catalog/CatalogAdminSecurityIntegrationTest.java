package com.go.go_ecommerce.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.go.go_ecommerce.BaseIntegrationTest;
import com.go.go_ecommerce.identity.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class CatalogAdminSecurityIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private CatalogTestSupport support;

    @BeforeEach
    void setUp() {
        support.cleanCatalogAndUsers();
    }

    @Test
    void enforcesAdminRbacOnCatalogAdminEndpointsAndAllowsPublicStorefrontReads() throws Exception {
        String customerToken = support.createToken("customer@example.eg", UserRole.CUSTOMER);
        String adminToken = support.createToken("admin@example.eg", UserRole.ADMIN);

        // Public storefront endpoints are accessible without authentication
        mockMvc.perform(get("/api/v1/categories")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/products")).andExpect(status().isOk());

        // Unauthenticated -> 401 on admin endpoints
        mockMvc.perform(get("/api/v1/admin/categories")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/attributes")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/products")).andExpect(status().isUnauthorized());

        // CUSTOMER -> 403 on admin endpoints
        mockMvc.perform(get("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug": "apparel", "name": "Apparel"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // ADMIN -> 200/201
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug": "apparel", "name": "Apparel", "position": 1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("apparel"));

        mockMvc.perform(get("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }
}
