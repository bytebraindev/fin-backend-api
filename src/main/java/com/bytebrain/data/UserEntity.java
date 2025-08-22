package com.bytebrain.data;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity extends PanacheEntityBase {
    @Id
    @Column(columnDefinition = "uuid")
    public UUID id;

    @Column(name = "full_name", nullable = false)
    public String fullName;

    @Column(name = "email", nullable = false, unique = true)
    public String email;

    @Column(name = "password_hash", nullable = false)
    public String passwordHash;

    @Column(name = "is_email_verified", nullable = false)
    public boolean isEmailVerified = false;

    @Column(name = "profile_image_url")
    public String profileImageUrl;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "preferences", columnDefinition = "jsonb", nullable = false)
    public Map<String, Object> preferences = Map.of();

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "last_login_at")
    public Instant lastLoginAt;
}

