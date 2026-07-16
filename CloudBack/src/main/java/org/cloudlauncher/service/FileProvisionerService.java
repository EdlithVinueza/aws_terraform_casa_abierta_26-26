package org.cloudlauncher.service;

import jakarta.enterprise.context.ApplicationScoped;
import org.cloudlauncher.entity.Deployment;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@ApplicationScoped
public class FileProvisionerService {

    private static final Logger LOGGER = Logger.getLogger(FileProvisionerService.class);

    @ConfigProperty(name = "cloudlauncher.aws.region", defaultValue = "us-east-1")
    String awsRegion;

    /**
     * Sincroniza los archivos al bucket S3. Puede ser descargando desde GitHub
     * o usando una plantilla local.
     */
    public boolean provisionS3Bucket(Deployment deployment) {
        if (!"s3".equalsIgnoreCase(deployment.deployType)) {
            return true; // Solo aplica para S3
        }

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("cloudlauncher_s3_" + deployment.id);
            LOGGER.info("Directorio temporal creado para S3 sync: " + tempDir.toAbsolutePath());

            if (deployment.repoUrl != null && deployment.repoUrl.startsWith("template:")) {
                // Es una plantilla local (ej. template:portfolio)
                String templateName = deployment.repoUrl.split(":")[1];
                copyLocalTemplate(templateName, tempDir);
            } else {
                // Es un repositorio de GitHub
                downloadAndExtractGitHubRepo(deployment.repoUrl, tempDir);
            }

            // Ejecutar aws s3 sync
            LOGGER.info("Ejecutando aws s3 sync hacia el bucket: " + deployment.bucketName);
            boolean syncSuccess = runAwsS3Sync(tempDir, deployment.bucketName);

            if (syncSuccess) {
                LOGGER.info("Archivos sincronizados exitosamente a S3.");
            } else {
                LOGGER.error("Fallo la sincronizacion a S3.");
            }
            return syncSuccess;

        } catch (Exception e) {
            LOGGER.error("Error aprovisionando archivos para S3", e);
            return false;
        } finally {
            if (tempDir != null) {
                deleteDirectoryRecursively(tempDir);
                LOGGER.info("Directorio temporal eliminado: " + tempDir.toAbsolutePath());
            }
        }
    }

    private void copyLocalTemplate(String templateName, Path targetDir) throws IOException {
        LOGGER.info("Copiando plantilla local: " + templateName);
        String resourcePath = "templates/" + templateName + "/index.html";
        
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new FileNotFoundException("Plantilla no encontrada en classpath: " + resourcePath);
            }
            Files.copy(is, targetDir.resolve("index.html"), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void downloadAndExtractGitHubRepo(String githubUrl, Path targetDir) throws Exception {
        // Convertir https://github.com/user/repo a https://github.com/user/repo/archive/refs/heads/main.zip
        // Asumimos estructura simple. Para mayor robustez podria probar 'main' y si falla 'master'
        String zipUrl = githubUrl.endsWith("/") ? githubUrl : githubUrl + "/";
        zipUrl = zipUrl + "archive/refs/heads/main.zip";
        
        LOGGER.info("Descargando repositorio como ZIP desde: " + zipUrl);

        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(zipUrl)).GET().build();
        
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        
        if (response.statusCode() != 200) {
            // Intentar con master si main falla
            zipUrl = githubUrl.endsWith("/") ? githubUrl : githubUrl + "/";
            zipUrl = zipUrl + "archive/refs/heads/master.zip";
            LOGGER.info("Intento fallido, probando con master: " + zipUrl);
            request = HttpRequest.newBuilder().uri(URI.create(zipUrl)).GET().build();
            response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            
            if (response.statusCode() != 200) {
                throw new IOException("No se pudo descargar el repositorio ZIP de GitHub. HTTP " + response.statusCode());
            }
        }

        // Descomprimir el ZIP
        unzip(response.body(), targetDir);
        
        // Normalmente GitHub comprime los repos dentro de una carpeta padre (ej. repo-main/)
        // Movemos el contenido un nivel arriba si esto sucede.
        flattenDirectory(targetDir);
    }

    private void unzip(InputStream zipIs, Path targetDir) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(zipIs)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path newPath = zipSlipProtect(entry, targetDir);
                if (entry.isDirectory()) {
                    Files.createDirectories(newPath);
                } else {
                    if (newPath.getParent() != null) {
                        Files.createDirectories(newPath.getParent());
                    }
                    Files.copy(zis, newPath, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private Path zipSlipProtect(ZipEntry entry, Path targetDir) throws IOException {
        Path targetDirResolved = targetDir.resolve(entry.getName()).normalize();
        if (!targetDirResolved.startsWith(targetDir)) {
            throw new IOException("Intento de Zip Slip detectado: " + entry.getName());
        }
        return targetDirResolved;
    }

    private void flattenDirectory(Path targetDir) throws IOException {
        File[] files = targetDir.toFile().listFiles();
        if (files != null && files.length == 1 && files[0].isDirectory()) {
            File parentDir = files[0];
            File[] subFiles = parentDir.listFiles();
            if (subFiles != null) {
                for (File subFile : subFiles) {
                    Files.move(subFile.toPath(), targetDir.resolve(subFile.getName()), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Files.delete(parentDir.toPath());
        }
    }

    private boolean runAwsS3Sync(Path sourceDir, String bucketName) {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "aws", "s3", "sync", sourceDir.toAbsolutePath().toString(), "s3://" + bucketName,
                    "--region", awsRegion,
                    "--no-progress" // Evita mucha salida innecesaria
            );
            pb.redirectErrorStream(true);
            pb.environment().putAll(System.getenv()); // Hereda credenciales de AWS
            
            Process process = pb.start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    LOGGER.debug("[AWS S3 SYNC] " + line);
                }
            }
            
            return process.waitFor() == 0;
        } catch (Exception e) {
            LOGGER.error("Excepcion ejecutando aws s3 sync", e);
            return false;
        }
    }

    private void deleteDirectoryRecursively(Path pathToBeDeleted) {
        try {
            if (Files.exists(pathToBeDeleted)) {
                Files.walk(pathToBeDeleted)
                        .sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
            }
        } catch (IOException e) {
            LOGGER.warn("No se pudo eliminar el directorio temporal " + pathToBeDeleted, e);
        }
    }
}
