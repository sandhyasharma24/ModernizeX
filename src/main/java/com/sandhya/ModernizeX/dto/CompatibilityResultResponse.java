package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.CompatibilityResult;
import com.sandhya.ModernizeX.enums.CompatibilityStatus;

import java.time.LocalDateTime;

public record CompatibilityResultResponse(
    Long id,
    Long testCaseId,
    Long analysisRunId,
    Boolean passed,
    CompatibilityStatus status,
    Integer legacyStatus,
    Integer modernStatus,
    String differences,
    LocalDateTime executedAt
) {
    public static CompatibilityResultResponse fromEntity(CompatibilityResult entity) {
        return new CompatibilityResultResponse(
            entity.getId(),
            entity.getTestCaseId(),
            entity.getAnalysisRunId(),
            entity.getPassed(),
            entity.getStatus(),
            entity.getLegacyStatus(),
            entity.getModernStatus(),
            entity.getDifferences(),
            entity.getExecutedAt()
        );
    }
}
