package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.Project;
import com.sandhya.ModernizeX.enums.SourceType;

import java.time.LocalDateTime;

public record ProjectResponse(
    Long id,
    String name,
    String description,
    SourceType sourceType,
    String sourceLocation,
    String sourceBranch,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public ProjectResponse(
            Long id,
            String name,
            String description,
            SourceType sourceType,
            String sourceLocation,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this(id, name, description, sourceType, sourceLocation, null, createdAt, updatedAt);
    }

    public static ProjectResponse fromEntity(Project project) {
        return new ProjectResponse(
            project.getId(),
            project.getName(),
            project.getDescription(),
            project.getSourceType(),
            project.getSourceLocation(),
            project.getSourceBranch(),
            project.getCreatedAt(),
            project.getUpdatedAt()
        );
    }
}
