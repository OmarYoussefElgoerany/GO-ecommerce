package com.go.go_ecommerce.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;

class AuthIntegrationTest extends BaseIntegrationTest {

    private static final String REFRESH_COOKIE_NAME = "refresh_token";
    private static final long TEST_REFRESH_MAX_AGE_SECONDS = 7L * 24 * 60 * 60;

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
    void registersUserSetsHttpOnlyRefreshCookieHashesTokenAndRejectsDuplicateEmail() throws Exception {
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
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("salma.hassan@example.eg"))
                .andExpect(jsonPath("$.user.phone").value("+201012345678"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        String rawRefreshToken = assertActiveRefreshCookieAndExtractValue(setCookie);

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
    void logsInSetsRefreshCookieAuthenticatesProtectedEndpointAndRejectsInvalidCredentialsGenerically()
            throws Exception {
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

        // Valid login -> 200, sets HttpOnly cookie, omits refreshToken from JSON, JWT works on /api/v1/users/me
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
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.user.lastLoginAt").isNotEmpty())
                .andReturn();

        assertActiveRefreshCookieAndExtractValue(loginResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));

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
    void rejectsRefreshWhenCookieIsMissingOrBlank() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:unauthorized"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, "   ")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:unauthorized"));
    }

    @Test
    void rotatesRefreshCookieAndRevokesEntireFamilyAndClearsCookieOnReuse() throws Exception {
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

        String token1 = assertActiveRefreshCookieAndExtractValue(
                registerResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));

        // First rotation succeeds -> issues new Set-Cookie (token2) and new access token
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, token1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andReturn();

        String token2 = assertActiveRefreshCookieAndExtractValue(
                refreshResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));
        assertThat(token2).isNotEqualTo(token1);

        // Reusing already-rotated token1 fails with 401 ProblemDetail, clears cookie, AND revokes the whole family
        MvcResult replayResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, token1)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:unauthorized"))
                .andReturn();

        assertClearRefreshCookie(replayResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));

        // Because the family was compromised and revoked, token2 must now also fail with 401 and clear cookie
        MvcResult revokedResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, token2)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andReturn();

        assertClearRefreshCookie(revokedResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));
    }

    @Test
    void revokesRefreshTokenClearsCookieOnLogoutAndIsIdempotentWithoutCookie() throws Exception {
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

        String refreshToken = assertActiveRefreshCookieAndExtractValue(
                registerResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));

        MvcResult logoutResult = mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, refreshToken)))
                .andExpect(status().isNoContent())
                .andReturn();

        assertClearRefreshCookie(logoutResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, refreshToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Logout with no cookie is idempotent and still clears the cookie
        MvcResult idempotentLogout = mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isNoContent())
                .andReturn();

        assertClearRefreshCookie(idempotentLogout.getResponse().getHeader(HttpHeaders.SET_COOKIE));
    }

    @Test
    void enforcesOriginValidationAndCredentialedCorsOnCookieAuthEndpoints() throws Exception {
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "cors@example.eg",
                                  "password": "StrongPassword123!",
                                  "firstName": "Karim",
                                  "lastName": "Adel"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String refreshToken = assertActiveRefreshCookieAndExtractValue(
                registerResult.getResponse().getHeader(HttpHeaders.SET_COOKIE));

        // Disallowed Origin on /refresh -> 403 ProblemDetail without rotating the token
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.ORIGIN, "https://evil.example")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, refreshToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:access-denied"));

        // Null Origin on /logout -> 403 ProblemDetail without revoking the token
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.ORIGIN, "null")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, refreshToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.type").value("urn:go-ecommerce:error:access-denied"));

        // Cross-site Sec-Fetch-Site without Origin -> 403 ProblemDetail
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("Sec-Fetch-Site", "cross-site")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, refreshToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Allowed Origin from cors config -> 200 OK with explicit CORS headers and valid rotation
        MvcResult allowedRefresh = mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .cookie(new Cookie(REFRESH_COOKIE_NAME, refreshToken)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        assertActiveRefreshCookieAndExtractValue(
                allowedRefresh.getResponse().getHeader(HttpHeaders.SET_COOKIE));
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

    private String assertActiveRefreshCookieAndExtractValue(String setCookieHeader) {
        assertThat(setCookieHeader).isNotBlank();
        assertThat(setCookieHeader).startsWith(REFRESH_COOKIE_NAME + "=");
        assertThat(setCookieHeader).contains("HttpOnly");
        assertThat(setCookieHeader).contains("Path=/api/v1/auth");
        assertThat(setCookieHeader).contains("SameSite=Strict");
        assertThat(setCookieHeader).contains("Max-Age=" + TEST_REFRESH_MAX_AGE_SECONDS);

        String cookiePair = setCookieHeader.split(";", 2)[0];
        String tokenValue = cookiePair.substring((REFRESH_COOKIE_NAME + "=").length());
        assertThat(tokenValue).isNotBlank();
        return tokenValue;
    }

    private void assertClearRefreshCookie(String setCookieHeader) {
        assertThat(setCookieHeader).isNotBlank();
        assertThat(setCookieHeader).startsWith(REFRESH_COOKIE_NAME + "=;");
        assertThat(setCookieHeader).contains("HttpOnly");
        assertThat(setCookieHeader).contains("Path=/api/v1/auth");
        assertThat(setCookieHeader).contains("SameSite=Strict");
        assertThat(setCookieHeader).contains("Max-Age=0");
    }
}
