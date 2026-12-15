package com.go.go_ecommerce.identity.auth;

import com.go.go_ecommerce.identity.auth.dto.AuthResponse;
import com.go.go_ecommerce.identity.auth.dto.LoginRequest;
import com.go.go_ecommerce.identity.auth.dto.RegisterRequest;
import com.go.go_ecommerce.identity.entity.RefreshToken;
import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.entity.UserRole;
import com.go.go_ecommerce.identity.entity.UserStatus;
import com.go.go_ecommerce.identity.repository.RefreshTokenRepository;
import com.go.go_ecommerce.identity.repository.UserRepository;
import com.go.go_ecommerce.identity.security.JwtService;
import com.go.go_ecommerce.identity.user.dto.UserProfileResponse;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.UnauthorizedException;
import com.go.go_ecommerce.shared.util.EgyptianPhoneNormalizer;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password.";
    private static final String INVALID_REFRESH_TOKEN_MESSAGE = "Invalid or expired refresh token.";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResult register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        String normalizedPhone = EgyptianPhoneNormalizer.normalize(request.phone());
        if (normalizedPhone != null && userRepository.existsByPhone(normalizedPhone)) {
            throw new ConflictException("An account with this phone number already exists.");
        }

        User user = User.builder()
                .email(normalizedEmail)
                .phone(normalizedPhone)
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .role(UserRole.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .build();

        user = userRepository.saveAndFlush(user);
        return issueTokenPair(user, UUID.randomUUID());
    }

    @Transactional
    public AuthResult login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository
                .findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        if (isAccountBlocked(user.getStatus())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        user.recordLogin(Instant.now());
        userRepository.save(user);
        return issueTokenPair(user, UUID.randomUUID());
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException(INVALID_REFRESH_TOKEN_MESSAGE);
        }

        Instant now = Instant.now();
        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken.trim());

        RefreshToken existing = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new UnauthorizedException(INVALID_REFRESH_TOKEN_MESSAGE));

        if (existing.isRevoked()) {
            // Possible refresh-token theft/replay: revoke the entire token family immediately.
            int revokedCount = refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            log.warn(
                    "Refresh token reuse detected for userId={}, familyId={}; revoked {} active token(s)",
                    existing.getUser().getId(),
                    existing.getFamilyId(),
                    revokedCount);
            throw new UnauthorizedException(INVALID_REFRESH_TOKEN_MESSAGE);
        }

        if (existing.isExpired(now)) {
            existing.revoke(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException(INVALID_REFRESH_TOKEN_MESSAGE);
        }

        User user = existing.getUser();
        if (isAccountBlocked(user.getStatus())) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            throw new UnauthorizedException(INVALID_REFRESH_TOKEN_MESSAGE);
        }

        String nextRawToken = jwtService.generateRefreshTokenValue();
        String nextTokenHash = jwtService.hashRefreshToken(nextRawToken);
        RefreshToken replacement = refreshTokenRepository.saveAndFlush(new RefreshToken(
                user, existing.getFamilyId(), nextTokenHash, now.plus(jwtService.getRefreshTokenTtl())));

        existing.rotateTo(replacement, now);
        refreshTokenRepository.save(existing);

        String accessToken = jwtService.generateAccessToken(user);
        return new AuthResult(
                new AuthResponse(
                        accessToken,
                        "Bearer",
                        jwtService.getAccessTokenTtlSeconds(),
                        UserProfileResponse.from(user)),
                nextRawToken);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken.trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.revoke(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    private AuthResult issueTokenPair(User user, UUID familyId) {
        Instant now = Instant.now();
        String rawRefreshToken = jwtService.generateRefreshTokenValue();
        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken);

        RefreshToken refreshToken = new RefreshToken(
                user, familyId, tokenHash, now.plus(jwtService.getRefreshTokenTtl()));
        refreshTokenRepository.save(refreshToken);

        String accessToken = jwtService.generateAccessToken(user);
        return new AuthResult(
                new AuthResponse(
                        accessToken,
                        "Bearer",
                        jwtService.getAccessTokenTtlSeconds(),
                        UserProfileResponse.from(user)),
                rawRefreshToken);
    }

    private boolean isAccountBlocked(UserStatus status) {
        return status == UserStatus.SUSPENDED || status == UserStatus.DELETED;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
