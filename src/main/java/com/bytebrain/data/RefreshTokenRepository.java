package com.bytebrain.data;

import io.quarkus.hibernate.reactive.panache.ReactivePanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Instant;
import java.util.UUID;

@ApplicationScoped
public class RefreshTokenRepository implements ReactivePanacheRepositoryBase<RefreshTokenEntity, UUID> {
    public Uni<RefreshTokenEntity> findActiveByHash(String tokenHash) {
        return find("tokenHash = ?1 and revoked = false and expiresAt > ?2", tokenHash, Instant.now())
                .firstResult();
    }
}

