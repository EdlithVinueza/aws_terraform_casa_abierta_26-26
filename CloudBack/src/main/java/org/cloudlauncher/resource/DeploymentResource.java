package org.cloudlauncher.resource;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Multi;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.cloudlauncher.entity.Deployment;
import org.cloudlauncher.entity.User;
import org.cloudlauncher.service.TerraformService;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

@Path("/api/deployments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class DeploymentResource {

    @Inject
    TerraformService terraformService;

    @ConfigProperty(name = "cloudlauncher.deployments.max-concurrent", defaultValue = "5")
    int maxConcurrent;

    @POST
    @Transactional
    public Response createDeployment(DeploymentRequest request) {
        // Validar usuario (normalmente a traves de JWT, aqui lo hacemos simple por el id)
        User user = User.findById(request.userId);
        if (user == null) {
            return Response.status(Response.Status.UNAUTHORIZED).entity("Usuario no encontrado").build();
        }

        // Chequear limite de despliegues activos
        long activeCount = Deployment.count("status", "ACTIVE");
        if (activeCount >= maxConcurrent) {
            return Response.status(Response.Status.TOO_MANY_REQUESTS)
                    .entity("Limite de despliegues maximos alcanzado (" + maxConcurrent + "). Intente mas tarde.")
                    .build();
        }

        Deployment deployment = new Deployment();
        deployment.user = user;
        deployment.repoUrl = request.repoUrl;
        deployment.deployType = request.deployType;
        
        if ("s3".equalsIgnoreCase(deployment.deployType)) {
            // Normalizar el nombre del usuario para que sea valido en S3 (lowercase, sin espacios/caracteres raros)
            String userNameClean = user.displayName.toLowerCase()
                    .replaceAll("[^a-z0-9]", "-")
                    .replaceAll("-+", "-")
                    .replaceAll("^-|-$", "");
            if (userNameClean.isEmpty()) {
                userNameClean = "user";
            }
            if (userNameClean.length() > 30) {
                userNameClean = userNameClean.substring(0, 30);
            }
            // Generar nombre de bucket con el nombre del visitante y un timestamp unico
            deployment.bucketName = "cloudlauncher-" + userNameClean + "-" + System.currentTimeMillis();
        }

        deployment.persist();

        // Preparar workspace asincronamente
        try {
            File workspace = terraformService.prepareWorkspace(deployment);
            // El despliegue real se dispara cuando el cliente se conecta al SSE, 
            // o lo podemos disparar aqui y guardar los logs. 
            // Para simplicidad en esta demo, el endpoint /logs/{id} iniciara el proceso.
            return Response.ok(deployment).build();
        } catch (Exception e) {
            deployment.status = "FAILED";
            deployment.persist();
            return Response.serverError().entity("Error preparando workspace: " + e.getMessage()).build();
        }
    }

    @GET
    @Path("/{id}/logs")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    public Multi<String> streamLogs(@PathParam("id") Long id) {
        Deployment deployment = Deployment.findById(id);
        if (deployment == null) {
            return Multi.createFrom().items("Error: Despliegue no encontrado");
        }
        
        File workspace = terraformService.getWorkspace(deployment);
        
        if (!workspace.exists()) {
             return Multi.createFrom().items("Error: Workspace no encontrado");
        }

        // Marcamos como aprovisionando
        updateDeploymentStatus(id, "PROVISIONING");

        return terraformService.runInitAndApply(deployment, workspace);
    }

    @Transactional
    void updateDeploymentStatus(Long id, String status) {
        Deployment deployment = Deployment.findById(id);
        if (deployment != null) {
            deployment.status = status;
            deployment.persist();
        }
    }

    @GET
    @Path("/active")
    public List<Deployment> getActiveDeployments() {
        return Deployment.list("status", "ACTIVE");
    }

    @GET
    @Path("/{id}")
    public Response getDeploymentById(@PathParam("id") Long id) {
        Deployment d = Deployment.findById(id);
        if (d == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(d).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response destroyDeployment(@PathParam("id") Long id) {
        Deployment deployment = Deployment.findById(id);
        if (deployment == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        File workspace = terraformService.getWorkspace(deployment);
        
        boolean destroyed = terraformService.runDestroy(workspace);
        if (destroyed) {
            deployment.status = "DESTROYED";
            deployment.persist();
            return Response.ok("Despliegue destruido").build();
        } else {
            return Response.serverError().entity("Error al destruir infraestructura").build();
        }
    }

    // DTO para la peticion de creacion
    public static class DeploymentRequest {
        public Long userId;
        public String repoUrl;
        public String deployType;
    }
}
