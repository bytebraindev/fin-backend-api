package com.bytebrain.auth;

import com.bytebrain.api.dto.AuthDtos.*;
import com.bytebrain.config.AuthConfig;
import com.bytebrain.data.RefreshTokenEntity;
import com.bytebrain.data.RefreshTokenRepository;
import com.bytebrain.data.UserEntity;
import com.bytebrain.data.UserRepository;
import com.bytebrain.util.CryptoUtil;
import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@ApplicationScoped
public class AuthService {

    @Inject UserRepository users;
    @Inject RefreshTokenRepository tokens;
    @Inject JwtService jwtService;
    @Inject AuthConfig authConfig;

    public Uni<AuthResponse> signup(SignupRequest req) {
        String email = req.email().trim().toLowerCase();
        return users.find("email", email).firstResult().flatMap(existing -> {
            if (existing != null) {
                return Uni.createFrom().item(new AuthResponse(false, "email_already_exists", null, null, null, 0));
            }
            UserEntity u = new UserEntity();
            u.id = UUID.randomUUID();
            u.fullName = req.fullName();
            u.email = email;
            u.passwordHash = CryptoUtil.bcrypt(req.password());
            u.isEmailVerified = false;
            u.preferences = Map.of();

            String refreshToken = CryptoUtil.randomTokenUrlSafe(32);
            String refreshHash = CryptoUtil.sha256Hex(refreshToken);
            Duration atTtl = Duration.parse(authConfig.accessTokenTtl());
            Duration rtTtl = Duration.parse(authConfig.refreshTokenTtl());
            String access = jwtService.issueAccessToken(u.id.toString(), Set.of("user"), atTtl);

            RefreshTokenEntity rte = new RefreshTokenEntity();
            rte.id = UUID.randomUUID();
            rte.userId = u.id;
            rte.tokenHash = refreshHash;
            rte.expiresAt = Instant.now().plus(rtTtl);

            return Panache.withTransaction(() -> users.persist(u)
                    .flatMap(v -> tokens.persist(rte)))
                    .replaceWith(new AuthResponse(true, null, toProfile(u), access, refreshToken, atTtl.toSeconds()));
        });
    }

    public Uni<AuthResponse> login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        return users.find("email", email).firstResult().flatMap(u -> {
            if (u == null || !CryptoUtil.bcryptVerify(req.password(), u.passwordHash)) {
                return Uni.createFrom().item(new AuthResponse(false, "invalid_credentials", null, null, null, 0));
            }
            u.lastLoginAt = Instant.now();
            String refreshToken = CryptoUtil.randomTokenUrlSafe(32);
            String refreshHash = CryptoUtil.sha256Hex(refreshToken);
            Duration atTtl = Duration.parse(authConfig.accessTokenTtl());
            Duration rtTtl = Duration.parse(authConfig.refreshTokenTtl());
            String access = jwtService.issueAccessToken(u.id.toString(), Set.of("user"), atTtl);

            RefreshTokenEntity rte = new RefreshTokenEntity();
            rte.id = UUID.randomUUID();
            rte.userId = u.id;
            rte.tokenHash = refreshHash;
            rte.expiresAt = Instant.now().plus(rtTtl);

            return Panache.withTransaction(() -> users.persist(u)
                    .flatMap(v -> tokens.persist(rte)))
                    .replaceWith(new AuthResponse(true, null, toProfile(u), access, refreshToken, atTtl.toSeconds()));
        });
    }

    public Uni<AuthResponse> refresh(RefreshRequest req) {
        String provided = req.refreshToken();
        String hash = CryptoUtil.sha256Hex(provided);
        return tokens.findActiveByHash(hash).flatMap(rte -> {
            if (rte == null) {
                return Uni.createFrom().item(new AuthResponse(false, "invalid_refresh", null, null, null, 0));
            }
            return users.findById(rte.userId).flatMap(u -> {
                if (u == null) {
                    return Uni.createFrom().item(new AuthResponse(false, "invalid_refresh", null, null, null, 0));
                }
                // rotate
                rte.revoked = true;
                String newRefresh = CryptoUtil.randomTokenUrlSafe(32);
                String newHash = CryptoUtil.sha256Hex(newRefresh);
                Duration atTtl = Duration.parse(authConfig.accessTokenTtl());
                Duration rtTtl = Duration.parse(authConfig.refreshTokenTtl());
                String access = jwtService.issueAccessToken(u.id.toString(), Set.of("user"), atTtl);

                RefreshTokenEntity next = new RefreshTokenEntity();
                next.id = UUID.randomUUID();
                next.userId = u.id;
                next.tokenHash = newHash;
                next.expiresAt = Instant.now().plus(rtTtl);

                return Panache.withTransaction(() -> tokens.persist(rte).flatMap(v -> tokens.persist(next)))
                        .replaceWith(new AuthResponse(true, null, toProfile(u), access, newRefresh, atTtl.toSeconds()));
            });
        });
    }

    public Uni<Boolean> logout(UUID userId, String refreshToken) {
        String hash = CryptoUtil.sha256Hex(refreshToken);
        return tokens.find("userId = ?1 and tokenHash = ?2 and revoked = false", userId, hash)
                .firstResult()
                .flatMap(rte -> rte == null ? Uni.createFrom().item(false)
                        : Panache.withTransaction(() -> {
                            rte.revoked = true;
                            return tokens.persist(rte).replaceWith(true);
                        }));
    }

    private static UserProfile toProfile(UserEntity u) {
        return new UserProfile(u.id, u.fullName, u.email, u.profileImageUrl, u.createdAt, u.lastLoginAt, u.isEmailVerified, u.preferences);
    }
}

