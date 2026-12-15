package com.go.go_ecommerce.identity.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Validates browser Origin, Referer, and Sec-Fetch-Site headers on cookie-authenticated
 * auth endpoints (/refresh and /logout) to block cross-site CSRF requests.
 */
public class AuthOriginValidationFilter extends OncePerRequestFilter {

    private static final String SEC_FETCH_SITE_HEADER = "Sec-Fetch-Site";
    private static final String CROSS_SITE = "cross-site";

    private final Set<String> protectedPaths;
    private final Set<String> allowedOrigins;
    private final ProblemDetailAccessDeniedHandler accessDeniedHandler;

    public AuthOriginValidationFilter(
            JwtProperties jwtProperties,
            CorsProperties corsProperties,
            ProblemDetailAccessDeniedHandler accessDeniedHandler) {
        String basePath = normalizeBasePath(jwtProperties.refreshCookie().path());
        this.protectedPaths = Set.of(basePath + "/refresh", basePath + "/logout");
        this.allowedOrigins = corsProperties.allowedOrigins().stream()
                .map(AuthOriginValidationFilter::normalizeOrigin)
                .flatMap(Optional::stream)
                .collect(Collectors.toUnmodifiableSet());
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return true;
        }
        String path = extractApplicationPath(request);
        return !protectedPaths.contains(path);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!isTrustedRequestOrigin(request)) {
            accessDeniedHandler.handle(
                    request, response, new AccessDeniedException("Cross-origin request rejected."));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isTrustedRequestOrigin(HttpServletRequest request) {
        String originHeader = request.getHeader(HttpHeaders.ORIGIN);
        if (originHeader != null) {
            return normalizeOrigin(originHeader)
                    .map(origin -> isAllowedOrigin(origin, request))
                    .orElse(false);
        }

        String refererHeader = request.getHeader(HttpHeaders.REFERER);
        if (refererHeader != null) {
            return normalizeOrigin(refererHeader)
                    .map(origin -> isAllowedOrigin(origin, request))
                    .orElse(false);
        }

        String secFetchSite = request.getHeader(SEC_FETCH_SITE_HEADER);
        return secFetchSite == null || !CROSS_SITE.equalsIgnoreCase(secFetchSite.trim());
    }

    private boolean isAllowedOrigin(String candidateOrigin, HttpServletRequest request) {
        return candidateOrigin.equals(extractServerOrigin(request))
                || allowedOrigins.contains(candidateOrigin);
    }

    private static String extractApplicationPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private static String normalizeBasePath(String path) {
        String trimmed = path.trim();
        while (trimmed.length() > 1 && trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static String extractServerOrigin(HttpServletRequest request) {
        String scheme = request.getScheme().toLowerCase(Locale.ROOT);
        String host = request.getServerName().toLowerCase(Locale.ROOT);
        int port = request.getServerPort();
        boolean defaultPort = ("http".equals(scheme) && port == 80)
                || ("https".equals(scheme) && port == 443);
        return defaultPort ? scheme + "://" + host : scheme + "://" + host + ":" + port;
    }

    static Optional<String> normalizeOrigin(String value) {
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value.trim())) {
            return Optional.empty();
        }
        try {
            URI uri = URI.create(value.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return Optional.empty();
            }
            String lowerScheme = scheme.toLowerCase(Locale.ROOT);
            String lowerHost = host.toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            boolean defaultPort = port == -1
                    || ("http".equals(lowerScheme) && port == 80)
                    || ("https".equals(lowerScheme) && port == 443);
            String normalized = defaultPort
                    ? lowerScheme + "://" + lowerHost
                    : lowerScheme + "://" + lowerHost + ":" + port;
            return Optional.of(normalized);
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
