package com.travelassistant.knowledge.service;

import com.travelassistant.knowledge.model.KnowledgeChunk;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class KnowledgeChunkerTest {
    private final KnowledgeChunker chunker = new KnowledgeChunker();

    @Test
    void splitsTextIntoOrderedChunks() {
        String content = IntStream.range(0, 90)
                .mapToObj(i -> "Paragraph " + i + " about Chengdu travel planning.")
                .collect(Collectors.joining("\n\n"));

        List<KnowledgeChunk> chunks = chunker.chunk("Chengdu Guide", content);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks.get(0).getChunkIndex()).isEqualTo(0);
        assertThat(chunks.get(1).getChunkIndex()).isEqualTo(1);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk.getTitle()).isEqualTo("Chengdu Guide");
            assertThat(chunk.isEnabled()).isTrue();
            assertThat(chunk.getContent()).isNotBlank();
            assertThat(chunk.getTokenCount()).isGreaterThan(0);
        });
    }
}
