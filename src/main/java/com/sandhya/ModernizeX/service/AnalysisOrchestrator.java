package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.dto.AggregateReportResponse;
import com.sandhya.ModernizeX.dto.AnalysisRunResponse;
import com.sandhya.ModernizeX.dto.ApiEndpointResponse;
import com.sandhya.ModernizeX.dto.BusinessRuleResponse;
import com.sandhya.ModernizeX.dto.CompatibilityResultResponse;
import com.sandhya.ModernizeX.dto.FindingResponse;
import com.sandhya.ModernizeX.dto.ModernizationReportResponse;
import com.sandhya.ModernizeX.dto.ProjectResponse;
import com.sandhya.ModernizeX.entity.AnalysisRun;
import com.sandhya.ModernizeX.entity.ApiEndpoint;
import com.sandhya.ModernizeX.entity.BusinessRule;
import com.sandhya.ModernizeX.entity.CompatibilityResult;
import com.sandhya.ModernizeX.entity.Finding;
import com.sandhya.ModernizeX.entity.ModernizationReport;
import com.sandhya.ModernizeX.entity.SourceFile;

import com.sandhya.ModernizeX.enums.AnalysisStatus;
import com.sandhya.ModernizeX.exception.ResourceNotFoundException;
import com.sandhya.ModernizeX.repository.AnalysisRunRepository;
import com.sandhya.ModernizeX.repository.ApiEndpointRepository;
import com.sandhya.ModernizeX.repository.BusinessRuleRepository;
import com.sandhya.ModernizeX.repository.CompatibilityResultRepository;
import com.sandhya.ModernizeX.repository.FindingRepository;
import com.sandhya.ModernizeX.repository.ModernizationReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnalysisOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(AnalysisOrchestrator.class);

    private final ProjectService projectService;
    private final AnalysisRunRepository analysisRunRepository;
    private final SourceIngestionService sourceIngestionService;
    private final ContractExtractionService contractExtractionService;
    private final BusinessRuleExtractionService businessRuleExtractionService;
    private final RiskAnalysisService riskAnalysisService;
    private final ModernizationReportService modernizationReportService;
    private final CompatibilityValidationService compatibilityValidationService;

    private final ApiEndpointRepository apiEndpointRepository;
    private final BusinessRuleRepository businessRuleRepository;
    private final FindingRepository findingRepository;
    private final ModernizationReportRepository modernizationReportRepository;
    private final CompatibilityResultRepository compatibilityResultRepository;

    public AnalysisOrchestrator(
            ProjectService projectService,
            AnalysisRunRepository analysisRunRepository,
            SourceIngestionService sourceIngestionService,
            ContractExtractionService contractExtractionService,
            BusinessRuleExtractionService businessRuleExtractionService,
            RiskAnalysisService riskAnalysisService,
            ModernizationReportService modernizationReportService,
            CompatibilityValidationService compatibilityValidationService,
            ApiEndpointRepository apiEndpointRepository,
            BusinessRuleRepository businessRuleRepository,
            FindingRepository findingRepository,
            ModernizationReportRepository modernizationReportRepository,
            CompatibilityResultRepository compatibilityResultRepository) {
        this.projectService = projectService;
        this.analysisRunRepository = analysisRunRepository;
        this.sourceIngestionService = sourceIngestionService;
        this.contractExtractionService = contractExtractionService;
        this.businessRuleExtractionService = businessRuleExtractionService;
        this.riskAnalysisService = riskAnalysisService;
        this.modernizationReportService = modernizationReportService;
        this.compatibilityValidationService = compatibilityValidationService;
        this.apiEndpointRepository = apiEndpointRepository;
        this.businessRuleRepository = businessRuleRepository;
        this.findingRepository = findingRepository;
        this.modernizationReportRepository = modernizationReportRepository;
        this.compatibilityResultRepository = compatibilityResultRepository;
    }

    @Transactional
    public AnalysisRunResponse startAnalysisRun(Long projectId, String overrideSourceLocation) {
        ProjectResponse project = projectService.getProjectById(projectId);
        String targetSourceLocation = (overrideSourceLocation != null && !overrideSourceLocation.isBlank())
                ? overrideSourceLocation
                : project.sourceLocation();

        AnalysisRun run = AnalysisRun.builder()
                .projectId(projectId)
                .status(AnalysisStatus.RUNNING)
                .startedAt(LocalDateTime.now())
                .build();
        run = analysisRunRepository.save(run);

        log.info("Starting ModernizeX Pipeline Analysis Run ID {} for project '{}'", run.getId(), project.name());

        try {
            // Step 1: Ingestion
            log.info("[Run {}] Step 1/6: Source Ingestion from {}", run.getId(), targetSourceLocation);
            List<SourceFile> sourceFiles = sourceIngestionService.ingestSourceDirectory(run.getId(), targetSourceLocation);

            // Step 2: Contract Extraction
            log.info("[Run {}] Step 2/6: API Contract Extraction (AST Parsing)", run.getId());
            List<ApiEndpoint> endpoints = contractExtractionService.extractEndpointsFromSourceFiles(run.getId(), sourceFiles);

            // Step 3: Business Rule Extraction
            log.info("[Run {}] Step 3/6: Business Rule Extraction", run.getId());
            List<BusinessRule> rules = businessRuleExtractionService.extractBusinessRules(run.getId(), sourceFiles);

            // Step 4: Risk Analysis Findings
            log.info("[Run {}] Step 4/6: Risk Analysis Findings & Technical Debt Detection", run.getId());
            List<Finding> findings = riskAnalysisService.analyzeRisks(run.getId(), sourceFiles, endpoints);

            // Step 5: Modernization Report Generation
            log.info("[Run {}] Step 5/6: Dynamic Modernization Report Roadmap Generation", run.getId());
            ModernizationReport report = modernizationReportService.generateReport(run.getId(), project.name(), endpoints, rules, findings);

            // Step 6: Compatibility Test Execution
            log.info("[Run {}] Step 6/6: Live Semantic Compatibility Testing Execution", run.getId());
            compatibilityValidationService.runCompatibilityTests(run.getId());

            run.setStatus(AnalysisStatus.COMPLETED);
            run.setCompletedAt(LocalDateTime.now());
            log.info("Analysis Run ID {} completed successfully.", run.getId());
        } catch (Exception e) {
            log.error("Analysis Run ID {} failed: {}", run.getId(), e.getMessage(), e);
            run.setStatus(AnalysisStatus.FAILED);
            run.setCompletedAt(LocalDateTime.now());
            run.setErrorMessage(e.getMessage());
        }

        AnalysisRun updatedRun = analysisRunRepository.save(run);
        return AnalysisRunResponse.fromEntity(updatedRun);
    }

    @Transactional(readOnly = true)
    public AnalysisRunResponse getAnalysisRun(Long analysisId) {
        AnalysisRun run = analysisRunRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("Analysis run not found with id: " + analysisId));
        return AnalysisRunResponse.fromEntity(run);
    }

    @Transactional(readOnly = true)
    public List<ApiEndpointResponse> getEndpointsForAnalysis(Long analysisId) {
        return apiEndpointRepository.findByAnalysisRunId(analysisId).stream()
                .map(ApiEndpointResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BusinessRuleResponse> getBusinessRulesForAnalysis(Long analysisId) {
        return businessRuleRepository.findByAnalysisRunId(analysisId).stream()
                .map(BusinessRuleResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FindingResponse> getFindingsForAnalysis(Long analysisId) {
        return findingRepository.findByAnalysisRunId(analysisId).stream()
                .map(FindingResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public AggregateReportResponse getAggregateReport(Long analysisId) {
        AnalysisRun run = analysisRunRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("Analysis run not found with id: " + analysisId));

        ProjectResponse project = projectService.getProjectById(run.getProjectId());
        List<ApiEndpointResponse> endpoints = getEndpointsForAnalysis(analysisId);
        List<BusinessRuleResponse> rules = getBusinessRulesForAnalysis(analysisId);
        List<FindingResponse> findings = getFindingsForAnalysis(analysisId);

        List<CompatibilityResultResponse> compResults = compatibilityResultRepository.findByAnalysisRunId(analysisId).stream()
                .map(CompatibilityResultResponse::fromEntity)
                .toList();

        ModernizationReport report = modernizationReportRepository.findByAnalysisRunId(analysisId)
                .orElse(null);

        ModernizationReportResponse reportDto = (report != null) ? ModernizationReportResponse.fromEntity(report) : null;

        return new AggregateReportResponse(
                project,
                AnalysisRunResponse.fromEntity(run),
                endpoints,
                rules,
                findings,
                compResults,
                reportDto
        );
    }
}
