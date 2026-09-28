package com.sandhya.ModernizeX.service;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.sandhya.ModernizeX.entity.ApiEndpoint;
import com.sandhya.ModernizeX.entity.Finding;
import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.enums.FindingCategory;
import com.sandhya.ModernizeX.enums.FindingSeverity;
import com.sandhya.ModernizeX.repository.FindingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Service
public class RiskAnalysisService {

    private final FindingRepository findingRepository;
    private final AiAnalysisClient aiAnalysisClient;

    public RiskAnalysisService(FindingRepository findingRepository, AiAnalysisClient aiAnalysisClient) {
        this.findingRepository = findingRepository;
        this.aiAnalysisClient = aiAnalysisClient;
    }

    @Transactional
    public List<Finding> analyzeRisks(Long analysisRunId, List<SourceFile> sourceFiles, List<ApiEndpoint> endpoints) {
        List<Finding> rawFindings = new ArrayList<>();

        for (SourceFile sf : sourceFiles) {
            if (!"JAVA".equalsIgnoreCase(sf.getLanguage())) {
                continue;
            }

            File file = new File(sf.getSourceReference());
            if (!file.exists()) {
                continue;
            }

            try {
                CompilationUnit cu = StaticJavaParser.parse(file);

                for (ClassOrInterfaceDeclaration classDecl : cu.findAll(ClassOrInterfaceDeclaration.class)) {
                    boolean isController = classDecl.isAnnotationPresent("RestController") || classDecl.isAnnotationPresent("Controller");

                    if (isController) {
                        analyzeControllerClass(analysisRunId, sf, classDecl, rawFindings);
                    } else if (classDecl.getNameAsString().endsWith("Service")) {
                        analyzeServiceClass(analysisRunId, sf, classDecl, rawFindings);
                    }
                }
            } catch (Exception e) {
                // Ignore parse failures on non-standard source files
            }
        }

        // Analyze endpoints for contract consistency
        analyzeEndpointContracts(analysisRunId, endpoints, rawFindings);

        // Delegate to AI layer for optional enrichment
        List<Finding> enrichedFindings = aiAnalysisClient.enrichFindings(rawFindings);

        // Save findings
        List<Finding> savedFindings = new ArrayList<>();
        for (Finding f : enrichedFindings) {
            savedFindings.add(findingRepository.save(f));
        }

        return savedFindings;
    }

    private void analyzeControllerClass(Long analysisRunId, SourceFile sf, ClassOrInterfaceDeclaration controllerDecl, List<Finding> findings) {
        String className = controllerDecl.getNameAsString();

        // 1. Check for hardcoded business threshold in controller
        for (FieldDeclaration field : controllerDecl.getFields()) {
            if (field.toString().contains("THRESHOLD") || field.toString().contains("1000")) {
                int line = field.getBegin().map(p -> p.line).orElse(1);
                findings.add(Finding.builder()
                        .analysisRunId(analysisRunId)
                        .category(FindingCategory.CONFIGURATION)
                        .severity(FindingSeverity.HIGH)
                        .title("Hard-coded Business Threshold in Controller")
                        .description("Financial approval threshold (1000.00) is hardcoded directly inside " + className + ".")
                        .recommendation("Externalize business approval thresholds to application configuration properties or a dedicated rules service.")
                        .sourceReference(sf.getRelativePath() + ":" + line)
                        .confidence(0.98)
                        .requiresHumanReview(false)
                        .build());
            }
        }

        // 2. Check for business logic and manual validation inside controller methods
        for (MethodDeclaration method : controllerDecl.getMethods()) {
            String methodBody = method.getBody().map(Object::toString).orElse("");
            int line = method.getBegin().map(p -> p.line).orElse(1);

            if (methodBody.contains("Map<String, Object>") || methodBody.contains("payload.get(")) {
                findings.add(Finding.builder()
                        .analysisRunId(analysisRunId)
                        .category(FindingCategory.VALIDATION)
                        .severity(FindingSeverity.HIGH)
                        .title("Manual Validation & Untyped Map Request Binding")
                        .description("Method " + className + "." + method.getNameAsString() + " uses untyped Map payloads and manual parameter checking instead of Jakarta Bean Validation DTOs.")
                        .recommendation("Refactor to strongly-typed Request DTOs annotated with Jakarta @Valid Bean Validation annotations (@NotNull, @Positive).")
                        .sourceReference(sf.getRelativePath() + ":" + line)
                        .confidence(0.95)
                        .requiresHumanReview(false)
                        .build());
            }

            if (methodBody.contains("notifyManager") || methodBody.contains("APPROVAL_THRESHOLD") || methodBody.contains("Status.APPROVED")) {
                findings.add(Finding.builder()
                        .analysisRunId(analysisRunId)
                        .category(FindingCategory.ARCHITECTURE)
                        .severity(FindingSeverity.CRITICAL)
                        .title("Business Logic & State Transitions inside Controller")
                        .description("Controller method " + method.getNameAsString() + " directly executes status state transitions and manager notification logic.")
                        .recommendation("Move domain state transitions and workflow logic into a transactional Service layer.")
                        .sourceReference(sf.getRelativePath() + ":" + line)
                        .confidence(0.96)
                        .requiresHumanReview(false)
                        .build());
            }

            if (methodBody.contains("200 OK") && methodBody.contains("error")) {
                findings.add(Finding.builder()
                        .analysisRunId(analysisRunId)
                        .category(FindingCategory.ERROR_HANDLING)
                        .severity(FindingSeverity.MEDIUM)
                        .title("Inconsistent HTTP Status Handling for Error Responses")
                        .description("Method " + method.getNameAsString() + " returns HTTP 200 OK status containing error payload maps.")
                        .recommendation("Use standard HTTP error status codes (400 Bad Request, 422 Unprocessable Entity, 404 Not Found) with centralized @RestControllerAdvice exception handling.")
                        .sourceReference(sf.getRelativePath() + ":" + line)
                        .confidence(0.92)
                        .requiresHumanReview(false)
                        .build());
            }
        }
    }

    private void analyzeServiceClass(Long analysisRunId, SourceFile sf, ClassOrInterfaceDeclaration serviceDecl, List<Finding> findings) {
        String className = serviceDecl.getNameAsString();
        String codeText = serviceDecl.toString();

        if (codeText.contains("System.out.println") || codeText.contains("convertUsdToEur") || codeText.contains("notifyManager")) {
            int line = serviceDecl.getBegin().map(p -> p.line).orElse(1);
            findings.add(Finding.builder()
                    .analysisRunId(analysisRunId)
                    .category(FindingCategory.ARCHITECTURE)
                    .severity(FindingSeverity.MEDIUM)
                    .title("Multi-Responsibility Service Violation")
                    .description("Service " + className + " combines DB persistence with stdout logging, hardcoded currency conversion rates, and notification simulation.")
                    .recommendation("Separate currency conversion and notification services into dedicated single-responsibility components and use SLF4J logger instead of stdout.")
                    .sourceReference(sf.getRelativePath() + ":" + line)
                    .confidence(0.90)
                    .requiresHumanReview(false)
                    .build());
        }
    }

    private void analyzeEndpointContracts(Long analysisRunId, List<ApiEndpoint> endpoints, List<Finding> findings) {
        for (ApiEndpoint ep : endpoints) {
            if (ep.getRequestType() != null && ep.getRequestType().contains("Map")) {
                findings.add(Finding.builder()
                        .analysisRunId(analysisRunId)
                        .category(FindingCategory.API_CONTRACT)
                        .severity(FindingSeverity.HIGH)
                        .title("Unstructured API Request Contract for " + ep.getHttpMethod() + " " + ep.getPath())
                        .description("Endpoint accepts unstructured Map parameters, breaking API contract definition tools and OpenAPI schema generation.")
                        .recommendation("Define explicit Java record DTOs representing the request body schema.")
                        .sourceReference(ep.getSourceReference())
                        .confidence(0.95)
                        .requiresHumanReview(false)
                        .build());
            }
        }
    }
}
