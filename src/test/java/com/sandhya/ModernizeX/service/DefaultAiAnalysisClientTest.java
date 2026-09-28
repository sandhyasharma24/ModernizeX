package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.BusinessRule;
import com.sandhya.ModernizeX.entity.Finding;
import com.sandhya.ModernizeX.enums.FindingCategory;
import com.sandhya.ModernizeX.enums.FindingSeverity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultAiAnalysisClientTest {

    @Test
    void isAiAvailable_whenKeyIsAbsent_shouldReturnFalse() {
        DefaultAiAnalysisClient client = new DefaultAiAnalysisClient("");
        assertThat(client.isAiAvailable()).isFalse();
    }

    @Test
    void enrichBusinessRules_whenAiIsAbsent_shouldReturnOriginalRulesUnmodified() {
        DefaultAiAnalysisClient client = new DefaultAiAnalysisClient("");
        BusinessRule rule = BusinessRule.builder()
                .title("Threshold Rule")
                .description("Amount > $1000 requires approval")
                .build();

        List<BusinessRule> result = client.enrichBusinessRules(List.of(rule));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDescription()).isEqualTo("Amount > $1000 requires approval");
    }

    @Test
    void enrichFindings_whenAiIsAbsent_shouldReturnOriginalFindingsUnmodified() {
        DefaultAiAnalysisClient client = new DefaultAiAnalysisClient("");
        Finding finding = Finding.builder()
                .category(FindingCategory.CONFIGURATION)
                .severity(FindingSeverity.HIGH)
                .title("Hardcoded Threshold")
                .recommendation("Externalize property")
                .build();

        List<Finding> result = client.enrichFindings(List.of(finding));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRecommendation()).isEqualTo("Externalize property");
    }
}
