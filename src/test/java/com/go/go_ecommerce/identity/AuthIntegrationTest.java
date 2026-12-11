package com.go.go_ecommerce.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.go.go_ecommerce.BaseIntegrationTest;
import com.go.go_ecommerce.identity.entity.RefreshToken;
import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.entity.UserRole;
import com.go.go_ecommerce.identity.entity.UserStatus;
import com.go.go_ecommerce.identity.repository.RefreshTokenRepository;
import com.go.go_ecommerce.identity.repository.UserAddressRepository;
import com.go.go_ecommerce.identity.repository.UserRepository;
import com.go.go_ecommerce.identity.security.JwtService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class AuthIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserAddressRepository userAddressRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void cleanDatabase() {
        refreshTokenRepository.deleteAllInBatch();
        userAddressRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    void registersUserHashesRefreshTokenAndRejectsCaseInsensitiveDuplicateEmail() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "Salma.Hassan@Example.eg",
                                  "password": "StrongPassword123!",
                                  "firstName": "Salma",
                                  "lastName": "Hassan",
                                  "phone": "01012345678"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("salma.hassan@example.eg"))
                .andExpect(jsonPath("$.user.phone").value("+201012345678"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        JsonNode body = jsonMapper.readTree(result.getResponse().getContentAsString());
        String rawRefreshToken = body.get("refreshToken").asString();

        // Confirm only SHA-256 hash is stored in PostgreSQL, never the raw token
        List<RefreshToken> storedTokens = refreshTokenRepository.findAll();
        assertThat(storedTokens).hasSize(1);
        assertThat(storedTokens.getFirst().getTokenHash()).isNotEqualTo(rawRefreshToken);
        assertThat(storedTokens.getFirst().getTokenHash())
                .isEqualTo(jwtService.hashRefreshToken(rawRefreshToken));

        // Duplicate email (different casing) returns HTTP 409 RFC 9457 ProblemDetail
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "SALMA.HASSAN@example.eg",
                                  "password": "AnotherPassword123!",
                                  "firstName": "Salma",
                                  "lastName": "Duplicate"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:conflict"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void rejectsInvalidRegistrationPayloadWithRfc9457FieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email",
                                  "password": "short",
                                  "firstName": "",
                                  "lastName": "Valid",
                                  "phone": "12345"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath(
                        "$.errors[*].field",
                        containsInAnyOrder("email", "password", "firstName", "phone")));
    }

    @Test
    void logsInAuthenticatesProtectedEndpointAndRejectsInvalidCredentialsGenerically() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "omar@example.eg",
                                  "password": "CorrectPassword123!",
                                  "firstName": "Omar",
                                  "lastName": "Nabil"
                                }
                                """))
                .andExpect(status().isCreated());

        // Wrong password -> generic 401
        MvcResult wrongPassword = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "omar@example.eg",
                                  "password": "WrongPassword!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Invalid email or password."))
                .andReturn();

        // Unknown email -> exact same generic 401 message
        MvcResult unknownEmail = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "nobody@example.eg",
                                  "password": "WrongPassword!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andReturn();

        assertThat(jsonMapper.readTree(wrongPassword.getResponse().getContentAsString()).get("detail").asString())
                .isEqualTo(jsonMapper.readTree(unknownEmail.getResponse().getContentAsString()).get("detail").asString());

        // Valid login -> 200 and JWT works on /api/v1/users/me
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "omar@example.eg",
                                  "password": "CorrectPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.lastLoginAt").isNotEmpty())
                .andReturn();

        String accessToken = jsonMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken")
                .asString();

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("omar@example.eg"))
                .andExpect(jsonPath("$.firstName").value("Omar"));
    }

    @Test
    void rotatesRefreshTokenAndRevokesEntireFamilyOnReuse() throws Exception {
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "rotate@example.eg",
                                  "password": "StrongPassword123!",
                                  "firstName": "Nour",
                                  "lastName": "Sami"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String token1 = jsonMapper.readTree(registerResult.getResponse().getContentAsString())
                .get("refreshToken")
                .asString();

        // First rotation succeeds -> issues token2
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(token1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        String token2 = jsonMapper.readTree(refreshResult.getResponse().getContentAsString())
                .get("refreshToken")
                .asString();
        assertThat(token2).isNotEqualTo(token1);

        // Reusing already-rotated token1 fails with 401 AND revokes the whole family
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(token1)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Because the family was compromised and revoked, token2 must now also fail with 401
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(token2)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void revokesRefreshTokenOnLogout() throws Exception {
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "logout@example.eg",
                                  "password": "StrongPassword123!",
                                  "firstName": "Heba",
                                  "lastName": "Ali"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String refreshToken = jsonMapper.readTree(registerResult.getResponse().getContentAsString())
                .get("refreshToken")
                .asString();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void enforcesAuthenticationAndRoleBasedAccessControlWithRfc9457Payloads() throws Exception {
        // 1. Unauthenticated request -> 401 RFC 9457
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:unauthorized"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());

        // 2. CUSTOMER calling ADMIN endpoint -> 403 RFC 9457
        MvcResult customerReg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "customer@example.eg",
                                  "password": "StrongPassword123!",
                                  "firstName": "Customer",
                                  "lastName": "User"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String customerToken = jsonMapper.readTree(customerReg.getResponse().getContentAsString())
                .get("accessToken")
                .asString();

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:access-denied"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());

        // 3. ADMIN calling ADMIN endpoint -> 200 paginated PageResponse
        User admin = userRepository.saveAndFlush(User.builder()
                .email("admin@example.eg")
                .passwordHash(passwordEncoder.encode("AdminPassword123!"))
                .firstName("System")
                .lastName("Admin")
                .role(UserRole.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());
        String adminToken = jwtService.generateAccessToken(admin);

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.page").value(0));
    }
}
