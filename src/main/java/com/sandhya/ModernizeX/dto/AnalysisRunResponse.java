package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.AnalysisRun;
import com.sandhya.ModernizeX.enums.AnalysisStatus;

import java.time.LocalDateTime;

public record AnalysisRunResponse(
    Long id,
    Long projectId,
    AnalysisStatus status,
    LocalDateTime startedAt,
    LocalDateTime completedAt,
    String errorMessage
) {
    public static AnalysisRunResponse fromEntity(AnalysisRun entity) {
        return new AnalysisRunResponse(
            entity.getId(),
            entity.getProjectId(),
            entity.getStatus(),
            entity.getStartedAt(),
            entity.getCompletedAt(),
            entity.getErrorMessage()
        );
    }
}
