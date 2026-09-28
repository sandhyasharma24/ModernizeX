package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.BusinessRule;
import com.sandhya.ModernizeX.entity.Finding;

import java.util.List;

public interface AiAnalysisClient {

    /**
     * Optional AI enrichment for extracted business rules.
     * Must gracefully fall back to original rules if AI is offline or key is missing.
     */
    List<BusinessRule> enrichBusinessRules(List<BusinessRule> rules);

    /**
     * Optional AI enrichment for risk findings and modernization recommendations.
     * Must gracefully fall back to original findings if AI is offline or key is missing.
     */
    List<Finding> enrichFindings(List<Finding> findings);

    /**
     * Returns true if active AI provider credentials are configured.
     */
    boolean isAiAvailable();
}
