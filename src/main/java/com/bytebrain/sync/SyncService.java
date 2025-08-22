package com.bytebrain.sync;

import com.bytebrain.api.dto.AuthDtos.SyncDownloadResponse;
import com.bytebrain.api.dto.AuthDtos.SyncUploadRequest;
import com.bytebrain.data.SyncSnapshotEntity;
import com.bytebrain.data.SyncSnapshotRepository;
import com.bytebrain.util.CryptoUtil;
import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;

import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@ApplicationScoped
public class SyncService {

    @Inject SyncSnapshotRepository snapshots;

    public Uni<Void> upload(UUID userId, SyncUploadRequest req) {
        byte[] data = Base64.getDecoder().decode(req.data());
        String sha = CryptoUtil.sha256Hex(data);
        if (!sha.equalsIgnoreCase(req.contentHash())) {
            return Uni.createFrom().failure(new BadRequestException("content_hash_mismatch"));
        }
        SyncSnapshotEntity e = new SyncSnapshotEntity();
        e.userId = userId;
        e.deviceId = req.deviceId();
        e.dataset = req.dataset();
        e.version = req.version();
        e.clock = req.clock();
        e.data = data;
        e.contentHash = req.contentHash();
        e.createdAt = Instant.now();

        return Panache.withTransaction(() -> snapshots.persist(e)).replaceWithVoid();
    }

    public Uni<SyncDownloadResponse> download(UUID userId, String deviceId, Long sinceVersion) {
        // For now return latest snapshot; future: filter by sinceVersion/changes
        return snapshots.findLatest(userId, deviceId, "all").map(e -> {
            if (e == null) return new SyncDownloadResponse(deviceId, "all", sinceVersion == null ? 0 : sinceVersion, Map.of(), "", "", Instant.now());
            String b64 = Base64.getEncoder().encodeToString(e.data);
            return new SyncDownloadResponse(deviceId, e.dataset, e.version, e.clock == null ? Map.of() : e.clock, b64, e.contentHash, e.createdAt);
        });
    }
}
