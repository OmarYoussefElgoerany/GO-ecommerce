package com.go.go_ecommerce.identity;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.go.go_ecommerce.BaseIntegrationTest;
import com.go.go_ecommerce.identity.repository.RefreshTokenRepository;
import com.go.go_ecommerce.identity.repository.UserAddressRepository;
import com.go.go_ecommerce.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;

class UserProfileAndAddressIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserAddressRepository userAddressRepository;

    @BeforeEach
    void cleanDatabase() {
        refreshTokenRepository.deleteAllInBatch();
        userAddressRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    void readsAndUpdatesUserProfileWithoutExposingPasswordHash() throws Exception {
        String token = registerAndGetAccessToken("profile@example.eg", "01011112222");

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("profile@example.eg"))
                .andExpect(jsonPath("$.phone").value("+201011112222"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.id").doesNotExist());

        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Youssef",
                                  "lastName": "Kamal",
                                  "phone": "00201122223333"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Youssef"))
                .andExpect(jsonPath("$.lastName").value("Kamal"))
                .andExpect(jsonPath("$.phone").value("+201122223333"));

        // Register second user and confirm duplicate phone conflict -> 409
        String otherToken = registerAndGetAccessToken("other@example.eg", "01233334444");
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "phone": "+201122223333"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void performsFullAddressCrudTogglesDefaultCleanlyAndValidatesDtos() throws Exception {
        String token = registerAndGetAccessToken("addresses@example.eg", null);

        // 1. Validation errors -> 400 RFC 9457 with field-level errors
        mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recipientName": "",
                                  "phone": "not-a-phone",
                                  "governorateCode": "INVALID!",
                                  "city": "",
                                  "street": "90th Street",
                                  "building": "12",
                                  "postalCode": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath(
                        "$.errors[*].field",
                        containsInAnyOrder(
                                "recipientName", "phone", "governorateCode", "city", "postalCode")));

        // 2. Unknown governorate code (valid format, absent in reference table) -> 422
        mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recipientName": "Laila Mansour",
                                  "phone": "01099887766",
                                  "governorateCode": "atlantis",
                                  "city": "New Cairo",
                                  "street": "90th Street",
                                  "building": "12B",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422));

        // 3. Create first address as default -> 201
        MvcResult firstCreated = mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Home",
                                  "recipientName": "Laila Mansour",
                                  "phone": "01099887766",
                                  "governorateCode": "cairo",
                                  "city": "New Cairo",
                                  "district": "Fifth Settlement",
                                  "street": "90th Street",
                                  "building": "12B",
                                  "floor": "3",
                                  "apartment": "302",
                                  "postalCode": "11835",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value("+201099887766"))
                .andExpect(jsonPath("$.governorateCode").value("cairo"))
                .andExpect(jsonPath("$.governorateNameEn").value("Cairo"))
                .andExpect(jsonPath("$.defaultAddress").value(true))
                .andReturn();
        long firstId = jsonMapper.readTree(firstCreated.getResponse().getContentAsString())
                .get("id")
                .asLong();

        // 4. Create second address with defaultAddress = true -> clears first default cleanly
        MvcResult secondCreated = mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Work",
                                  "recipientName": "Laila Mansour",
                                  "phone": "+201223344556",
                                  "governorateCode": "giza",
                                  "city": "6th of October",
                                  "street": "Central Axis",
                                  "building": "Smart Tower 4",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.defaultAddress").value(true))
                .andReturn();
        long secondId = jsonMapper.readTree(secondCreated.getResponse().getContentAsString())
                .get("id")
                .asLong();

        // 5. List -> secondId is default (ordered first), firstId is now non-default
        mockMvc.perform(get("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(secondId))
                .andExpect(jsonPath("$[0].defaultAddress").value(true))
                .andExpect(jsonPath("$[1].id").value(firstId))
                .andExpect(jsonPath("$[1].defaultAddress").value(false));

        // 6. Update first address and promote it back to default -> 200
        mockMvc.perform(put("/api/v1/users/me/addresses/{id}", firstId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Main Home",
                                  "recipientName": "Laila Mansour",
                                  "phone": "01099887766",
                                  "governorateCode": "cairo",
                                  "city": "Maadi",
                                  "street": "Road 9",
                                  "building": "44",
                                  "postalCode": "11728",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("Main Home"))
                .andExpect(jsonPath("$.city").value("Maadi"))
                .andExpect(jsonPath("$.defaultAddress").value(true));

        // 7. Toggle default back to second address via PATCH /{id}/default
        mockMvc.perform(patch("/api/v1/users/me/addresses/{id}/default", secondId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(secondId))
                .andExpect(jsonPath("$.defaultAddress").value(true));

        mockMvc.perform(get("/api/v1/users/me/addresses/{id}", firstId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultAddress").value(false));

        // 8. Delete first address -> 204 and hard-deleted
        mockMvc.perform(delete("/api/v1/users/me/addresses/{id}", firstId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/me/addresses/{id}", firstId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void enforcesStrictOwnershipIsolationBetweenUsers() throws Exception {
        String userAToken = registerAndGetAccessToken("usera@example.eg", null);
        String userBToken = registerAndGetAccessToken("userb@example.eg", null);

        MvcResult userBAddress = mockMvc.perform(post("/api/v1/users/me/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Private",
                                  "recipientName": "User B",
                                  "phone": "01511223344",
                                  "governorateCode": "alexandria",
                                  "city": "Smouha",
                                  "street": "Fawzy Moaz",
                                  "building": "10",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long userBAddressId = jsonMapper.readTree(userBAddress.getResponse().getContentAsString())
                .get("id")
                .asLong();

        // User A cannot read, update, toggle default, or delete User B's address
        mockMvc.perform(get("/api/v1/users/me/addresses/{id}", userBAddressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(put("/api/v1/users/me/addresses/{id}", userBAddressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recipientName": "Hijacked",
                                  "phone": "01012345678",
                                  "governorateCode": "cairo",
                                  "city": "Cairo",
                                  "street": "Street",
                                  "building": "1",
                                  "defaultAddress": false
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/users/me/addresses/{id}/default", userBAddressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/users/me/addresses/{id}", userBAddressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAToken))
                .andExpect(status().isNotFound());

        // User B's address remains intact
        mockMvc.perform(get("/api/v1/users/me/addresses/{id}", userBAddressId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientName").value("User B"));
    }

    private String registerAndGetAccessToken(String email, String phone) throws Exception {
        String phoneField = phone != null ? ", \"phone\": \"" + phone + "\"" : "";
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "firstName": "Test",
                                  "lastName": "User"
                                  %s
                                }
                                """.formatted(email, phoneField)))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asString();
    }
}
