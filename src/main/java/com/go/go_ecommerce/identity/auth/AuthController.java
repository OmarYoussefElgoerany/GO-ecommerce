package com.go.go_ecommerce.identity.auth;

import com.go.go_ecommerce.identity.auth.dto.AuthResponse;
import com.go.go_ecommerce.identity.auth.dto.LoginRequest;
import com.go.go_ecommerce.identity.auth.dto.RegisterRequest;
import com.go.go_ecommerce.shared.exception.UnauthorizedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, login, token refresh, and logout")
@SecurityRequirements
public class AuthController {

    private static final String INVALID_REFRESH_TOKEN_MESSAGE = "Invalid or expired refresh token.";

    private final AuthService authService;
    private final RefreshTokenCookieHelper cookieHelper;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Register a new customer account",
            description = "Creates a customer account, returns an access token in JSON, and sets the refresh token in an HttpOnly cookie.")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResult result = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookieHelper.createRefreshCookie(result.rawRefreshToken()).toString())
                .body(result.response());
    }

    @PostMapping("/login")
    @Operation(
            summary = "Authenticate with email and password",
            description = "Authenticates the user, returns an access token in JSON, and sets the refresh token in an HttpOnly cookie.")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResult result = authService.login(request);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookieHelper.createRefreshCookie(result.rawRefreshToken()).toString())
                .body(result.response());
    }

    @PostMapping("/refresh")
    @Operation(
            summary = "Rotate refresh token and issue a new access token",
            description = "Reads the refresh token strictly from the HttpOnly cookie, rotates it in Set-Cookie, and returns a new access token.")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawRefreshToken = cookieHelper
                .extractRefreshToken(request)
                .orElseThrow(() -> new UnauthorizedException(INVALID_REFRESH_TOKEN_MESSAGE));
        try {
            AuthResult result = authService.refresh(rawRefreshToken);
            return ResponseEntity.ok()
                    .header(
                            HttpHeaders.SET_COOKIE,
                            cookieHelper.createRefreshCookie(result.rawRefreshToken()).toString())
                    .body(result.response());
        } catch (UnauthorizedException ex) {
            response.addHeader(HttpHeaders.SET_COOKIE, cookieHelper.createClearCookie().toString());
            throw ex;
        }
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Revoke refresh token and log out",
            description = "Revokes the refresh token from the HttpOnly cookie if present and clears the cookie.")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        cookieHelper.extractRefreshToken(request).ifPresent(authService::logout);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieHelper.createClearCookie().toString())
                .build();
    }
}
