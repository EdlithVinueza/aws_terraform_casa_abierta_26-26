package org.cloudlauncher.resource;

import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.cloudlauncher.entity.Deployment;
import org.cloudlauncher.entity.User;
import org.cloudlauncher.service.TerraformService;
import org.jboss.logging.Logger;

import java.io.File;
import java.util.List;

@Path("/api/admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class AdminResource {

    private static final Logger LOGGER = Logger.getLogger(AdminResource.class);

    @Inject
    TerraformService terraformService;

    // Middleware casero para chequear admin
    private Response checkAdmin(Long userId) {
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED).entity("Missing X-User-Id header").build();
        }
        User user = User.findById(userId);
        if (user == null || !user.isAdmin) {
            return Response.status(Response.Status.FORBIDDEN).entity("Requires admin privileges").build();
        }
        return null;
    }

    @GET
    @Path("/deployments")
    public Response getAllDeployments(@HeaderParam("X-User-Id") Long userId) {
        Response forbidden = checkAdmin(userId);
        if (forbidden != null) return forbidden;

        List<Deployment> deployments = Deployment.listAll();
        return Response.ok(deployments).build();
    }

    @POST
    @Path("/panic")
    @Transactional
    public Response panicButton(@HeaderParam("X-User-Id") Long userId) {
        Response forbidden = checkAdmin(userId);
        if (forbidden != null) return forbidden;

        LOGGER.warn("¡BOTÓN DEL PÁNICO ACTIVADO POR ADMIN " + userId + "!");
        List<Deployment> activeDeployments = Deployment.find("status in (?1, ?2)", "ACTIVE", "PROVISIONING").list();

        int count = 0;
        for (Deployment deployment : activeDeployments) {
            deployment.status = "DESTROYING";
            deployment.persist();
            
            new Thread(() -> {
                File workspace = terraformService.getWorkspace(deployment);
                boolean success = terraformService.runDestroy(workspace);
                updateStatus(deployment.id, success ? "DESTROYED" : "FAILED_DESTROY");
            }).start();
            
            count++;
        }

        return Response.ok("Se ha iniciado la destrucción de " + count + " despliegues activos.").build();
    }

    @Transactional
    void updateStatus(Long id, String status) {
        Deployment deployment = Deployment.findById(id);
        if (deployment != null) {
            deployment.status = status;
            deployment.persist();
        }
    }
}
