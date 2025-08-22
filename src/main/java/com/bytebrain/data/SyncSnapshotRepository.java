package com.bytebrain.data;

import io.quarkus.hibernate.reactive.panache.ReactivePanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class SyncSnapshotRepository implements ReactivePanacheRepositoryBase<SyncSnapshotEntity, Long> {
    public Uni<SyncSnapshotEntity> findLatest(UUID userId, String deviceId, String dataset) {
        return find("userId = ?1 and deviceId = ?2 and dataset = ?3 order by version desc",
                userId, deviceId, dataset).firstResult();
    }
}

