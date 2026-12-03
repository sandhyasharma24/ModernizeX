package com.sandhya.ModernizeX.service.source;

import com.sandhya.ModernizeX.config.SourceIngestionProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.stream.Stream;

@Component
public class SourceWorkspaceManager {

    private static final Logger log = LoggerFactory.getLogger(SourceWorkspaceManager.class);
    private static final String ZIP_SCHEME = "zip://";

    private final SourceIngestionProperties properties;

    public SourceWorkspaceManager(SourceIngestionProperties properties) {
        this.properties = properties;
    }

    public Path getRunsBaseDir() throws IOException {
        Path dir = Path.of(properties.getWorkspaceDir()).toAbsolutePath().normalize().resolve("runs");
        Files.createDirectories(dir);
        return dir;
    }

    public Path getUploadsBaseDir() throws IOException {
        Path dir = Path.of(properties.getWorkspaceDir()).toAbsolutePath().normalize().resolve("uploads");
        Files.createDirectories(dir);
        return dir;
    }

    public Path createRunWorkspace(String prefix) {
        try {
            Path runsDir = getRunsBaseDir();
            return Files.createTempDirectory(runsDir, prefix + "-");
        } catch (IOException e) {
            throw new RuntimeException("Failed to create temporary analysis workspace", e);
        }
    }

    public Path getProjectZipPath(Long projectId) throws IOException {
        Path projectUploadDir = getUploadsBaseDir().resolve("project-" + projectId).normalize();
        if (!projectUploadDir.startsWith(getUploadsBaseDir())) {
            throw new SecurityException("Invalid project upload directory path");
        }
        Files.createDirectories(projectUploadDir);
        return projectUploadDir.resolve("source.zip");
    }

    public String toZipLocationUri(Long projectId) {
        return ZIP_SCHEME + "project-" + projectId + "/source.zip";
    }

    public Path resolveZipLocation(String sourceLocation) {
        if (sourceLocation == null || !sourceLocation.startsWith(ZIP_SCHEME)) {
            throw new IllegalArgumentException("Invalid managed ZIP source location: " + sourceLocation);
        }
        try {
            Path uploadsBase = getUploadsBaseDir();
            String relative = sourceLocation.substring(ZIP_SCHEME.length());
            Path resolved = uploadsBase.resolve(relative).normalize();
            if (!resolved.startsWith(uploadsBase)) {
                throw new SecurityException("Path traversal detected in ZIP source location");
            }
            return resolved;
        } catch (IOException e) {
            throw new RuntimeException("Failed to resolve ZIP upload directory", e);
        }
    }

    public void deleteProjectUploadQuietly(Long projectId) {
        try {
            Path projectUploadDir = getUploadsBaseDir().resolve("project-" + projectId).normalize();
            if (projectUploadDir.startsWith(getUploadsBaseDir()) && Files.exists(projectUploadDir)) {
                deleteDirectoryQuietly(projectUploadDir);
            }
        } catch (Exception e) {
            log.warn("Failed to clean uploaded source for project {}: {}", projectId, e.getMessage());
        }
    }

    public void deleteDirectoryQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    // Make read-only .git pack/index files writable on Windows before deleting
                    if (Files.isRegularFile(path)) {
                        path.toFile().setWritable(true);
                    }
                    Files.deleteIfExists(path);
                } catch (IOException ex) {
                    log.debug("Could not delete workspace entry {}: {}", path, ex.getMessage());
                }
            });
        } catch (IOException e) {
            log.warn("Failed to delete temporary workspace '{}': {}", dir, e.getMessage());
        }
    }

    @Scheduled(fixedDelayString = "${app.ingestion.orphan-cleanup-interval-ms:900000}")
    public void cleanupOrphanedWorkspaces() {
        try {
            Path runsDir = getRunsBaseDir();
            Instant cutoff = Instant.now().minus(Duration.ofMinutes(properties.getWorkspaceOrphanTtlMinutes()));
            try (Stream<Path> children = Files.list(runsDir)) {
                children.filter(Files::isDirectory).forEach(dir -> {
                    try {
                        FileTime lastModified = Files.getLastModifiedTime(dir);
                        if (lastModified.toInstant().isBefore(cutoff)) {
                            log.info("Cleaning up orphaned analysis workspace: {}", dir.getFileName());
                            deleteDirectoryQuietly(dir);
                        }
                    } catch (IOException e) {
                        log.debug("Failed to inspect workspace {}: {}", dir, e.getMessage());
                    }
                });
            }
        } catch (IOException e) {
            log.warn("Scheduled workspace cleanup failed: {}", e.getMessage());
        }
    }
}
