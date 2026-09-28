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
        int criticalCount = (int) findings.stream().filter(f -> f.getSeverity().name().equals("CRITICAL")).count();
        int highCount = (int) findings.stream().filter(f -> f.getSeverity().name().equals("HIGH")).count();
        int medCount = (int) findings.stream().filter(f -> f.getSeverity().name().equals("MEDIUM")).count();

        String execSummary = String.format(
                "ModernizeX analyzed project '%s' and discovered %d API endpoints, %d business rules, and %d technical debt findings (%d Critical, %d High, %d Medium). " +
                        "The primary modernization objective is to eliminate controller-bound business logic, standardize validation DTOs, and establish contract compatibility.",
                projectName, endpoints.size(), rules.size(), findings.size(), criticalCount, highCount, medCount
        );

        String currentState = String.format(
                "Legacy monolithic design with %d endpoints. Controllers contain direct state transitions (e.g. approve/reject logic), untyped Map parameters, hardcoded approval thresholds ($1000.00), and ad-hoc error responses.",
                endpoints.size()
        );

        String targetState = "Clean layered Spring Boot architecture using Java 21 records, Jakarta Bean Validation (@Valid), RESTful DTO standards under /api/v1/expenses, and centralized @RestControllerAdvice exception handling.";

        StringBuilder risksSb = new StringBuilder();
        findings.forEach(f -> risksSb.append(String.format("- [%s] %s: %s\n", f.getSeverity(), f.getTitle(), f.getDescription())));
        String identifiedRisks = risksSb.toString();

        // DYNAMIC migration phases based on actual findings present
        List<String> dynamicPhases = new ArrayList<>();
        int phaseNo = 1;

        if (endpoints.size() > 0) {
            dynamicPhases.add(phaseNo++ + ". API Contract Standardization & OpenAPI Schema Generation (" + endpoints.size() + " endpoints discovered)");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Validation") || f.getTitle().contains("Map"))) {
            dynamicPhases.add(phaseNo++ + ". Standardize Request Binding: Replace Map payloads with strongly typed Java records & Bean Validation (@Valid)");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Controller") || f.getTitle().contains("Business Logic"))) {
            dynamicPhases.add(phaseNo++ + ". Decouple Controller Business Logic: Extract state transitions to transactional ExpenseService layer");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Threshold") || f.getTitle().contains("Hard-coded"))) {
            dynamicPhases.add(phaseNo++ + ". Externalize Business Rules & Configuration: Move $1000 threshold to application.properties");
        }

        if (findings.stream().anyMatch(f -> f.getTitle().contains("Error"))) {
            dynamicPhases.add(phaseNo++ + ". Unified Error Handling: Implement @RestControllerAdvice for consistent JSON error structures");
        }

        dynamicPhases.add(phaseNo++ + ". Deploy Modernized API Layer (/api/v1/expenses) & Execute Semantic Compatibility Test Suite");
        dynamicPhases.add(phaseNo++ + ". Decommission Legacy Endpoint (/legacy/expenses)");

        String migrationPhases = String.join("\n", dynamicPhases);

        String compatibilityRequirements = "All modern expense API endpoints must maintain 100% semantic equivalence for valid submissions, approval threshold enforcement, and immutability of approved expenses.";
        String testingRequirements = "Execute automated MockMvc REST controller slice tests, service unit tests, and live HTTP compatibility validation between ports 8081 and 8080.";
        String humanReviewItems = "Human review required for: 1) Hardcoded currency exchange rate (USD_TO_EUR_RATE), 2) Manager notification integration hooks.";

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
