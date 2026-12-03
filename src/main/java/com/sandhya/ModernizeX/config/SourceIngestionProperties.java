package com.sandhya.ModernizeX.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ingestion")
@Getter
@Setter
public class SourceIngestionProperties {

    private String workspaceDir = System.getProperty("java.io.tmpdir") + "/modernizex-workspaces";
    private long maxRepoSizeBytes = 50L * 1024 * 1024; // 50 MB
    private int maxFileCount = 2000;
    private long maxFileSizeBytes = 10L * 1024 * 1024; // 10 MB
    private int gitCloneTimeoutSeconds = 60;
    private long workspaceOrphanTtlMinutes = 60;
}
