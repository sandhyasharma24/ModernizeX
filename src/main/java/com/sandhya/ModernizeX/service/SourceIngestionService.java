package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.repository.SourceFileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Service
public class SourceIngestionService {

    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024; // 10MB limit
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(".java", ".properties", ".xml", ".sql", ".yml", ".yaml", ".md");

    private final SourceFileRepository sourceFileRepository;

    public SourceIngestionService(SourceFileRepository sourceFileRepository) {
        this.sourceFileRepository = sourceFileRepository;
    }

    @Transactional
    public List<SourceFile> ingestSourceDirectory(Long analysisRunId, String sourceLocation) {
        if (sourceLocation == null || sourceLocation.isBlank()) {
            throw new IllegalArgumentException("Source location cannot be blank");
        }

        File baseDir = new File(sourceLocation);
        if (!baseDir.exists() || !baseDir.isDirectory()) {
            throw new IllegalArgumentException("Invalid source directory: " + sourceLocation);
        }

        String canonicalBasePath;
        try {
            canonicalBasePath = baseDir.getCanonicalPath();
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to resolve canonical path for: " + sourceLocation, e);
        }

        List<SourceFile> ingestedFiles = new ArrayList<>();

        try (Stream<Path> pathStream = Files.walk(baseDir.toPath())) {
            pathStream.filter(Files::isRegularFile).forEach(path -> {
                File file = path.toFile();

                // Path traversal protection check
                String canonicalFilePath;
                try {
                    canonicalFilePath = file.getCanonicalPath();
                } catch (IOException e) {
                    return;
                }

                if (!canonicalFilePath.startsWith(canonicalBasePath)) {
                    throw new SecurityException("Path traversal attempt detected: " + file.getPath());
                }

                String fileName = file.getName();
                String extension = getFileExtension(fileName);

                if (!SUPPORTED_EXTENSIONS.contains(extension)) {
                    return; // Skip unsupported file types
                }

                if (file.length() > MAX_FILE_SIZE_BYTES) {
                    return; // Skip oversized files
                }

                String relativePath = canonicalFilePath.substring(canonicalBasePath.length()).replace('\\', '/');
                if (relativePath.startsWith("/")) {
                    relativePath = relativePath.substring(1);
                }

                String language = detectLanguage(extension);

                SourceFile sourceFile = SourceFile.builder()
                        .analysisRunId(analysisRunId)
                        .relativePath(relativePath)
                        .fileName(fileName)
                        .language(language)
                        .sizeBytes(file.length())
                        .sourceReference(canonicalFilePath)
                        .build();

                ingestedFiles.add(sourceFileRepository.save(sourceFile));
            });
        } catch (IOException e) {
            throw new RuntimeException("Error reading source directory: " + sourceLocation, e);
        }

        return ingestedFiles;
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex == -1) ? "" : fileName.substring(dotIndex).toLowerCase();
    }

    private String detectLanguage(String extension) {
        return switch (extension) {
            case ".java" -> "JAVA";
            case ".properties", ".yml", ".yaml" -> "PROPERTIES";
            case ".xml" -> "XML";
            case ".sql" -> "SQL";
            default -> "OTHER";
        };
    }
}
