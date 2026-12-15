package com.go.go_ecommerce;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class OpenApiIntegrationTest extends BaseIntegrationTest {

    @Test
    void exposesOpenApiSpecWithBearerSecurityAndDocumentedPaths() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Go E-Commerce API"))
                .andExpect(jsonPath("$.info.version").value("v1"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/auth/register")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/auth/login")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/auth/refresh")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/auth/logout")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/users/me")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/users/me/addresses")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/admin/users")))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security", empty()))
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.requestBody").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.parameters").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.requestBody").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.parameters").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.AuthResponse.properties.refreshToken").doesNotExist());
    }

    @Test
    void exposesSwaggerUiWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void keepsProtectedApiEndpointsSecured() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
    }
}
