package com.go.go_ecommerce.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.go.go_ecommerce.BaseIntegrationTest;
import com.go.go_ecommerce.identity.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class CatalogAdminLifecycleIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private CatalogTestSupport support;

    @Autowired
    private JsonMapper jsonMapper;

    private String adminToken;

    @BeforeEach
    void setUp() {
        support.cleanCatalogAndUsers();
        adminToken = support.createToken("admin@example.eg", UserRole.ADMIN);
    }

    @Test
    void executesFullAdminCatalogLifecycleWithDatabaseConstraintsAndTriggers() throws Exception {
        Long taxCategoryId = support.standardTaxCategoryId();

        // 1. Category hierarchy & cycle / delete-with-children checks
        long rootCatId = postAndExtractId("/api/v1/admin/categories", """
                {"slug": "clothing", "name": "Clothing", "position": 1}
                """);
        long childCatId = postAndExtractId("/api/v1/admin/categories", """
                {"slug": "shirts", "name": "Shirts", "parentId": %d, "position": 2}
                """.formatted(rootCatId));

        // Cycle: setting root's parent to child -> 422
        mockMvc.perform(put("/api/v1/admin/categories/" + rootCatId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug": "clothing", "name": "Clothing", "parentId": %d, "position": 1}
                                """.formatted(childCatId)))
                .andExpect(status().isUnprocessableContent());

        // Delete parent with child -> 409
        mockMvc.perform(delete("/api/v1/admin/categories/" + rootCatId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // 2. Attributes & values
        long colorAttrId = postAndExtractId("/api/v1/admin/attributes", """
                {"code": "color", "name": "Color", "position": 0}
                """);
        long sizeAttrId = postAndExtractId("/api/v1/admin/attributes", """
                {"code": "size", "name": "Size", "position": 1}
                """);

        long redValId = postAndExtractId("/api/v1/admin/attributes/" + colorAttrId + "/values", """
                {"code": "red", "label": "Red", "position": 0}
                """);
        long blueValId = postAndExtractId("/api/v1/admin/attributes/" + colorAttrId + "/values", """
                {"code": "blue", "label": "Blue", "position": 1}
                """);
        long mValId = postAndExtractId("/api/v1/admin/attributes/" + sizeAttrId + "/values", """
                {"code": "m", "label": "M", "position": 0}
                """);

        // 3. Create product (starts DRAFT; publish without variants -> 422)
        long productId = postAndExtractId("/api/v1/admin/products", """
                {
                  "slug": "linen-shirt",
                  "title": "Egyptian Linen Shirt",
                  "description": "Breathable summer linen",
                  "taxCategoryId": %d,
                  "specs": {"fabric": "100%% linen"},
                  "categoryIds": [%d]
                }
                """.formatted(taxCategoryId, childCatId));

        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnprocessableContent());

        // Attach axes
        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/attributes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"attributeId": %d, "position": 0}
                                """.formatted(colorAttrId)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/attributes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"attributeId": %d, "position": 1}
                                """.formatted(sizeAttrId)))
                .andExpect(status().isCreated());

        // 4. Create variants & assign variant attribute values
        long v1Id = postAndExtractId("/api/v1/admin/products/" + productId + "/variants", """
                {
                  "sku": "LINEN-RED-M",
                  "title": "Red / M",
                  "priceAmount": 45000,
                  "compareAtAmount": 55000,
                  "weightGrams": 250
                }
                """);
        long v2Id = postAndExtractId("/api/v1/admin/products/" + productId + "/variants", """
                {
                  "sku": "LINEN-BLUE-M",
                  "title": "Blue / M",
                  "priceAmount": 47000
                }
                """);

        // Trigger populates optionSignature = "color=red;size=m"
        mockMvc.perform(put("/api/v1/admin/products/" + productId + "/variants/" + v1Id + "/attributes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [
                                  {"attributeId": %d, "attributeValueId": %d},
                                  {"attributeId": %d, "attributeValueId": %d}
                                ]
                                """.formatted(sizeAttrId, mValId, colorAttrId, redValId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.optionSignature").value("color=red;size=m"));

        // Duplicate option combination on v2 -> 409 Conflict
        mockMvc.perform(put("/api/v1/admin/products/" + productId + "/variants/" + v2Id + "/attributes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [
                                  {"attributeId": %d, "attributeValueId": %d},
                                  {"attributeId": %d, "attributeValueId": %d}
                                ]
                                """.formatted(colorAttrId, redValId, sizeAttrId, mValId)))
                .andExpect(status().isConflict());

        // Assign distinct combination on v2 -> OK
        mockMvc.perform(put("/api/v1/admin/products/" + productId + "/variants/" + v2Id + "/attributes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [
                                  {"attributeId": %d, "attributeValueId": %d},
                                  {"attributeId": %d, "attributeValueId": %d}
                                ]
                                """.formatted(colorAttrId, blueValId, sizeAttrId, mValId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.optionSignature").value("color=blue;size=m"));

        // Cannot detach axis still referenced by variants -> 409
        mockMvc.perform(delete("/api/v1/admin/products/" + productId + "/attributes/" + colorAttrId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // 5. Media links (validate variant ownership)
        long otherProductId = postAndExtractId("/api/v1/admin/products", """
                {"slug": "other-item", "title": "Other Item", "taxCategoryId": %d}
                """.formatted(taxCategoryId));
        long otherVariantId = postAndExtractId("/api/v1/admin/products/" + otherProductId + "/variants", """
                {"sku": "OTHER-1", "title": "Default", "priceAmount": 10000}
                """);

        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/media")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url": "https://cdn.example.eg/wrong.jpg", "variantId": %d}
                                """.formatted(otherVariantId)))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/media")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url": "https://cdn.example.eg/shirt-red.jpg", "altText": "Red Shirt", "position": 0, "variantId": %d}
                                """.formatted(v1Id)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.variantId").value(v1Id));

        // 6. Publish, deactivate variant, archive
        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty());

        mockMvc.perform(patch("/api/v1/admin/products/" + productId + "/variants/" + v2Id + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"active": false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/v1/admin/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants.length()").value(2))
                .andExpect(jsonPath("$.media.length()").value(1));

        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/archive")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));
    }

    private long postAndExtractId(String uri, String body) throws Exception {
        MvcResult result = mockMvc.perform(post(uri)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = jsonMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
