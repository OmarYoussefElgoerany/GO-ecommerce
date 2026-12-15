package com.go.go_ecommerce.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.go.go_ecommerce.identity.security.JwtProperties;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;

class RefreshTokenCookieHelperTest {

    @Test
    void createsActiveAndClearingCookiesWithConfiguredAttributes() {
        JwtProperties properties = new JwtProperties(
                "go-ecommerce",
                "a-very-long-test-jwt-secret-key-at-least-32-bytes",
                Duration.ofMinutes(15),
                Duration.ofDays(14),
                new JwtProperties.RefreshCookie("refresh_token", true, "Strict", "/api/v1/auth"));
        RefreshTokenCookieHelper helper = new RefreshTokenCookieHelper(properties);

        ResponseCookie active = helper.createRefreshCookie("raw-token-value");
        assertThat(active.getName()).isEqualTo("refresh_token");
        assertThat(active.getValue()).isEqualTo("raw-token-value");
        assertThat(active.isHttpOnly()).isTrue();
        assertThat(active.isSecure()).isTrue();
        assertThat(active.getSameSite()).isEqualTo("Strict");
        assertThat(active.getPath()).isEqualTo("/api/v1/auth");
        assertThat(active.getMaxAge()).isEqualTo(Duration.ofDays(14));

        ResponseCookie cleared = helper.createClearCookie();
        assertThat(cleared.getName()).isEqualTo("refresh_token");
        assertThat(cleared.getValue()).isEmpty();
        assertThat(cleared.isHttpOnly()).isTrue();
        assertThat(cleared.isSecure()).isTrue();
        assertThat(cleared.getSameSite()).isEqualTo("Strict");
        assertThat(cleared.getPath()).isEqualTo("/api/v1/auth");
        assertThat(cleared.getMaxAge()).isEqualTo(Duration.ZERO);
    }

    @Test
    void extractsConfiguredRefreshCookieAndIgnoresMissingOrBlankValues() {
        JwtProperties properties = new JwtProperties(
                "go-ecommerce",
                "a-very-long-test-jwt-secret-key-at-least-32-bytes",
                Duration.ofMinutes(15),
                Duration.ofDays(7),
                new JwtProperties.RefreshCookie("refresh_token", false, "Lax", "/api/v1/auth"));
        RefreshTokenCookieHelper helper = new RefreshTokenCookieHelper(properties);

        MockHttpServletRequest emptyRequest = new MockHttpServletRequest();
        assertThat(helper.extractRefreshToken(emptyRequest)).isEmpty();

        MockHttpServletRequest blankRequest = new MockHttpServletRequest();
        blankRequest.setCookies(new Cookie("refresh_token", "   "));
        assertThat(helper.extractRefreshToken(blankRequest)).isEmpty();

        MockHttpServletRequest validRequest = new MockHttpServletRequest();
        validRequest.setCookies(
                new Cookie("other_cookie", "ignored"),
                new Cookie("refresh_token", "  abc-123  "));
        assertThat(helper.extractRefreshToken(validRequest)).contains("abc-123");
    }
}
