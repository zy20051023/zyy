package com.travelassistant.architecture;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class CancelledModuleScopeTest {
    @Test
    void knowledgeAndAiRetrievalProductionSourceFilesAreRemoved() {
        Path knowledgeSourceDirectory = Path.of("src", "main", "java", "com", "travelassistant", "knowledge");
        boolean hasProductionSourceFiles;
        try {
            hasProductionSourceFiles = Files.exists(knowledgeSourceDirectory)
                    && Files.walk(knowledgeSourceDirectory).anyMatch(Files::isRegularFile);
        } catch (Exception ex) {
            throw new AssertionError("Failed to inspect cancelled knowledge source directory", ex);
        }

        assertThat(hasProductionSourceFiles)
                .as("Knowledge base and AI retrieval are cancelled modules and should not remain in production source")
                .isFalse();
    }
}
