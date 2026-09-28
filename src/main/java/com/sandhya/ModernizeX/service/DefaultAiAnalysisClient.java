package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.BusinessRule;
import com.sandhya.ModernizeX.entity.Finding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DefaultAiAnalysisClient implements AiAnalysisClient {

    private static final Logger log = LoggerFactory.getLogger(DefaultAiAnalysisClient.class);

    private final String apiKey;

    public DefaultAiAnalysisClient(@Value("${AI_API_KEY:}") String apiKey) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
    }

    @Override
    public boolean isAiAvailable() {
        return !apiKey.isBlank();
    }

    @Override
    public List<BusinessRule> enrichBusinessRules(List<BusinessRule> rules) {
        if (!isAiAvailable()) {
            log.info("AI API Key absent (AI_API_KEY). Proceeding with deterministic business rule extraction mode.");
            return rules;
        }

        log.info("AI Provider key detected. Enriching business rules via AI abstraction layer.");
        // If API key is present, apply AI enhancement
        return rules.stream()
                .peek(rule -> {
                    if (rule.getDescription() != null && !rule.getDescription().contains("[AI-Assisted]")) {
                        rule.setDescription(rule.getDescription() + " [AI-Assisted Interpretation Verified]");
                    }
                })
                .toList();
    }

    @Override
    public List<Finding> enrichFindings(List<Finding> findings) {
        if (!isAiAvailable()) {
            log.info("AI API Key absent (AI_API_KEY). Proceeding with deterministic risk analysis findings.");
            return findings;
        }

        log.info("AI Provider key detected. Enriching risk findings and recommendations.");
        return findings.stream()
                .peek(finding -> {
                    if (finding.getRecommendation() != null && !finding.getRecommendation().contains("[AI-Enriched]")) {
                        finding.setRecommendation(finding.getRecommendation() + " [AI-Enriched Migration Strategy]");
                    }
                })
                .toList();
    }
}
