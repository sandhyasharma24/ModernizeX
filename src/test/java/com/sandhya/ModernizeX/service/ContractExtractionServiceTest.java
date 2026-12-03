package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.ApiEndpoint;
import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.repository.ApiEndpointRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContractExtractionServiceTest {

    @Mock
    private ApiEndpointRepository apiEndpointRepository;

    @InjectMocks
    private ContractExtractionService contractExtractionService;

    @TempDir
    Path tempDir;

    @Test
    void extractEndpointsFromSourceFiles_shouldParseControllerUsingJavaParser() throws IOException {
        Path javaFile = tempDir.resolve("SampleController.java");
        String sourceCode = """
                package com.example;
                import org.springframework.web.bind.annotation.*;

                @RestController
                @RequestMapping("/legacy/sample")
                public class SampleController {
                    @GetMapping("/{id}")
                    public String getItem(@PathVariable Long id) { return "item"; }
                }
                """;
        Files.writeString(javaFile, sourceCode);

        SourceFile sf = SourceFile.builder()
                .id(1L)
                .analysisRunId(100L)
                .fileName("SampleController.java")
                .relativePath("SampleController.java")
                .language("JAVA")
                .sourceReference(javaFile.toString())
                .build();

        when(apiEndpointRepository.save(any(ApiEndpoint.class))).thenAnswer(i -> i.getArgument(0));

        List<ApiEndpoint> endpoints = contractExtractionService.extractEndpointsFromSourceFiles(100L, List.of(sf));

        assertThat(endpoints).hasSize(1);
        ApiEndpoint ep = endpoints.get(0);
        assertThat(ep.getPath()).isEqualTo("/legacy/sample/{id}");
        assertThat(ep.getHttpMethod()).isEqualTo("GET");
        assertThat(ep.getControllerClass()).isEqualTo("SampleController");
        assertThat(ep.getMethodName()).isEqualTo("getItem");
    }

    @Test
    void extractEndpointsWithReport_whenMalformedJavaFile_shouldRecordSkippedFileAndContinue() throws IOException {
        Path brokenFile = tempDir.resolve("BrokenController.java");
        Files.writeString(brokenFile, "public class BrokenController { @GetMapping( ");

        SourceFile sf = SourceFile.builder()
                .id(2L)
                .analysisRunId(100L)
                .fileName("BrokenController.java")
                .relativePath("BrokenController.java")
                .language("JAVA")
                .sourceReference(brokenFile.toString())
                .build();

        ContractExtractionService.ExtractionResult result =
                contractExtractionService.extractEndpointsWithReport(100L, List.of(sf));

        assertThat(result.endpoints()).isEmpty();
        assertThat(result.skippedFiles()).hasSize(1);
        assertThat(result.skippedFiles().get(0)).contains("BrokenController.java");
    }
}
