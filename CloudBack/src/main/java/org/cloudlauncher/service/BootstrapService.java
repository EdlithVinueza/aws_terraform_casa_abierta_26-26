package org.cloudlauncher.service;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import org.cloudlauncher.entity.User;
import org.cloudlauncher.util.PasswordHasher;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;

@ApplicationScoped
public class BootstrapService {

    private static final Logger LOGGER = Logger.getLogger(BootstrapService.class);

    @Transactional
    void onStart(@Observes StartupEvent ev) {
        User admin = User.find("email", "admin@casabierta.com").firstResult();
        if (admin == null) {
            LOGGER.info("Inicializando usuario administrador por defecto...");
            admin = new User();
            admin.email = "admin@casabierta.com";
            admin.createdAt = LocalDateTime.now();
        } else {
            LOGGER.info("Actualizando credenciales del administrador existente...");
        }
        
        admin.displayName = "Administrador";
        admin.isAdmin = true;
        admin.passwordHash = PasswordHasher.hash("CasaAbierta2026!");
        admin.persist();
        LOGGER.info("Usuario administrador configurado exitosamente.");
    }
}
