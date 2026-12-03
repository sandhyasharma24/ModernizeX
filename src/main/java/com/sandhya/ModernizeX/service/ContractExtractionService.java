package com.sandhya.ModernizeX.service;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;
import com.sandhya.ModernizeX.entity.ApiEndpoint;
import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.repository.ApiEndpointRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ContractExtractionService {

    private static final Logger log = LoggerFactory.getLogger(ContractExtractionService.class);

    public record ExtractionResult(List<ApiEndpoint> endpoints, List<String> skippedFiles) {}

    private final ApiEndpointRepository apiEndpointRepository;

    public ContractExtractionService(ApiEndpointRepository apiEndpointRepository) {
        this.apiEndpointRepository = apiEndpointRepository;
    }

    @Transactional
    public List<ApiEndpoint> extractEndpointsFromSourceFiles(Long analysisRunId, List<SourceFile> sourceFiles) {
        return extractEndpointsWithReport(analysisRunId, sourceFiles).endpoints();
    }

    @Transactional
    public ExtractionResult extractEndpointsWithReport(Long analysisRunId, List<SourceFile> sourceFiles) {
        List<ApiEndpoint> extractedEndpoints = new ArrayList<>();
        List<String> skippedFiles = new ArrayList<>();

        for (SourceFile sf : sourceFiles) {
            if (!"JAVA".equalsIgnoreCase(sf.getLanguage())) {
                continue;
            }

            File file = new File(sf.getSourceReference());
            if (!file.exists()) {
                log.warn("[Run {}] Skipping missing Java source file '{}'", analysisRunId, sf.getRelativePath());
                skippedFiles.add(sf.getRelativePath() + " (file missing)");
                continue;
            }

            try {
                CompilationUnit cu = StaticJavaParser.parse(file);
                for (ClassOrInterfaceDeclaration classDecl : cu.findAll(ClassOrInterfaceDeclaration.class)) {
                    if (!isController(classDecl)) {
                        continue;
                    }

                    String basePath = getBasePath(classDecl);
                    String className = classDecl.getNameAsString();

                    for (MethodDeclaration method : classDecl.getMethods()) {
                        extractMethodEndpoints(analysisRunId, sf, className, basePath, method, extractedEndpoints);
                    }
                }
            } catch (FileNotFoundException e) {
                log.warn("[Run {}] Could not open Java file '{}': {}", analysisRunId, sf.getRelativePath(), e.getMessage());
                skippedFiles.add(sf.getRelativePath() + " (unreadable: " + e.getMessage() + ")");
            } catch (Exception e) {
                log.warn("[Run {}] Failed to parse Java file '{}': {}", analysisRunId, sf.getRelativePath(), e.getMessage());
                skippedFiles.add(sf.getRelativePath() + " (parse error: " + summarizeReason(e) + ")");
            }
        }

        return new ExtractionResult(extractedEndpoints, skippedFiles);
    }

    private String summarizeReason(Exception e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            return e.getClass().getSimpleName();
        }
        String firstLine = msg.lines().findFirst().orElse(msg).trim();
        return firstLine.length() > 140 ? firstLine.substring(0, 140) + "..." : firstLine;
    }

    private boolean isController(ClassOrInterfaceDeclaration classDecl) {
        return classDecl.isAnnotationPresent("RestController") || classDecl.isAnnotationPresent("Controller");
    }

    private String getBasePath(ClassOrInterfaceDeclaration classDecl) {
        Optional<AnnotationExpr> reqMap = classDecl.getAnnotationByName("RequestMapping");
        if (reqMap.isPresent()) {
            return extractPathFromAnnotation(reqMap.get());
        }
        return "";
    }

    private void extractMethodEndpoints(Long analysisRunId, SourceFile sf, String className, String basePath,
                                       MethodDeclaration method, List<ApiEndpoint> resultList) {
        String[] mappingAnnotations = {"GetMapping", "PostMapping", "PutMapping", "DeleteMapping", "PatchMapping", "RequestMapping"};

        for (String annName : mappingAnnotations) {
            Optional<AnnotationExpr> annOpt = method.getAnnotationByName(annName);
            if (annOpt.isPresent()) {
                AnnotationExpr ann = annOpt.get();
                String httpMethod = deriveHttpMethod(annName, ann);
                String subPath = extractPathFromAnnotation(ann);
                String fullPath = combinePaths(basePath, subPath);

                String requestType = method.getParameters().stream()
                        .map(p -> p.getTypeAsString() + " " + p.getNameAsString())
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("none");

                String responseType = method.getTypeAsString();
                int lineNo = method.getBegin().map(p -> p.line).orElse(1);
                String sourceRef = sf.getRelativePath() + ":" + lineNo;

                ApiEndpoint endpoint = ApiEndpoint.builder()
                        .analysisRunId(analysisRunId)
                        .path(fullPath)
                        .httpMethod(httpMethod)
                        .controllerClass(className)
                        .methodName(method.getNameAsString())
                        .requestType(requestType)
                        .responseType(responseType)
                        .sourceReference(sourceRef)
                        .build();

                resultList.add(apiEndpointRepository.save(endpoint));
            }
        }
    }

    private String deriveHttpMethod(String annotationName, AnnotationExpr annotation) {
        return switch (annotationName) {
            case "GetMapping" -> "GET";
            case "PostMapping" -> "POST";
            case "PutMapping" -> "PUT";
            case "DeleteMapping" -> "DELETE";
            case "PatchMapping" -> "PATCH";
            case "RequestMapping" -> extractHttpMethodFromRequestMapping(annotation);
            default -> "GET";
        };
    }

    private String extractHttpMethodFromRequestMapping(AnnotationExpr annotation) {
        if (annotation.isNormalAnnotationExpr()) {
            NormalAnnotationExpr norm = annotation.asNormalAnnotationExpr();
            for (MemberValuePair pair : norm.getPairs()) {
                if ("method".equals(pair.getNameAsString())) {
                    return pair.getValue().toString().replace("RequestMethod.", "");
                }
            }
        }
        return "GET";
    }

    private String extractPathFromAnnotation(AnnotationExpr annotation) {
        if (annotation.isSingleMemberAnnotationExpr()) {
            SingleMemberAnnotationExpr single = annotation.asSingleMemberAnnotationExpr();
            return cleanPathValue(single.getMemberValue().toString());
        } else if (annotation.isNormalAnnotationExpr()) {
            NormalAnnotationExpr norm = annotation.asNormalAnnotationExpr();
            for (MemberValuePair pair : norm.getPairs()) {
                if ("value".equals(pair.getNameAsString()) || "path".equals(pair.getNameAsString())) {
                    return cleanPathValue(pair.getValue().toString());
                }
            }
        }
        return "";
    }

    private String cleanPathValue(String raw) {
        String clean = raw.replaceAll("[\"']", "").trim();
        if (!clean.isEmpty() && !clean.startsWith("/")) {
            clean = "/" + clean;
        }
        return clean;
    }

    private String combinePaths(String base, String sub) {
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        if (!sub.isEmpty() && !sub.startsWith("/")) sub = "/" + sub;
        String combined = base + sub;
        return combined.isEmpty() ? "/" : combined;
    }
}
