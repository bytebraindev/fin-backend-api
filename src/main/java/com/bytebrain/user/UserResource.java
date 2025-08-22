package com.bytebrain.user;

import com.bytebrain.api.dto.AuthDtos.UpdateProfileRequest;
import com.bytebrain.api.dto.AuthDtos.UserProfile;
import io.smallrye.mutiny.Uni;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Path("/user")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {

    @Inject
    SecurityIdentity identity;

    @Inject
    UserService userService;

    @GET
    @Path("/profile")
    @RolesAllowed("user")
    public Uni<UserProfile> getProfile() {
        UUID uid = UUID.fromString(identity.getPrincipal().getName());
        return userService.getProfile(uid);
    }

    @PUT
    @Path("/profile")
    @RolesAllowed("user")
    public Uni<UserProfile> updateProfile(UpdateProfileRequest req) {
        UUID uid = UUID.fromString(identity.getPrincipal().getName());
        return userService.updateProfile(uid, req);
    }
}
