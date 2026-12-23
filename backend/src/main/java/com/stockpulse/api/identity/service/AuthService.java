package com.stockpulse.api.identity.service;

import com.stockpulse.api.common.error.ApiException;
import com.stockpulse.api.common.security.JwtService;
import com.stockpulse.api.identity.domain.RefreshToken;
import com.stockpulse.api.identity.domain.User;
import com.stockpulse.api.identity.repository.RefreshTokenRepository;
import com.stockpulse.api.identity.repository.UserRepository;
import com.stockpulse.api.identity.web.dto.AuthResponse;
import com.stockpulse.api.identity.web.dto.LoginRequest;
import com.stockpulse.api.identity.web.dto.UserSummary;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final int MAX_USER_AGENT_LENGTH = 512;
    private static final int MAX_IP_ADDRESS_LENGTH = 45;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenCrypto tokenCrypto;
    private final long refreshTokenDays;
    private final long familyMaxDays;

    public AuthService(
        UserRepository userRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        RefreshTokenCrypto tokenCrypto,
        @Value("${app.jwt.refresh-token-days}") long refreshTokenDays,
        @Value("${app.jwt.family-max-days}") long familyMaxDays
    ) {
        if (refreshTokenDays <= 0 || familyMaxDays <= 0 || refreshTokenDays > familyMaxDays) {
            throw new IllegalArgumentException("Invalid refresh token TTL configuration");
        }
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenCrypto = tokenCrypto;
        this.refreshTokenDays = refreshTokenDays;
        this.familyMaxDays = familyMaxDays;
    }

    @Transactional
    public AuthResult login(LoginRequest request, String userAgent, String ipAddress) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
            .orElseThrow(this::invalidCredentials);

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = tokenCrypto.generateRawToken();
        String tokenHash = tokenCrypto.sha256Hex(rawRefreshToken);
        Instant now = Instant.now();

        RefreshToken refreshToken = new RefreshToken(
            user.getId(),
            UUID.randomUUID(),
            tokenHash,
            now.plus(Duration.ofDays(refreshTokenDays)),
            now.plus(Duration.ofDays(familyMaxDays)),
            truncate(userAgent, MAX_USER_AGENT_LENGTH),
            truncate(ipAddress, MAX_IP_ADDRESS_LENGTH)
        );
        refreshTokenRepository.save(refreshToken);

        return new AuthResult(new AuthResponse(accessToken, UserSummary.from(user)), rawRefreshToken);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult refresh(String rawRefreshToken, String userAgent, String ipAddress) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw invalidCredentials();
        }

        String hashedToken = tokenCrypto.sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(hashedToken)
            .orElseThrow(this::invalidCredentials);
        Instant now = Instant.now();

        if (existing.isRevoked()) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now, "REUSE_DETECTED");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_REUSE_DETECTED", "Refresh token reuse detected.");
        }
        if (existing.isExpired(now)) {
            existing.revoke("EXPIRED", now);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED", "Refresh token has expired.");
        }

        User user = userRepository.findById(existing.getUserId())
            .orElseThrow(this::invalidCredentials);

        if (!user.isActive()) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now, "USER_INACTIVE");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "USER_INACTIVE", "User account is inactive.");
        }

        String newRawToken = tokenCrypto.generateRawToken();
        String newHash = tokenCrypto.sha256Hex(newRawToken);
        Instant candidateExpiresAt = now.plus(Duration.ofDays(refreshTokenDays));
        Instant familyExpiresAt = existing.getFamilyExpiresAt();
        Instant newExpiresAt = candidateExpiresAt.isAfter(familyExpiresAt) ? familyExpiresAt : candidateExpiresAt;

        RefreshToken newToken = new RefreshToken(
            user.getId(),
            existing.getFamilyId(),
            newHash,
            newExpiresAt,
            familyExpiresAt,
            truncate(userAgent, MAX_USER_AGENT_LENGTH),
            truncate(ipAddress, MAX_IP_ADDRESS_LENGTH)
        );

        RefreshToken savedNew = refreshTokenRepository.save(newToken);
        existing.markRotated(savedNew.getId(), now);

        String accessToken = jwtService.generateAccessToken(user);
        return new AuthResult(new AuthResponse(accessToken, UserSummary.from(user)), newRawToken);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = tokenCrypto.sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash)
            .ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), Instant.now(), "LOGOUT"));
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password.");
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    


}
