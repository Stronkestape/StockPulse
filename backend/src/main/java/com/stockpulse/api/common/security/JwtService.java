package com.stockpulse.api.common.security;

import com.stockpulse.api.identity.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final JwtParser jwtParser;
    private final long accessTokenMinutes;

    public JwtService(
        @Value("${app.jwt.secret}") String secret,
        @Value("${app.jwt.access-token-minutes}") long accessTokenMinutes
    ) {
        if (accessTokenMinutes <= 0) {
            throw new IllegalArgumentException("app.jwt.access-token-minutes must be positive");
        }
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.jwtParser = Jwts.parser().verifyWith(this.secretKey).build();
        this.accessTokenMinutes = accessTokenMinutes;
    }

    public String generateAccessToken(User user) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("Persisted user with non-null id is required");
        }
        Instant now = Instant.now();
        Instant expiresAt = now.plus(Duration.ofMinutes(accessTokenMinutes));
        return Jwts.builder()
            .subject(String.valueOf(user.getId()))
            .claim("email", user.getEmail())
            .claim("adm", user.isGlobalAdmin())
            .claim("pv", user.getPermissionsVersion())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))
            .signWith(secretKey)
            .compact();
    }

    public Optional<AuthenticatedUser> parseAccessToken(String token) {
        try {
            Claims claims = jwtParser.parseSignedClaims(token).getPayload();
            if (claims.getExpiration() == null || claims.getSubject() == null) {
                return Optional.empty();
            }

            Long userId = Long.valueOf(claims.getSubject());
            String email = claims.get("email", String.class);
            Boolean globalAdmin = claims.get("adm", Boolean.class);
            Integer pv = claims.get("pv", Integer.class);
            if (email == null || email.isBlank() || globalAdmin == null || pv == null || pv < 1) {
                return Optional.empty();
            }

            return Optional.of(new AuthenticatedUser(userId, email, globalAdmin, pv));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
