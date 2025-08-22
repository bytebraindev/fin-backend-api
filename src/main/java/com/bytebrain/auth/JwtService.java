package com.bytebrain.auth;

import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.build.JwtClaimsBuilder;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

@ApplicationScoped
public class JwtService {
    public record Tokens(String accessToken, String refreshToken, long expiresInSeconds) {}

    public String issueAccessToken(String subject, Set<String> roles, Duration ttl) {
        Instant now = Instant.now();
        JwtClaimsBuilder builder = Jwt.claims()
                .issuer("fin-backend")
                .subject(subject)
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .groups(roles);
        return builder.sign();
    }
}

