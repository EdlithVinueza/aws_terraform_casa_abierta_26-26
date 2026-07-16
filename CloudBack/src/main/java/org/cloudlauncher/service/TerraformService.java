package org.cloudlauncher.service;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.subscription.MultiEmitter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.cloudlauncher.entity.Deployment;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class TerraformService {

    private static final Logger LOGGER = Logger.getLogger(TerraformService.class);

    @Inject
    FileProvisionerService fileProvisionerService;

    @ConfigProperty(name = "cloudlauncher.terraform.base-dir", defaultValue = "./deployments")
    String baseDir;

    @ConfigProperty(name = "cloudlauncher.ttl-minutes", defaultValue = "10")
    int ttlMinutes;

    @ConfigProperty(name = "cloudlauncher.aws.region", defaultValue = "us-east-1")
    String awsRegion;

    @ConfigProperty(name = "cloudlauncher.aws.instance-type", defaultValue = "t2.micro")
    String instanceType;

    // Mapa para almacenar los emisores activos y permitir cancelar o monitorizar logs
    private final Map<Long, MultiEmitter<? super String>> activeEmitters = new ConcurrentHashMap<>();

    /**
     * Obtiene la ruta del espacio de trabajo para un despliegue.
     */
    public File getWorkspace(Deployment deployment) {
        String deployFolder = "deploy_" + deployment.id;
        return new File(baseDir, deployFolder);
    }

    /**
     * Prepara la carpeta de trabajo temporal y copia los archivos de Terraform (.tf) necesarios.
     */
    public File prepareWorkspace(Deployment deployment) throws IOException {
        File workspace = getWorkspace(deployment);
        
        if (!workspace.exists()) {
            workspace.mkdirs();
        }

        LOGGER.info("Preparando espacio de trabajo de Terraform en: " + workspace.getAbsolutePath());

        // Copiar los archivos de la carpeta de recursos de Quarkus al espacio de trabajo
        String subfolder = "s3".equalsIgnoreCase(deployment.deployType) ? "s3" : "ec2";
        String resourcePath = "terraform/" + subfolder;

        List<String> filesToCopy = new ArrayList<>();
        filesToCopy.add("main.tf");
        filesToCopy.add("variables.tf");
        filesToCopy.add("outputs.tf");
        if ("ec2".equalsIgnoreCase(deployment.deployType)) {
            filesToCopy.add("user_data.sh.tftpl");
        }

        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        for (String fileName : filesToCopy) {
            String fullResourcePath = resourcePath + "/" + fileName;
            try (InputStream is = classLoader.getResourceAsStream(fullResourcePath)) {
                if (is == null) {
                    throw new FileNotFoundException("No se encontro el recurso de Terraform en el classpath: " + fullResourcePath);
                }
                Path targetPath = workspace.toPath().resolve(fileName);
                Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        }

        // Escribir el archivo terraform.tfvars con las variables específicas
        writeTfVars(deployment, workspace);

        return workspace;
    }

    /**
     * Escribe las variables de despliegue en un archivo terraform.tfvars.
     */
    private void writeTfVars(Deployment deployment, File workspace) throws IOException {
        File tfvarsFile = new File(workspace, "terraform.tfvars");
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(tfvarsFile), StandardCharsets.UTF_8))) {
            writer.println("# Generado automaticamente por CloudLauncher");
            writer.println("aws_region = \"" + awsRegion + "\"");
            writer.println("user_email = \"" + deployment.user.email + "\"");
            writer.println("user_name = \"" + deployment.user.displayName + "\"");

            String finalRepoUrl = deployment.repoUrl;
            if (finalRepoUrl != null && finalRepoUrl.startsWith("template:")) {
                // Mapear al repositorio verificado del usuario
                finalRepoUrl = "https://github.com/JSquinatoa/static-web.git";
            }

            if ("s3".equalsIgnoreCase(deployment.deployType)) {
                writer.println("bucket_name = \"" + deployment.bucketName + "\"");
                writer.println("github_repo_url = \"" + finalRepoUrl + "\"");
            } else {
                writer.println("github_repo_url = \"" + finalRepoUrl + "\"");
                writer.println("deployment_name = \"" + "deploy-" + deployment.id + "\"");
                writer.println("instance_type = \"" + instanceType + "\"");
            }
        }
    }

    /**
     * Ejecuta terraform init y terraform apply de forma asincrona, enviando los logs a traves de un Multi (SSE).
     */
    public Multi<String> runInitAndApply(Deployment deployment, File workspace) {
        return Multi.createFrom().emitter(emitter -> {
            activeEmitters.put(deployment.id, emitter);
            
            new Thread(() -> {
                try {
                    emitter.emit("[CloudLauncher] ===== INICIANDO INICIALIZACION DE TERRAFORM =====");
                    boolean initSuccess = runProcess(workspace, emitter, "terraform", "init", "-no-color");
                    if (!initSuccess) {
                        emitter.emit("[CloudLauncher] ❌ Error en terraform init. Abortando despliegue.");
                        updateDeploymentStatus(deployment.id, "FAILED");
                        emitter.complete();
                        return;
                    }

                    emitter.emit("[CloudLauncher] ===== APROVISIONANDO INFRAESTRUCTURA EN AWS (APPLY) =====");
                    emitter.emit("[CloudLauncher] Nota: Esto puede tardar entre 30s (S3) y 2 minutos (EC2)...");
                    
                    boolean applySuccess = runProcess(workspace, emitter, "terraform", "apply", "-auto-approve", "-no-color");
                    if (applySuccess) {
                        emitter.emit("[CloudLauncher] 🎉 ¡Despliegue de infraestructura completado con exito!");
                        
                        // Si es S3, la sincronización se realiza dentro del propio apply de Terraform mediante local-exec
                        if ("s3".equalsIgnoreCase(deployment.deployType)) {
                            emitter.emit("[CloudLauncher] ===== APROVISIONANDO ARCHIVOS WEB EN S3 =====");
                            emitter.emit("[CloudLauncher] 📂 Archivos web subidos y sincronizados dinámicamente mediante Terraform local-exec.");
                        }

                        emitter.emit("[CloudLauncher] ===== DETALLES DE SALIDA =====");
                        // Emitir las variables finales (outputs) de Terraform
                        runProcess(workspace, emitter, "terraform", "output", "-no-color");
                        
                        // Finalizar el despliegue de forma sincrona antes de cerrar el SSE
                        finalizeDeployment(deployment.id, workspace);
                    } else {
                        emitter.emit("[CloudLauncher] ❌ Error en terraform apply. Despliegue fallido.");
                        updateDeploymentStatus(deployment.id, "FAILED");
                    }
                } catch (Exception e) {
                    LOGGER.error("Excepcion al ejecutar Terraform para el deployment " + deployment.id, e);
                    emitter.emit("[CloudLauncher] ❌ Error critico en el servidor: " + e.getMessage());
                    updateDeploymentStatus(deployment.id, "FAILED");
                } finally {
                    activeEmitters.remove(deployment.id);
                    emitter.complete();
                }
            }).start();
        });
    }

    /**
     * Ejecuta terraform destroy en la carpeta de trabajo indicada. Retorna true si es exitoso.
     */
    public boolean runDestroy(File workspace) {
        LOGGER.info("Ejecutando terraform destroy en: " + workspace.getAbsolutePath());
        if (!workspace.exists()) {
            LOGGER.warn("El espacio de trabajo no existe: " + workspace.getAbsolutePath() + ". Asumiendo destruido.");
            return true;
        }
        try {
            // Asegurarse de heredar el PATH del sistema para encontrar el binario terraform
            ProcessBuilder pb = new ProcessBuilder("terraform", "destroy", "-auto-approve", "-no-color");
            pb.directory(workspace);
            pb.redirectErrorStream(true);
            pb.environment().putAll(System.getenv());

            Process process = pb.start();

            // Leer salida para evitar bloqueos
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    LOGGER.debug("[Terraform Destroy] " + line);
                }
            }

            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            LOGGER.error("Error al ejecutar terraform destroy en " + workspace.getAbsolutePath(), e);
            return false;
        }
    }

    /**
     * Parsea la salida JSON de los outputs de Terraform en la carpeta dada.
     */
    public String getOutputValue(File workspace, String outputKey) {
        try {
            ProcessBuilder pb = new ProcessBuilder("terraform", "output", "-raw", outputKey);
            pb.directory(workspace);
            pb.environment().putAll(System.getenv());
            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String result = reader.readLine();
                if (result != null) {
                    return result.trim();
                }
            }
            process.waitFor();
        } catch (Exception e) {
            LOGGER.error("Error al leer el output " + outputKey + " en " + workspace.getAbsolutePath(), e);
        }
        return null;
    }

    /**
     * Ejecuta un proceso de sistema y redirige su stdout linea por linea al SSE emitter de Mutiny.
     */
    private boolean runProcess(File workingDir, MultiEmitter<? super String> emitter, String... command) {
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(workingDir);
            pb.redirectErrorStream(true);
            
            // Heredar variables de entorno para que Terraform encuentre el AWS CLI y credenciales
            pb.environment().putAll(System.getenv());

            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    emitter.emit(line);
                }
            }

            return process.waitFor() == 0;
        } catch (Exception e) {
            emitter.emit("[CloudLauncher] Exception running process: " + e.getMessage());
            return false;
        }
    }

    @Transactional
    public void updateDeploymentStatus(Long id, String status) {
        Deployment d = Deployment.findById(id);
        if (d != null) {
            d.status = status;
            d.persist();
        }
    }

    @Transactional
    public void finalizeDeployment(Long id, File workspace) {
        Deployment deployment = Deployment.findById(id);
        if (deployment != null) {
            if ("FAILED".equals(deployment.status)) {
                return;
            }
            if ("s3".equalsIgnoreCase(deployment.deployType)) {
                String websiteUrl = getOutputValue(workspace, "website_url");
                deployment.publicUrl = websiteUrl != null ? websiteUrl : "http://" + deployment.bucketName + ".s3-website.us-east-1.amazonaws.com";
            } else {
                String ip = getOutputValue(workspace, "public_ip");
                deployment.publicUrl = ip != null ? "http://" + ip : "URL no disponible";
            }
            deployment.status = "ACTIVE";
            deployment.expiresAt = LocalDateTime.now().plusMinutes(ttlMinutes);
            deployment.persist();
            LOGGER.info("Despliegue ID " + id + " finalizado exitosamente y marcado como ACTIVE.");
        }
    }
}
