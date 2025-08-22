package com.bytebrain.auth;

import com.bytebrain.api.dto.AuthDtos.*;
import io.smallrye.mutiny.Uni;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import org.eclipse.microprofile.jwt.JsonWebToken;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.Instant;
import java.util.UUID;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject AuthService authService;
    @Inject SecurityIdentity identity;
    @Inject JsonWebToken jwt;
    @Inject JWTParser jwtParser;

    @POST
    @Path("/signup")
    @PermitAll
    public Uni<Response> signup(SignupRequest req) {
        return authService.signup(req)
                .map(resp -> resp.success() ? Response.ok(resp).build() : Response.status(Response.Status.CONFLICT).entity(resp).build());
    }

    @POST
    @Path("/login")
    @PermitAll
    public Uni<Response> login(LoginRequest req) {
        return authService.login(req)
                .map(resp -> resp.success() ? Response.ok(resp).build() : Response.status(Response.Status.UNAUTHORIZED).entity(resp).build());
    }

    @POST
    @Path("/refresh")
    @PermitAll
    public Uni<Response> refresh(RefreshRequest req) {
        return authService.refresh(req)
                .map(resp -> resp.success() ? Response.ok(resp).build() : Response.status(Response.Status.UNAUTHORIZED).entity(resp).build());
    }

    public record LogoutRequest(String refreshToken) {}

    @POST
    @Path("/logout")
    @RolesAllowed("user")
    public Uni<Response> logout(LogoutRequest body) {
        UUID userId = UUID.fromString(identity.getPrincipal().getName());
        if (body == null || body.refreshToken() == null) {
            return Uni.createFrom().item(Response.status(Response.Status.BAD_REQUEST).entity("missing_refresh_token").build());
        }
        return authService.logout(userId, body.refreshToken())
                .map(done -> done ? Response.noContent().build() : Response.status(Response.Status.NOT_FOUND).build());
    }

    @POST
    @Path("/verify-token")
    @RolesAllowed("user")
    public Uni<TokenValidationResponse> verifyToken() {
        Instant exp = jwt.getExpirationTime() == null ? null : Instant.ofEpochSecond(jwt.getExpirationTime());
        return Uni.createFrom().item(new TokenValidationResponse(true, exp, null));
    }
}
