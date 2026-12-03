package com.sandhya.ModernizeX.service.source;

import com.sandhya.ModernizeX.config.SourceIngestionProperties;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Enumeration;
import java.util.Locale;

@Component
@Order(20)
public class ZipArchiveProvider implements SourceProvider {

    private static final int BUFFER_SIZE = 8192;

    private final SourceWorkspaceManager workspaceManager;
    private final SourceIngestionProperties properties;

    public ZipArchiveProvider(SourceWorkspaceManager workspaceManager, SourceIngestionProperties properties) {
        this.workspaceManager = workspaceManager;
        this.properties = properties;
    }

    @Override
    public boolean supports(String sourceLocation) {
        if (sourceLocation == null || sourceLocation.isBlank()) {
            return false;
        }
        String lower = sourceLocation.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("zip://") || lower.endsWith(".zip");
    }

    public String validateAndStoreUpload(Long projectId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded ZIP file must not be empty.");
        }

        String originalName = file.getOriginalFilename();
        if (originalName != null && !originalName.isBlank()
                && !originalName.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            throw new IllegalArgumentException("Only .zip archives are supported for source upload.");
        }

        Path tempUpload = null;
        try {
            Path runsDir = workspaceManager.getRunsBaseDir();
            tempUpload = Files.createTempFile(runsDir, "upload-validate-", ".zip");

            try (InputStream in = file.getInputStream();
                 OutputStream out = Files.newOutputStream(tempUpload)) {
                copyBounded(in, out, properties.getMaxRepoSizeBytes(),
                        "Uploaded ZIP archive exceeds maximum allowed size ("
                                + (properties.getMaxRepoSizeBytes() / (1024 * 1024)) + " MB).");
            }

            // Validate archive structure (zip-slip, symlinks, zip bomb) before storing
            validateZipArchive(tempUpload);

            Path destinationZip = workspaceManager.getProjectZipPath(projectId);
            Files.move(tempUpload, destinationZip, StandardCopyOption.REPLACE_EXISTING);
            tempUpload = null;
            return workspaceManager.toZipLocationUri(projectId);
        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid or unreadable ZIP archive: " + e.getMessage(), e);
        } finally {
            if (tempUpload != null) {
                try {
                    Files.deleteIfExists(tempUpload);
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Override
    public ResolvedSource resolve(SourceRequest request) {
        String loc = request.sourceLocation() != null ? request.sourceLocation().trim() : "";
        Path zipPath = loc.startsWith("zip://")
                ? workspaceManager.resolveZipLocation(loc)
                : Path.of(loc).toAbsolutePath().normalize();

        if (!Files.exists(zipPath) || !Files.isRegularFile(zipPath)) {
            throw new IllegalArgumentException("ZIP archive not found: " + request.sourceLocation());
        }

        String runLabel = request.analysisRunId() != null ? String.valueOf(request.analysisRunId()) : "adhoc";
        Path extractDir = workspaceManager.createRunWorkspace("zip-run-" + runLabel);
        try {
            extractSafely(zipPath, extractDir);
            return new ResolvedSource(
                    extractDir,
                    true,
                    "ZIP_ARCHIVE",
                    () -> workspaceManager.deleteDirectoryQuietly(extractDir)
            );
        } catch (RuntimeException e) {
            workspaceManager.deleteDirectoryQuietly(extractDir);
            throw e;
        }
    }

    public void validateZipArchive(Path zipPath) {
        Path dummyRoot = Path.of("archive-root").toAbsolutePath().normalize();
        processZip(zipPath, dummyRoot, false);
    }

    public void extractSafely(Path zipPath, Path targetDir) {
        Path normalizedRoot = targetDir.toAbsolutePath().normalize();
        try {
            Files.createDirectories(normalizedRoot);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create extraction directory", e);
        }
        processZip(zipPath, normalizedRoot, true);
    }

    private void processZip(Path zipPath, Path normalizedRoot, boolean writeFiles) {
        int fileCount = 0;
        long totalUncompressedBytes = 0;

        try (ZipFile zipFile = ZipFile.builder().setPath(zipPath).get()) {
            Enumeration<ZipArchiveEntry> entries = zipFile.getEntries();
            while (entries.hasMoreElements()) {
                ZipArchiveEntry entry = entries.nextElement();
                String entryName = entry.getName();

                if (entry.isUnixSymlink()) {
                    throw new SecurityException("Symbolic links are not permitted in ZIP archive: " + entryName);
                }

                Path resolvedEntry = resolveEntrySafely(normalizedRoot, entryName);

                if (entry.isDirectory()) {
                    if (writeFiles) {
                        Files.createDirectories(resolvedEntry);
                    }
                    continue;
                }

                fileCount++;
                if (fileCount > properties.getMaxFileCount()) {
                    throw new IllegalArgumentException(
                            "ZIP archive exceeds maximum allowed file count (" + properties.getMaxFileCount() + ").");
                }

                if (writeFiles && resolvedEntry.getParent() != null) {
                    Files.createDirectories(resolvedEntry.getParent());
                }

                try (InputStream entryIn = zipFile.getInputStream(entry);
                     OutputStream out = writeFiles ? Files.newOutputStream(resolvedEntry) : OutputStream.nullOutputStream()) {
                    long entryBytes = copyEntryBounded(entryIn, out, entryName, totalUncompressedBytes);
                    totalUncompressedBytes += entryBytes;
                }
            }
        } catch (SecurityException | IllegalArgumentException e) {
            throw e;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read ZIP archive: " + e.getMessage(), e);
        }

        if (fileCount == 0) {
            throw new IllegalArgumentException("ZIP archive does not contain any files.");
        }
    }

    private Path resolveEntrySafely(Path normalizedRoot, String entryName) {
        if (entryName == null || entryName.isBlank()) {
            throw new SecurityException("ZIP entry has an empty path.");
        }
        String sanitized = entryName.replace('\\', '/');
        if (sanitized.startsWith("/") || (sanitized.length() >= 2 && sanitized.charAt(1) == ':')) {
            throw new SecurityException("Zip-slip attempt detected (absolute path): " + entryName);
        }
        Path target = normalizedRoot.resolve(sanitized).normalize();
        if (!target.startsWith(normalizedRoot)) {
            throw new SecurityException("Zip-slip attempt detected: " + entryName);
        }
        return target;
    }

    private long copyEntryBounded(InputStream in, OutputStream out, String entryName, long bytesSoFar) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long entryBytes = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            entryBytes += read;
            if (entryBytes > properties.getMaxFileSizeBytes()) {
                throw new IllegalArgumentException(
                        "ZIP entry '" + entryName + "' exceeds maximum per-file size limit ("
                                + (properties.getMaxFileSizeBytes() / (1024 * 1024)) + " MB).");
            }
            if (bytesSoFar + entryBytes > properties.getMaxRepoSizeBytes()) {
                throw new IllegalArgumentException(
                        "ZIP archive exceeds maximum uncompressed size limit ("
                                + (properties.getMaxRepoSizeBytes() / (1024 * 1024)) + " MB).");
            }
            out.write(buffer, 0, read);
        }
        return entryBytes;
    }

    private void copyBounded(InputStream in, OutputStream out, long maxBytes, String errorMsg) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new IllegalArgumentException(errorMsg);
            }
            out.write(buffer, 0, read);
        }
    }
}
