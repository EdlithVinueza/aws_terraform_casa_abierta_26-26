package org.cloudlauncher.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends PanacheEntity {
    
    public String displayName;     // Nombre del visitante
    
    public String email;           // Correo electrónico
    
    public String passwordHash;    // Contraseña cifrada (solo para admins)
    
    public LocalDateTime createdAt; // Creado en
    
    public boolean isAdmin;         // si es admin
}
