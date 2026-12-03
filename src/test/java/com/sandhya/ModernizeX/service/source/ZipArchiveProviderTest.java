package com.sandhya.ModernizeX.service.source;

import com.sandhya.ModernizeX.config.SourceIngestionProperties;
import org.apache.commons.compress.archivers.zip.UnixStat;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZipArchiveProviderTest {

    @TempDir
    Path tempDir;

    private SourceIngestionProperties properties;
    private SourceWorkspaceManager workspaceManager;
    private ZipArchiveProvider zipArchiveProvider;

    @BeforeEach
    void setUp() {
        properties = new SourceIngestionProperties();
        properties.setWorkspaceDir(tempDir.resolve("workspaces").toString());
        properties.setMaxRepoSizeBytes(1024L * 100); // 100 KB for tests
        properties.setMaxFileSizeBytes(1024L * 50);  // 50 KB per file
        properties.setMaxFileCount(5);

        workspaceManager = new SourceWorkspaceManager(properties);
        zipArchiveProvider = new ZipArchiveProvider(workspaceManager, properties);
    }

    @Test
    void validateAndStoreUpload_andResolve_shouldExtractSafelyAndCleanup() throws Exception {
        byte[] zipBytes = buildZip(zos -> {
            addEntry(zos, "src/App.java", "public class App {}".getBytes(StandardCharsets.UTF_8));
            addEntry(zos, "README.md", "# Demo".getBytes(StandardCharsets.UTF_8));
        });

        MockMultipartFile file = new MockMultipartFile("file", "repo.zip", "application/zip", zipBytes);
        String zipUri = zipArchiveProvider.validateAndStoreUpload(42L, file);

        assertThat(zipUri).isEqualTo("zip://project-42/source.zip");

        Path extractedDir;
        try (ResolvedSource resolved = zipArchiveProvider.resolve(new SourceRequest(42L, 7L, zipUri, null, null))) {
            extractedDir = resolved.rootDirectory();
            assertThat(extractedDir.resolve("src/App.java")).exists();
            assertThat(extractedDir.resolve("README.md")).exists();
        }
        assertThat(extractedDir).doesNotExist();
    }

    @Test
    void validateZipArchive_shouldRejectZipSlipTraversal() throws Exception {
        byte[] zipBytes = buildZip(zos -> addEntry(zos, "../../evil.txt", "pwn".getBytes(StandardCharsets.UTF_8)));
        Path zipPath = tempDir.resolve("slip.zip");
        Files.write(zipPath, zipBytes);

        assertThatThrownBy(() -> zipArchiveProvider.validateZipArchive(zipPath))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Zip-slip");
    }

    @Test
    void validateZipArchive_shouldRejectUnixSymlinkEntries() throws Exception {
        byte[] zipBytes = buildZip(zos -> {
            ZipArchiveEntry link = new ZipArchiveEntry("secret-link");
            link.setUnixMode(UnixStat.LINK_FLAG | 0777);
            zos.putArchiveEntry(link);
            zos.write("/etc/passwd".getBytes(StandardCharsets.UTF_8));
            zos.closeArchiveEntry();
        });
        Path zipPath = tempDir.resolve("symlink.zip");
        Files.write(zipPath, zipBytes);

        assertThatThrownBy(() -> zipArchiveProvider.validateZipArchive(zipPath))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Symbolic links");
    }

    @Test
    void validateZipArchive_shouldRejectZipBombExceedingTotalUncompressedSize() throws Exception {
        // Highly compressible zeroes exceeding 100 KB total uncompressed limit across 3 files of 40 KB each
        byte[] chunk = new byte[40 * 1024];
        byte[] zipBytes = buildZip(zos -> {
            addEntry(zos, "a.txt", chunk);
            addEntry(zos, "b.txt", chunk);
            addEntry(zos, "c.txt", chunk);
        });
        Path zipPath = tempDir.resolve("bomb.zip");
        Files.write(zipPath, zipBytes);

        assertThatThrownBy(() -> zipArchiveProvider.validateZipArchive(zipPath))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum uncompressed size");
    }

    @Test
    void validateZipArchive_shouldRejectExceedingMaxFileCount() throws Exception {
        byte[] zipBytes = buildZip(zos -> {
            for (int i = 1; i <= 6; i++) {
                addEntry(zos, "f" + i + ".txt", "ok".getBytes(StandardCharsets.UTF_8));
            }
        });
        Path zipPath = tempDir.resolve("many.zip");
        Files.write(zipPath, zipBytes);

        assertThatThrownBy(() -> zipArchiveProvider.validateZipArchive(zipPath))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum allowed file count");
    }

    @FunctionalInterface
    private interface ZipPopulator {
        void populate(ZipArchiveOutputStream zos) throws IOException;
    }

    private byte[] buildZip(ZipPopulator populator) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipArchiveOutputStream zos = new ZipArchiveOutputStream(baos)) {
            populator.populate(zos);
        }
        return baos.toByteArray();
    }

    private void addEntry(ZipArchiveOutputStream zos, String name, byte[] data) throws IOException {
        ZipArchiveEntry entry = new ZipArchiveEntry(name);
        entry.setSize(data.length);
        zos.putArchiveEntry(entry);
        zos.write(data);
        zos.closeArchiveEntry();
    }
}
