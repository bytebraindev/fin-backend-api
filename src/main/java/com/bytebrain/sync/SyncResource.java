package com.bytebrain.sync;

import com.bytebrain.api.dto.AuthDtos.SyncDownloadResponse;
import com.bytebrain.api.dto.AuthDtos.SyncUploadRequest;
import io.smallrye.mutiny.Uni;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.inject.Inject;

@Path("/sync")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class SyncResource {

    @Inject
    SecurityIdentity identity;

    @Inject
    SyncService syncService;

    @POST
    @Path("/upload")
    @RolesAllowed("user")
    public Uni<Void> upload(SyncUploadRequest req) {
        UUID uid = UUID.fromString(identity.getPrincipal().getName());
        return syncService.upload(uid, req);
    }

    @GET
    @Path("/download")
    @RolesAllowed("user")
    public Uni<SyncDownloadResponse> download(@QueryParam("deviceId") String deviceId,
                                              @QueryParam("sinceVersion") Long sinceVersion) {
        UUID uid = UUID.fromString(identity.getPrincipal().getName());
        return syncService.download(uid, deviceId, sinceVersion);
    }
}
