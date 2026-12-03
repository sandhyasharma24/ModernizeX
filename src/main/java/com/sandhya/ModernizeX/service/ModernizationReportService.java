package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.ApiEndpoint;
import com.sandhya.ModernizeX.entity.BusinessRule;
import com.sandhya.ModernizeX.entity.Finding;
import com.sandhya.ModernizeX.entity.ModernizationReport;
import com.sandhya.ModernizeX.repository.ModernizationReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ModernizationReportService {

    private final ModernizationReportRepository reportRepository;

    public ModernizationReportService(ModernizationReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @Transactional
    public ModernizationReport generateReport(Long analysisRunId, String projectName,
                                               List<ApiEndpoint> endpoints,
                                               List<BusinessRule> rules,
                                               List<Finding> findings) {
        return generateReport(analysisRunId, projectName, endpoints, rules, findings, Map.of(), null);
    }

    @Transactional
    public ModernizationReport generateReport(Long analysisRunId, String projectName,
                                               List<ApiEndpoint> endpoints,
                                               List<BusinessRule> rules,
                                               List<Finding> findings,
                                               Map<String, Integer> languageCounts,
                                               String analysisNotes) {
        boolean hasJava = languageCounts == null || languageCounts.isEmpty() || languageCounts.getOrDefault("JAVA", 0) > 0;
        if (!hasJava) {
            String langSummary = languageCounts.entrySet().stream()
                    .map(e -> e.getKey() + " (" + e.getValue() + " files)")
                    .collect(Collectors.joining(", "));
            ModernizationReport report = ModernizationReport.builder()
                    .analysisRunId(analysisRunId)
                    .executiveSummary("ModernizeX inventoried project '" + projectName + "' and detected: "
                            + (langSummary.isBlank() ? "no recognized source files" : langSummary) + ". "
                            + (analysisNotes != null ? analysisNotes : "Language not yet supported for deep analysis."))
                    .currentState("Detected languages: " + (langSummary.isBlank() ? "None" : langSummary) + ".")
                    .targetState("Deep AST and contract analysis will be unlocked once language plugins (Tree-sitter) are enabled for the detected languages.")
                    .identifiedRisks("No Java sources present; deep Java AST findings were skipped.")
                    .migrationPhases("1. Review detected language inventory\n2. Enable language-specific AST analyzer plugin for deep contract & rule extraction")
                    .compatibilityRequirements("N/A for non-Java repositories.")
                    .testingRequirements("Configure target runtime tests once target language analyzer is available.")
                    .humanReviewItems("Confirm primary application entrypoints and language mix.")
                    .createdAt(LocalDateTime.now())
                    .build();
            return reportRepository.save(report);
        }

        int criticalCount = (int) findings.stream().filter(f -> f.getSeverity().name().equals("CRITICAL")).count();
        int highCount = (int) findings.stream().filter(f -> f.getSeverity().name().equals("HIGH")).count();
        int medCount = (int) findings.stream().filter(f -> f.getSeverity().name().equals("MEDIUM")).count();

        String execSummary = String.format(
                "ModernizeX analyzed project '%s' and discovered %d API endpoints, %d business rules, and %d technical debt findings (%d Critical, %d High, %d Medium). " +
                        "The primary modernization objective is to eliminate controller-bound business logic, standardize validation DTOs, and establish contract compatibility.",
                projectName, endpoints.size(), rules.size(), findings.size(), criticalCount, highCount, medCount
        );

        String currentState = String.format(
                "Analyzed codebase with %d discovered API endpoints and %d technical debt findings.",
                endpoints.size(), findings.size()
        );

        String targetState = "Clean layered Spring Boot architecture using Java 21 records, Jakarta Bean Validation (@Valid), RESTful DTO standards, and centralized @RestControllerAdvice exception handling.";

        StringBuilder risksSb = new StringBuilder();
        findings.forEach(f -> risksSb.append(String.format("- [%s] %s: %s%n", f.getSeverity(), f.getTitle(), f.getDescription())));
        String identifiedRisks = risksSb.isEmpty() ? "No major architectural risks flagged." : risksSb.toString();

        List<String> dynamicPhases = new ArrayList<>();
        int phaseNo = 1;

        if (!endpoints.isEmpty()) {
            dynamicPhases.add(phaseNo++ + ". API Contract Standardization & OpenAPI Schema Generation (" + endpoints.size() + " endpoints discovered)");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Validation") || f.getTitle().contains("Map"))) {
            dynamicPhases.add(phaseNo++ + ". Standardize Request Binding: Replace Map payloads with strongly typed Java records & Bean Validation (@Valid)");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Controller") || f.getTitle().contains("Business Logic"))) {
            dynamicPhases.add(phaseNo++ + ". Decouple Controller Business Logic: Extract state transitions to transactional Service layer");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Threshold") || f.getTitle().contains("Hard-coded"))) {
            dynamicPhases.add(phaseNo++ + ". Externalize Business Rules & Configuration to application properties");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Error"))) {
            dynamicPhases.add(phaseNo++ + ". Unified Error Handling: Implement @RestControllerAdvice for consistent JSON error structures");
        }

        dynamicPhases.add(phaseNo++ + ". Deploy Modernized API Layer & Execute Semantic Compatibility Test Suite");
        dynamicPhases.add(phaseNo++ + ". Decommission Legacy Endpoints");

        String migrationPhases = String.join("\n", dynamicPhases);

        String compatibilityRequirements = "All modernized API endpoints must maintain semantic equivalence for valid requests, validation errors, and state transitions.";
        String testingRequirements = "Execute automated MockMvc REST controller slice tests, service unit tests, and live HTTP compatibility validation.";
        String humanReviewItems = findings.isEmpty()
                ? "Review extracted endpoints and verify business logic coverage."
                : "Human review recommended for flagged configuration values, business thresholds, and external service hooks.";

        ModernizationReport report = ModernizationReport.builder()
                .analysisRunId(analysisRunId)
                .executiveSummary(execSummary)
                .currentState(currentState)
                .targetState(targetState)
                .identifiedRisks(identifiedRisks)
                .migrationPhases(migrationPhases)
                .compatibilityRequirements(compatibilityRequirements)
                .testingRequirements(testingRequirements)
                .humanReviewItems(humanReviewItems)
                .createdAt(LocalDateTime.now())
                .build();

        return reportRepository.save(report);
    }
}
