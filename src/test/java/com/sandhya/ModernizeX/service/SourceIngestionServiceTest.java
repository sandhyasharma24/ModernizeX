package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.SourceFile;
import com.sandhya.ModernizeX.repository.SourceFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SourceIngestionServiceTest {

    @Mock
    private SourceFileRepository sourceFileRepository;

    @InjectMocks
    private SourceIngestionService sourceIngestionService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        Files.createFile(tempDir.resolve("TestController.java"));
        Files.createFile(tempDir.resolve("application.properties"));
        Files.createFile(tempDir.resolve("ignored.exe"));
    }

    @Test
    void ingestSourceDirectory_shouldDiscoverSupportedFiles() {
        when(sourceFileRepository.save(any(SourceFile.class))).thenAnswer(i -> i.getArgument(0));

        List<SourceFile> files = sourceIngestionService.ingestSourceDirectory(100L, tempDir.toString());

        assertThat(files).hasSize(2); // Only .java and .properties supported
        assertThat(files).extracting(SourceFile::getFileName).containsExactlyInAnyOrder("TestController.java", "application.properties");
        verify(sourceFileRepository, org.mockito.Mockito.times(2)).save(any(SourceFile.class));
    }

    @Test
    void ingestSourceDirectory_whenInvalidDirectory_shouldThrowIllegalArgumentException() {
        assertThatThrownBy(() -> sourceIngestionService.ingestSourceDirectory(100L, tempDir.toString() + "/non_existent"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid source directory");
    }
}
