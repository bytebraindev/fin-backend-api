package com.bytebrain.user;

import com.bytebrain.api.dto.AuthDtos.UpdateProfileRequest;
import com.bytebrain.api.dto.AuthDtos.UserProfile;
import com.bytebrain.data.UserEntity;
import com.bytebrain.data.UserRepository;
import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.UUID;

@ApplicationScoped
public class UserService {

    @Inject UserRepository users;

    public Uni<UserProfile> getProfile(UUID userId) {
        return users.findById(userId).map(u -> u == null ? null : toProfile(u));
    }

    public Uni<UserProfile> updateProfile(UUID userId, UpdateProfileRequest req) {
        return users.findById(userId).flatMap(u -> {
            if (u == null) return Uni.createFrom().nullItem();
            if (req.fullName() != null) u.fullName = req.fullName();
            if (req.profileImageUrl() != null) u.profileImageUrl = req.profileImageUrl();
            if (req.preferences() != null) u.preferences = req.preferences();
            return Panache.withTransaction(() -> users.persist(u)).replaceWith(toProfile(u));
        });
    }

    private static UserProfile toProfile(UserEntity u) {
        return new UserProfile(u.id, u.fullName, u.email, u.profileImageUrl, u.createdAt, u.lastLoginAt, u.isEmailVerified, u.preferences);
    }
}

