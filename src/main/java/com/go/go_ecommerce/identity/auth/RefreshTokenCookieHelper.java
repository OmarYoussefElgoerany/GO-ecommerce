package com.go.go_ecommerce.identity.auth;

import com.go.go_ecommerce.identity.security.JwtProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenCookieHelper {

    private final JwtProperties jwtProperties;

    public ResponseCookie createRefreshCookie(String rawRefreshToken) {
        JwtProperties.RefreshCookie cookie = jwtProperties.refreshCookie();
        return ResponseCookie.from(cookie.name(), rawRefreshToken)
                .httpOnly(true)
                .secure(cookie.secure())
                .sameSite(cookie.sameSite())
                .path(cookie.path())
                .maxAge(jwtProperties.refreshTokenTtl())
                .build();
    }

    public ResponseCookie createClearCookie() {
        JwtProperties.RefreshCookie cookie = jwtProperties.refreshCookie();
        return ResponseCookie.from(cookie.name(), "")
                .httpOnly(true)
                .secure(cookie.secure())
                .sameSite(cookie.sameSite())
                .path(cookie.path())
                .maxAge(0)
                .build();
    }

    public Optional<String> extractRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null || cookies.length == 0) {
            return Optional.empty();
        }
        String cookieName = jwtProperties.refreshCookie().name();
        return Arrays.stream(cookies)
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .findFirst();
    }
}
