package org.cloudlauncher.service;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.cloudlauncher.entity.Deployment;
import org.jboss.logging.Logger;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class CleanupScheduler {

    private static final Logger LOGGER = Logger.getLogger(CleanupScheduler.class);

    @Inject
    TerraformService terraformService;

    // Se ejecuta cada 2 minutos
    @Scheduled(every = "2m")
    @Transactional
    void checkAndDestroyExpiredDeployments() {
        LOGGER.info("Iniciando tarea de limpieza de despliegues expirados...");
        LocalDateTime now = LocalDateTime.now();

        // Buscar todos los despliegues activos cuya fecha de expiracion ya paso
        List<Deployment> expiredDeployments = Deployment.find("status = ?1 and expiresAt < ?2", "ACTIVE", now).list();

        for (Deployment deployment : expiredDeployments) {
            LOGGER.info("Despliegue expirado detectado: ID " + deployment.id + ". Iniciando autodestruccion.");
            
            // Marcar como en proceso de destruccion
            deployment.status = "DESTROYING";
            deployment.persist();
            
            // Iniciar la destruccion asincronamente para no bloquear el scheduler
            new Thread(() -> {
                File workspace = terraformService.getWorkspace(deployment);
                
                boolean success = terraformService.runDestroy(workspace);
                
                // Actualizar el estado despues de intentar la destruccion
                updateStatus(deployment.id, success ? "DESTROYED" : "FAILED_DESTROY");
            }).start();
        }
    }

    @Transactional
    void updateStatus(Long id, String status) {
        Deployment deployment = Deployment.findById(id);
        if (deployment != null) {
            deployment.status = status;
            deployment.persist();
            if ("DESTROYED".equals(status)) {
                LOGGER.info("Despliegue ID " + id + " destruido exitosamente.");
            } else {
                LOGGER.error("Fallo al destruir el despliegue ID " + id);
            }
        }
    }
}
