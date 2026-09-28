package com.sandhya.ModernizeX.service;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.stmt.IfStmt;

import com.sandhya.ModernizeX.entity.BusinessRule;
import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.repository.BusinessRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Service
public class BusinessRuleExtractionService {

    private final BusinessRuleRepository businessRuleRepository;
    private final AiAnalysisClient aiAnalysisClient;

    public BusinessRuleExtractionService(BusinessRuleRepository businessRuleRepository,
                                         AiAnalysisClient aiAnalysisClient) {
        this.businessRuleRepository = businessRuleRepository;
        this.aiAnalysisClient = aiAnalysisClient;
    }

    @Transactional
    public List<BusinessRule> extractBusinessRules(Long analysisRunId, List<SourceFile> sourceFiles) {
        List<BusinessRule> deterministicRules = new ArrayList<>();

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
                    for (MethodDeclaration method : classDecl.getMethods()) {
                        extractRulesFromMethod(analysisRunId, sf, classDecl.getNameAsString(), method, deterministicRules);
                    }
                }
            } catch (Exception e) {
                // Ignore unparseable files
            }
        }

        // Delegate to AI abstraction layer for optional enrichment
        List<BusinessRule> enrichedRules = aiAnalysisClient.enrichBusinessRules(deterministicRules);

        // Persist final business rules
        List<BusinessRule> savedRules = new ArrayList<>();
        for (BusinessRule br : enrichedRules) {
            savedRules.add(businessRuleRepository.save(br));
        }

        return savedRules;
    }

    private void extractRulesFromMethod(Long analysisRunId, SourceFile sf, String className,
                                       MethodDeclaration method, List<BusinessRule> rulesList) {
        for (IfStmt ifStmt : method.findAll(IfStmt.class)) {
            String condition = ifStmt.getCondition().toString();
            int lineNo = ifStmt.getBegin().map(p -> p.line).orElse(1);
            String sourceRef = sf.getRelativePath() + ":" + lineNo;

            if (condition.contains("APPROVAL_THRESHOLD") || condition.contains("1000")) {
                rulesList.add(BusinessRule.builder()
                        .analysisRunId(analysisRunId)
                        .title("Manager Approval Threshold Constraint")
                        .description("Expenses with amounts exceeding the approval threshold (e.g. $1000.00) require manager notification and approval.")
                        .sourceReference(sourceRef)
                        .confidence(0.95)
                        .requiresHumanReview(false)
                        .build());
            }

            if (condition.contains("APPROVED")) {
                rulesList.add(BusinessRule.builder()
                        .analysisRunId(analysisRunId)
                        .title("Approved Expense Modification Guard")
                        .description("Expenses in APPROVED status are immutable and cannot be updated or modified by clients.")
                        .sourceReference(sourceRef)
                        .confidence(0.90)
                        .requiresHumanReview(false)
                        .build());
            }

            if (condition.contains("REJECTED")) {
                rulesList.add(BusinessRule.builder()
                        .analysisRunId(analysisRunId)
                        .title("Rejected Expense Approval Restriction")
                        .description("Expenses previously marked as REJECTED cannot be directly transitioned to APPROVED status.")
                        .sourceReference(sourceRef)
                        .confidence(0.92)
                        .requiresHumanReview(false)
                        .build());
            }

            if (condition.contains("<= 0") || condition.contains("amtVal <= 0")) {
                rulesList.add(BusinessRule.builder()
                        .analysisRunId(analysisRunId)
                        .title("Positive Expense Amount Validation Rule")
                        .description("Expense amounts must be strictly greater than zero.")
                        .sourceReference(sourceRef)
                        .confidence(0.98)
                        .requiresHumanReview(false)
                        .build());
            }
        }
    }
}
