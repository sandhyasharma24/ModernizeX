package com.sandhya.ModernizeX.service.source;

import java.nio.file.Path;

public record ResolvedSource(
        Path rootDirectory,
        boolean temporaryWorkspace,
        String sourceKind,
        Runnable cleanupAction
) implements AutoCloseable {

    @Override
    public void close() {
        if (temporaryWorkspace && cleanupAction != null) {
            cleanupAction.run();
        }
    }
}
