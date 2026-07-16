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
public class DatabaseSeeder {

    private static final Logger LOGGER = Logger.getLogger(DatabaseSeeder.class);

    @Transactional
    public void onStart(@Observes StartupEvent ev) {
        LOGGER.info("Verificando existencia de datos iniciales en la base de datos...");

        // Buscar si existe el administrador
        User admin = User.find("email", "admin@casabierta.com").firstResult();

        if (admin == null) {
            LOGGER.info("Creando usuario administrador inicial (admin@casabierta.com)...");
            
            User newAdmin = User.builder()
                    .displayName("Administrador")
                    .email("admin@casabierta.com")
                    .passwordHash(PasswordHasher.hash("CasaAbierta2026!"))
                    .isAdmin(true)
                    .createdAt(LocalDateTime.now())
                    .build();

            newAdmin.persist();
            LOGGER.info("Usuario administrador creado con éxito.");
        } else {
            LOGGER.info("Usuario administrador ya existe en la base de datos.");
        }
    }
}
