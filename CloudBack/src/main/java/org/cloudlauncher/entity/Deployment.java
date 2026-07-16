package org.cloudlauncher.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Entity
@Table(name = "deployments")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Deployment extends PanacheEntity {

    @ManyToOne
    public User user;

    public String repoUrl;              // URL del repositorio de GitHub (o null si es plantilla interna)

    public String deployType;           // "EC2" o "S3"

    public String publicUrl;            // IP pública (para EC2) o Endpoint de Website (para S3)

    public String instanceId;           // ID de la instancia en AWS EC2 (para destruirla)

    public String bucketName;           // Nombre del bucket en AWS S3 (para destruirlo)

    public String status;               // DEPLOYING, ACTIVE, DESTROYING, DESTROYED, FAILED

    public String workingDir;           // Carpeta local donde reside su estado de Terraform

    public LocalDateTime createdAt;     // creado en

    public LocalDateTime expiresAt;     // fecha/hora de expiracion (TTL)

    public LocalDateTime destroyedAt;   // destruido en
}
