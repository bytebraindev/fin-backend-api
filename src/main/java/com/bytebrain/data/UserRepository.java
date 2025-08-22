package com.bytebrain.data;

import io.quarkus.hibernate.reactive.panache.ReactivePanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class UserRepository implements ReactivePanacheRepositoryBase<UserEntity, UUID> {
}

