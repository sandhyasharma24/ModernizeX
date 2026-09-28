package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.ApiEndpoint;
import com.sandhya.ModernizeX.entity.Finding;
import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.enums.FindingCategory;
import com.sandhya.ModernizeX.repository.FindingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RiskAnalysisServiceTest {

    @Mock
    private FindingRepository findingRepository;

    @Mock
    private AiAnalysisClient aiAnalysisClient;

    @InjectMocks
    private RiskAnalysisService riskAnalysisService;

    @TempDir
    Path tempDir;

    @Test
    void analyzeRisks_shouldDetectHardcodedThresholdsAndManualValidation() throws IOException {
        Path javaFile = tempDir.resolve("LegacyController.java");
        String code = """
                package com.example;
                import org.springframework.web.bind.annotation.*;
                import java.util.Map;

                @RestController
                public class LegacyController {
                    private static final double APPROVAL_THRESHOLD = 1000.00;

                    @PostMapping("/expenses")
                    public Object createExpense(@RequestBody Map<String, Object> payload) {
                        if (payload.get("emp_id") == null) return "error";
                        return "ok";
                    }
                }
                """;
        Files.writeString(javaFile, code);

        SourceFile sf = SourceFile.builder()
                .id(1L)
                .analysisRunId(100L)
                .fileName("LegacyController.java")
                .relativePath("LegacyController.java")
                .language("JAVA")
                .sourceReference(javaFile.toString())
                .build();

        ApiEndpoint ep = ApiEndpoint.builder()
                .path("/expenses")
                .httpMethod("POST")
                .requestType("Map<String, Object>")
                .sourceReference("LegacyController.java:10")
                .build();

        when(aiAnalysisClient.enrichFindings(any())).thenAnswer(i -> i.getArgument(0));
        when(findingRepository.save(any(Finding.class))).thenAnswer(i -> i.getArgument(0));

        List<Finding> findings = riskAnalysisService.analyzeRisks(100L, List.of(sf), List.of(ep));

        assertThat(findings).isNotEmpty();
        assertThat(findings).extracting(Finding::getCategory)
                .contains(FindingCategory.CONFIGURATION, FindingCategory.VALIDATION, FindingCategory.API_CONTRACT);
    }
}
