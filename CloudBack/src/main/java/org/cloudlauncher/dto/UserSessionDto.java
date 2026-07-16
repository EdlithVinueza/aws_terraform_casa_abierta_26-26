package org.cloudlauncher.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSessionDto {
    private Long id;
    private String displayName;
    private String email;
    private boolean isAdmin;
    private LocalDateTime createdAt;
}
