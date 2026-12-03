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
    String errorMessage,
    String skippedFiles,
    String languageStats,
    String analysisNotes
) {
    public AnalysisRunResponse(
            Long id,
            Long projectId,
            AnalysisStatus status,
            LocalDateTime startedAt,
            LocalDateTime completedAt,
            String errorMessage,
            String skippedFiles) {
        this(id, projectId, status, startedAt, completedAt, errorMessage, skippedFiles, null, null);
    }

    public static AnalysisRunResponse fromEntity(AnalysisRun entity) {
        return new AnalysisRunResponse(
            entity.getId(),
            entity.getProjectId(),
            entity.getStatus(),
            entity.getStartedAt(),
            entity.getCompletedAt(),
            entity.getErrorMessage(),
            entity.getSkippedFiles(),
            entity.getLanguageStats(),
            entity.getAnalysisNotes()
        );
    }
}
