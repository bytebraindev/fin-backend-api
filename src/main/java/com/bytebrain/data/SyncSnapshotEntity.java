package com.bytebrain.data;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "sync_snapshots")
public class SyncSnapshotEntity extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "user_id", nullable = false, columnDefinition = "uuid")
    public UUID userId;

    @Column(name = "device_id", nullable = false)
    public String deviceId;

    @Column(name = "dataset", nullable = false)
    public String dataset;

    @Column(name = "version", nullable = false)
    public long version;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "clock", columnDefinition = "jsonb")
    public Map<String, Long> clock;

    @Column(name = "data", nullable = false)
    public byte[] data;

    @Column(name = "content_hash", nullable = false)
    public String contentHash;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();
}

