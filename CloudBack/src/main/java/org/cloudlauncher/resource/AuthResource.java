package org.cloudlauncher.resource;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.cloudlauncher.dto.LoginRequest;
import org.cloudlauncher.dto.UserSessionDto;
import org.cloudlauncher.entity.User;
import org.cloudlauncher.util.PasswordHasher;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;

@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    private static final Logger LOGGER = Logger.getLogger(AuthResource.class);

    @POST
    @Path("/login")
    @Transactional
    public Response login(LoginRequest request) {
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("El correo electrónico es requerido")
                    .build();
        }

        String email = request.getEmail().trim().toLowerCase();

        // 1. Caso Administrador
        if ("admin@casabierta.com".equals(email)) {
            User admin = User.find("email", "admin@casabierta.com").firstResult();
            if (admin == null || request.getPassword() == null || 
                    !PasswordHasher.verify(request.getPassword(), admin.getPasswordHash())) {
                LOGGER.warn("Intento de login fallido para el Administrador.");
                return Response.status(Response.Status.UNAUTHORIZED)
                        .entity("Contraseña de administrador incorrecta")
                        .build();
            }
            
            LOGGER.info("Administrador ha iniciado sesión correctamente.");
            return Response.ok(toSessionDto(admin)).build();
        }

        // 2. Caso Visitante Regular
        if (request.getDisplayName() == null || request.getDisplayName().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("El nombre es requerido para los visitantes")
                    .build();
        }

        String name = request.getDisplayName().trim();

        // Buscar si el usuario ya existe por email
        User user = User.find("email", email).firstResult();

        if (user == null) {
            LOGGER.info("Registrando nuevo visitante: " + name + " (" + email + ")");
            user = User.builder()
                    .displayName(name)
                    .email(email)
                    .isAdmin(false)
                    .createdAt(LocalDateTime.now())
                    .build();
            user.persist();
        } else {
            // Actualizar nombre por si cambió en esta sesión
            user.displayName = name;
            LOGGER.info("Visitante existente ingresó: " + name + " (" + email + ")");
        }

        return Response.ok(toSessionDto(user)).build();
    }

    @GET
    @Path("/me")
    public Response getProfile(@HeaderParam("X-User-Id") Long userId) {
        if (userId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity("No has iniciado sesión (X-User-Id faltante)")
                    .build();
        }

        User user = User.findById(userId);
        if (user == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity("Usuario no encontrado")
                    .build();
        }

        return Response.ok(toSessionDto(user)).build();
    }

    @POST
    @Path("/logout")
    public Response logout() {
        return Response.ok("Sesión cerrada con éxito").build();
    }

    private UserSessionDto toSessionDto(User user) {
        return UserSessionDto.builder()
                .id(user.id)
                .displayName(user.displayName)
                .email(user.email)
                .isAdmin(user.isAdmin)
                .createdAt(user.createdAt)
                .build();
    }
}
