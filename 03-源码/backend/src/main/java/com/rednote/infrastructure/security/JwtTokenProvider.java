package com.rednote.infrastructure.security;

import com.rednote.domain.port.InfrastructurePorts.TokenProviderPort;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

@Component
public class JwtTokenProvider implements TokenProviderPort {

    private final SecretKey secretKey;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;

    public JwtTokenProvider(
            @Value("${rednote.jwt.secret}") String secret,
            @Value("${rednote.jwt.access-ttl-seconds:7200}") long accessTtlSeconds,
            @Value("${rednote.jwt.refresh-ttl-seconds:604800}") long refreshTtlSeconds) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTtlSeconds = accessTtlSeconds;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    @Override
    public TokenPair issueTokens(Long userId, String username, String role) {
        String access = buildToken(userId, username, role, "access", accessTtlSeconds);
        String refresh = buildToken(userId, username, role, "refresh", refreshTtlSeconds);
        return new TokenPair(access, refresh, accessTtlSeconds);
    }

    @Override
    public Optional<TokenClaims> parseAccessToken(String token) {
        return parseToken(token, "access");
    }

    @Override
    public Optional<TokenClaims> parseRefreshToken(String token) {
        return parseToken(token, "refresh");
    }

    private String buildToken(Long userId, String username, String role, String type, long ttlSeconds) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + ttlSeconds * 1000L);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .claim("type", type)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    private Optional<TokenClaims> parseToken(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!expectedType.equals(claims.get("type", String.class))) {
                return Optional.empty();
            }
            Long userId = Long.parseLong(claims.getSubject());
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);
            return Optional.of(new TokenClaims(userId, username, role));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
