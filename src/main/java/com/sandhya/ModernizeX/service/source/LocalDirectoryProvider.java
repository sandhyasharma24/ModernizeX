package com.sandhya.ModernizeX.service.source;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@Order(30)
public class LocalDirectoryProvider implements SourceProvider {

    @Override
    public boolean supports(String sourceLocation) {
        if (sourceLocation == null || sourceLocation.isBlank()) {
            return false;
        }
        String trimmed = sourceLocation.trim();
        return !trimmed.startsWith("http://")
                && !trimmed.startsWith("https://")
                && !trimmed.startsWith("ssh://")
                && !trimmed.startsWith("git@")
                && !trimmed.startsWith("ftp://")
                && !trimmed.startsWith("file://")
                && !trimmed.startsWith("zip://")
                && !trimmed.toLowerCase().endsWith(".zip");
    }

    @Override
    public ResolvedSource resolve(SourceRequest request) {
        String sourceLocation = request.sourceLocation();
        if (sourceLocation == null || sourceLocation.isBlank()) {
            throw new IllegalArgumentException("Source location cannot be blank.");
        }

        File baseDir = new File(sourceLocation.trim());
        if (!baseDir.exists() || !baseDir.isDirectory()) {
            throw new IllegalArgumentException("Invalid source directory: " + sourceLocation);
        }

        Path canonicalPath;
        try {
            canonicalPath = baseDir.getCanonicalFile().toPath();
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to resolve canonical path for: " + sourceLocation, e);
        }

        if (Files.isSymbolicLink(baseDir.toPath())) {
            throw new SecurityException("Symbolic link root directories are not allowed: " + sourceLocation);
        }

        return new ResolvedSource(canonicalPath, false, "LOCAL_DIRECTORY", () -> {});
    }
}
