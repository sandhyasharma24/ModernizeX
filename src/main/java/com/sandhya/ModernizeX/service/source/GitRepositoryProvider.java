package com.sandhya.ModernizeX.service.source;

import com.sandhya.ModernizeX.config.SourceIngestionProperties;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

@Component
@Order(10)
public class GitRepositoryProvider implements SourceProvider {

    private static final Logger log = LoggerFactory.getLogger(GitRepositoryProvider.class);

    private final UrlValidator urlValidator;
    private final SourceWorkspaceManager workspaceManager;
    private final SourceIngestionProperties properties;
    private final boolean allowLocalFileRepoForTest;

    @Autowired
    public GitRepositoryProvider(
            UrlValidator urlValidator,
            SourceWorkspaceManager workspaceManager,
            SourceIngestionProperties properties) {
        this(urlValidator, workspaceManager, properties, false);
    }

    GitRepositoryProvider(
            UrlValidator urlValidator,
            SourceWorkspaceManager workspaceManager,
            SourceIngestionProperties properties,
            boolean allowLocalFileRepoForTest) {
        this.urlValidator = urlValidator;
        this.workspaceManager = workspaceManager;
        this.properties = properties;
        this.allowLocalFileRepoForTest = allowLocalFileRepoForTest;
    }

    @Override
    public boolean supports(String sourceLocation) {
        if (sourceLocation == null || sourceLocation.isBlank()) {
            return false;
        }
        String lower = sourceLocation.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("https://")
                || lower.startsWith("http://")
                || lower.startsWith("ssh://")
                || lower.startsWith("ftp://")
                || lower.startsWith("file://")
                || lower.startsWith("git@");
    }

    @Override
    public ResolvedSource resolve(SourceRequest request) {
        String rawUrl = request.sourceLocation() != null ? request.sourceLocation().trim() : "";
        if (!(allowLocalFileRepoForTest && rawUrl.toLowerCase(Locale.ROOT).startsWith("file://"))) {
            urlValidator.validateRemoteRepoUrl(rawUrl);
        }

        String runLabel = request.analysisRunId() != null ? String.valueOf(request.analysisRunId()) : "adhoc";
        Path targetDir = workspaceManager.createRunWorkspace("git-run-" + runLabel);
        String token = request.accessToken();
        boolean hasToken = token != null && !token.isBlank();

        log.info("Cloning Git repository (depth=1) from '{}' into temporary workspace (branch={}, tokenProvided={})",
                rawUrl,
                (request.branch() != null && !request.branch().isBlank()) ? request.branch() : "default",
                hasToken);

        try {
            CloneCommand clone = Git.cloneRepository()
                    .setURI(rawUrl)
                    .setDirectory(targetDir.toFile())
                    .setDepth(1)
                    .setTimeout(properties.getGitCloneTimeoutSeconds());

            if (request.branch() != null && !request.branch().isBlank()) {
                clone.setBranch(request.branch().trim());
            }

            if (hasToken) {
                clone.setCredentialsProvider(new UsernamePasswordCredentialsProvider("x-access-token", token));
            }

            try (Git ignored = clone.call()) {
                // Close JGit repository immediately so file handles are released on Windows
            }

            enforceRepoLimits(targetDir);
            return new ResolvedSource(
                    targetDir,
                    true,
                    "GIT_REPOSITORY",
                    () -> workspaceManager.deleteDirectoryQuietly(targetDir)
            );
        } catch (GitAPIException e) {
            workspaceManager.deleteDirectoryQuietly(targetDir);
            String safeMsg = sanitizeErrorMessage(e.getMessage(), token);
            throw new IllegalArgumentException("Failed to clone Git repository: " + safeMsg, e);
        } catch (RuntimeException e) {
            workspaceManager.deleteDirectoryQuietly(targetDir);
            throw e;
        }
    }

    private void enforceRepoLimits(Path rootDir) {
        AtomicInteger fileCount = new AtomicInteger(0);
        AtomicLong totalSourceBytes = new AtomicLong(0);

        try (Stream<Path> walk = Files.walk(rootDir)) {
            walk.forEach(path -> {
                Path rel = rootDir.relativize(path);
                if (rel.getNameCount() > 0 && ".git".equals(rel.getName(0).toString())) {
                    return;
                }
                if (Files.isSymbolicLink(path)) {
                    throw new SecurityException("Symbolic links are not permitted in cloned repository: " + rel);
                }
                if (!Files.isRegularFile(path)) {
                    return;
                }

                int count = fileCount.incrementAndGet();
                if (count > properties.getMaxFileCount()) {
                    throw new IllegalArgumentException(
                            "Repository exceeds maximum allowed file count (" + properties.getMaxFileCount() + ").");
                }

                try {
                    long size = Files.size(path);
                    if (size > properties.getMaxFileSizeBytes()) {
                        throw new IllegalArgumentException(
                                "File '" + rel + "' exceeds maximum per-file size limit ("
                                        + (properties.getMaxFileSizeBytes() / (1024 * 1024)) + " MB).");
                    }
                    long total = totalSourceBytes.addAndGet(size);
                    if (total > properties.getMaxRepoSizeBytes()) {
                        throw new IllegalArgumentException(
                                "Repository exceeds maximum allowed total size ("
                                        + (properties.getMaxRepoSizeBytes() / (1024 * 1024)) + " MB).");
                    }
                } catch (IOException e) {
                    throw new RuntimeException("Failed to inspect cloned file size: " + rel, e);
                }
            });
        } catch (IOException e) {
            throw new RuntimeException("Failed to inspect cloned repository contents", e);
        }
    }

    private String sanitizeErrorMessage(String message, String token) {
        if (message == null || message.isBlank()) {
            return "Unknown Git clone error";
        }
        if (token != null && !token.isBlank()) {
            return message.replace(token, "***");
        }
        return message;
    }
}
