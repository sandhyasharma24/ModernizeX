package com.sandhya.ModernizeX.service.source;

import com.sandhya.ModernizeX.config.SourceIngestionProperties;
import com.sandhya.ModernizeX.dto.AnalysisRunResponse;
import com.sandhya.ModernizeX.dto.CreateProjectRequest;
import com.sandhya.ModernizeX.dto.ProjectResponse;
import com.sandhya.ModernizeX.entity.AnalysisRun;
import com.sandhya.ModernizeX.entity.ApiEndpoint;
import com.sandhya.ModernizeX.enums.AnalysisStatus;
import com.sandhya.ModernizeX.enums.SourceType;
import com.sandhya.ModernizeX.repository.AnalysisRunRepository;
import com.sandhya.ModernizeX.repository.SourceFileRepository;
import com.sandhya.ModernizeX.service.AnalysisOrchestrator;
import com.sandhya.ModernizeX.service.ContractExtractionService;
import com.sandhya.ModernizeX.service.ProjectService;
import com.sandhya.ModernizeX.service.SourceIngestionService;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class GitIngestionIntegrationTest {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private AnalysisOrchestrator analysisOrchestrator;

    @Autowired
    private SourceFileRepository sourceFileRepository;

    @Autowired
    private AnalysisRunRepository analysisRunRepository;

    @Autowired
    private ContractExtractionService contractExtractionService;

    @Autowired
    private SourceWorkspaceManager workspaceManager;

    @Autowired
    private SourceIngestionProperties properties;

    @TempDir
    Path tempDir;

    @Test
    void gitRepositoryProvider_shouldShallowCloneLocalGitRepoDetectLanguagesAndCleanup() throws Exception {
        Path originRepo = tempDir.resolve("sample-git-repo");
        Files.createDirectories(originRepo.resolve("src/main/java/com/example"));
        Files.writeString(originRepo.resolve("src/main/java/com/example/HelloController.java"), """
                package com.example;
                import org.springframework.web.bind.annotation.*;
                @RestController
                @RequestMapping("/api/hello")
                public class HelloController {
                    @GetMapping
                    public String hello() { return "hi"; }
                }
                """);
        Files.writeString(originRepo.resolve("application.properties"), "server.port=8080\n");

        try (Git git = Git.init().setDirectory(originRepo.toFile()).call()) {
            git.add().addFilepattern(".").call();
            git.commit().setMessage("initial commit").setAuthor("Test", "test@example.com").call();
        }

        ProjectResponse project = projectService.createProject(new CreateProjectRequest(
                "Local Git Repo",
                "Integration test repo",
                SourceType.JAVA_SPRING,
                originRepo.toUri().toString()
        ));
        AnalysisRun run = analysisRunRepository.save(AnalysisRun.builder()
                .projectId(project.id())
                .status(AnalysisStatus.RUNNING)
                .startedAt(LocalDateTime.now())
                .build());

        GitRepositoryProvider testGitProvider = new GitRepositoryProvider(
                new UrlValidator(), workspaceManager, properties, true);
        SourceIngestionService testIngestionService = new SourceIngestionService(
                sourceFileRepository, List.of(testGitProvider), properties);

        String fileRepoUri = originRepo.toUri().toString();
        Path clonedWorkspace;
        try (ResolvedSource resolved = testGitProvider.resolve(new SourceRequest(project.id(), run.getId(), fileRepoUri, null, null))) {
            clonedWorkspace = resolved.rootDirectory();
            assertThat(clonedWorkspace).exists();
            assertThat(resolved.temporaryWorkspace()).isTrue();

            SourceIngestionService.IngestionOutcome outcome =
                    testIngestionService.ingestResolvedDirectory(run.getId(), clonedWorkspace, resolved.sourceKind());

            assertThat(outcome.languageCounts())
                    .containsEntry("JAVA", 1)
                    .containsEntry("PROPERTIES", 1);

            List<ApiEndpoint> endpoints = contractExtractionService.extractEndpointsFromSourceFiles(run.getId(), outcome.sourceFiles());
            assertThat(endpoints).hasSize(1);
            assertThat(endpoints.get(0).getPath()).isEqualTo("/api/hello");
            assertThat(endpoints.get(0).getHttpMethod()).isEqualTo("GET");
        }

        assertThat(clonedWorkspace).doesNotExist();
    }

    @Test
    void analysisOrchestrator_whenNonJavaRepository_shouldCompleteWithUnsupportedLanguageNote() throws Exception {
        Path pyDir = tempDir.resolve("python-app");
        Files.createDirectories(pyDir);
        Files.writeString(pyDir.resolve("app.py"), "print('hello world')\n");
        Files.writeString(pyDir.resolve("README.md"), "# Python Service\n");

        ProjectResponse project = projectService.createProject(new CreateProjectRequest(
                "Python App",
                "Non-Java project",
                SourceType.OTHER,
                pyDir.toString()
        ));

        AnalysisRunResponse run = analysisOrchestrator.startAnalysisRun(project.id(), (String) null);

        assertThat(run.status()).isEqualTo(AnalysisStatus.COMPLETED);
        assertThat(run.languageStats()).contains("\"PYTHON\":1").contains("\"MARKDOWN\":1");
        assertThat(run.analysisNotes()).contains("Language not yet supported for deep analysis");
        assertThat(analysisOrchestrator.getEndpointsForAnalysis(run.id())).isEmpty();
        assertThat(analysisOrchestrator.getAggregateReport(run.id()).modernizationReport()).isNotNull();
    }

    @Test
    void analysisOrchestrator_whenSourceInvalid_shouldPersistFailedStatusAndErrorMessage() {
        ProjectResponse project = projectService.createProject(new CreateProjectRequest(
                "Broken Project",
                "Invalid path",
                SourceType.JAVA_SPRING,
                tempDir.resolve("does-not-exist").toString()
        ));

        AnalysisRunResponse run = analysisOrchestrator.startAnalysisRun(project.id(), (String) null);

        assertThat(run.status()).isEqualTo(AnalysisStatus.FAILED);
        assertThat(run.errorMessage()).contains("Invalid source directory");

        List<AnalysisRunResponse> history = analysisOrchestrator.getAnalysesForProject(project.id());
        assertThat(history).hasSize(1);
        assertThat(history.get(0).status()).isEqualTo(AnalysisStatus.FAILED);
    }
}
