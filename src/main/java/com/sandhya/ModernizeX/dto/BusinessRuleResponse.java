package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.BusinessRule;

public record BusinessRuleResponse(
    Long id,
    Long analysisRunId,
    String title,
    String description,
    String sourceReference,
    Double confidence,
    Boolean requiresHumanReview
) {
    public static BusinessRuleResponse fromEntity(BusinessRule entity) {
        return new BusinessRuleResponse(
            entity.getId(),
            entity.getAnalysisRunId(),
            entity.getTitle(),
            entity.getDescription(),
            entity.getSourceReference(),
            entity.getConfidence(),
            entity.getRequiresHumanReview()
        );
    }
}
