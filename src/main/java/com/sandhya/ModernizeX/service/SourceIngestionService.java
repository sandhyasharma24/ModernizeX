package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.config.SourceIngestionProperties;
import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.repository.SourceFileRepository;
import com.sandhya.ModernizeX.service.source.LocalDirectoryProvider;
import com.sandhya.ModernizeX.service.source.ResolvedSource;
import com.sandhya.ModernizeX.service.source.SourceProvider;
import com.sandhya.ModernizeX.service.source.SourceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

@Service
public class SourceIngestionService {

    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(
            ".java", ".properties", ".xml", ".sql", ".yml", ".yaml", ".md"
    );

    public record IngestionOutcome(
            List<SourceFile> sourceFiles,
            Map<String, Integer> languageCounts,
            String sourceKind
    ) {}

    private final SourceFileRepository sourceFileRepository;
    private final List<SourceProvider> sourceProviders;
    private final SourceIngestionProperties properties;

    public SourceIngestionService(SourceFileRepository sourceFileRepository) {
        this(sourceFileRepository, List.of(new LocalDirectoryProvider()), new SourceIngestionProperties());
    }

    @Autowired
    public SourceIngestionService(
            SourceFileRepository sourceFileRepository,
            List<SourceProvider> sourceProviders,
            SourceIngestionProperties properties) {
        this.sourceFileRepository = sourceFileRepository;
        this.sourceProviders = (sourceProviders != null && !sourceProviders.isEmpty())
                ? sourceProviders
                : List.of(new LocalDirectoryProvider());
        this.properties = (properties != null) ? properties : new SourceIngestionProperties();
    }

    public ResolvedSource resolveSource(SourceRequest request) {
        if (request == null || request.sourceLocation() == null || request.sourceLocation().isBlank()) {
            throw new IllegalArgumentException("Source location cannot be blank");
        }
        String location = request.sourceLocation().trim();
        for (SourceProvider provider : sourceProviders) {
            if (provider.supports(location)) {
                return provider.resolve(request);
            }
        }
        throw new IllegalArgumentException("No source provider supports location: " + location);
    }

    @Transactional
    public List<SourceFile> ingestSourceDirectory(Long analysisRunId, String sourceLocation) {
        try (ResolvedSource resolved = resolveSource(new SourceRequest(null, analysisRunId, sourceLocation, null, null))) {
            return ingestResolvedDirectory(analysisRunId, resolved.rootDirectory(), resolved.sourceKind()).sourceFiles();
        }
    }

    @Transactional
    public IngestionOutcome ingestResolvedDirectory(Long analysisRunId, Path baseDirPath, String sourceKind) {
        if (baseDirPath == null || !Files.exists(baseDirPath) || !Files.isDirectory(baseDirPath)) {
            throw new IllegalArgumentException("Invalid source directory: " + baseDirPath);
        }

        File baseDir = baseDirPath.toFile();
        String canonicalBasePath;
        try {
            canonicalBasePath = baseDir.getCanonicalPath();
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to resolve canonical path for: " + baseDirPath, e);
        }

        List<SourceFile> ingestedFiles = new ArrayList<>();
        Map<String, Integer> languageCounts = new TreeMap<>();
        AtomicInteger totalFileCount = new AtomicInteger(0);
        AtomicLong totalSizeBytes = new AtomicLong(0);

        try (Stream<Path> pathStream = Files.walk(baseDirPath)) {
            pathStream.forEach(path -> {
                Path relPath = baseDirPath.relativize(path);
                if (relPath.getNameCount() > 0 && ".git".equals(relPath.getName(0).toString())) {
                    return;
                }

                if (Files.isSymbolicLink(path)) {
                    throw new SecurityException("Symbolic links are not allowed in analyzed sources: " + relPath);
                }

                if (!Files.isRegularFile(path)) {
                    return;
                }

                File file = path.toFile();
                String canonicalFilePath;
                try {
                    canonicalFilePath = file.getCanonicalPath();
                } catch (IOException e) {
                    return;
                }

                if (!canonicalFilePath.startsWith(canonicalBasePath)) {
                    throw new SecurityException("Path traversal attempt detected: " + file.getPath());
                }

                int count = totalFileCount.incrementAndGet();
                if (count > properties.getMaxFileCount()) {
                    throw new IllegalArgumentException(
                            "Source exceeds maximum file count limit (" + properties.getMaxFileCount() + ").");
                }

                long fileSize = file.length();
                if (fileSize > properties.getMaxFileSizeBytes()) {
                    return; // Skip oversized individual files
                }

                long accumulated = totalSizeBytes.addAndGet(fileSize);
                if (accumulated > properties.getMaxRepoSizeBytes()) {
                    throw new IllegalArgumentException(
                            "Source exceeds maximum repository size limit ("
                                    + (properties.getMaxRepoSizeBytes() / (1024 * 1024)) + " MB).");
                }

                String fileName = file.getName();
                String extension = getFileExtension(fileName);
                String detectedLanguage = detectLanguage(extension);
                if (!"OTHER".equals(detectedLanguage)) {
                    languageCounts.merge(detectedLanguage, 1, Integer::sum);
                }

                if (!SUPPORTED_EXTENSIONS.contains(extension)) {
                    return;
                }

                String relativePath = canonicalFilePath.substring(canonicalBasePath.length()).replace('\\', '/');
                if (relativePath.startsWith("/")) {
                    relativePath = relativePath.substring(1);
                }

                SourceFile sourceFile = SourceFile.builder()
                        .analysisRunId(analysisRunId)
                        .relativePath(relativePath)
                        .fileName(fileName)
                        .language(detectedLanguage)
                        .sizeBytes(fileSize)
                        .sourceReference(canonicalFilePath)
                        .build();

                ingestedFiles.add(sourceFileRepository.save(sourceFile));
            });
        } catch (IOException e) {
            throw new RuntimeException("Error reading source directory: " + baseDirPath, e);
        }

        return new IngestionOutcome(ingestedFiles, languageCounts, sourceKind);
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex == -1) ? "" : fileName.substring(dotIndex).toLowerCase(Locale.ROOT);
    }

    public String detectLanguage(String extension) {
        return switch (extension) {
            case ".java" -> "JAVA";
            case ".kt", ".kts" -> "KOTLIN";
            case ".scala" -> "SCALA";
            case ".py" -> "PYTHON";
            case ".js", ".mjs", ".cjs", ".jsx" -> "JAVASCRIPT";
            case ".ts", ".tsx" -> "TYPESCRIPT";
            case ".cs" -> "CSHARP";
            case ".go" -> "GO";
            case ".rb" -> "RUBY";
            case ".php" -> "PHP";
            case ".rs" -> "RUST";
            case ".c", ".h" -> "C";
            case ".cpp", ".cc", ".cxx", ".hpp" -> "CPP";
            case ".cbl", ".cob" -> "COBOL";
            case ".sql" -> "SQL";
            case ".xml" -> "XML";
            case ".properties", ".yml", ".yaml" -> "PROPERTIES";
            case ".json" -> "JSON";
            case ".html", ".htm" -> "HTML";
            case ".css", ".scss" -> "CSS";
            case ".sh", ".ps1", ".bat" -> "SHELL";
            case ".md" -> "MARKDOWN";
            default -> "OTHER";
        };
    }
}
