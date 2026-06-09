package com.travelassistant.knowledge.service;

import com.travelassistant.knowledge.model.KnowledgeChunk;
import com.travelassistant.knowledge.model.KnowledgeDocument;
import com.travelassistant.knowledge.repository.KnowledgeChunkRepository;
import com.travelassistant.knowledge.repository.KnowledgeDocumentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(KnowledgeRetrievalService.class)
class KnowledgeRetrievalServiceTest {
    @Autowired
    private KnowledgeRetrievalService service;

    @Autowired
    private KnowledgeDocumentRepository documentRepository;

    @Autowired
    private KnowledgeChunkRepository chunkRepository;

    @Test
    void returnsEnabledChunksMatchingCityAndKeywords() {
        KnowledgeDocument document = saveDocument("Chengdu Guide", true);
        KnowledgeDocument otherDocument = saveDocument("Shanghai Guide", true);
        KnowledgeChunk cityMatch = saveChunk(document, 0, "Chengdu panda base and Jinli walking route", true);
        KnowledgeChunk keywordMatch = saveChunk(document, 1, "Wide and Narrow Alley is ideal for relaxed food tours", true);
        saveChunk(otherDocument, 0, "Shanghai river cruise night view", true);

        List<KnowledgeSearchResult> results = service.search(
                "Chengdu",
                List.of("Wide and Narrow Alley"),
                List.of("food"),
                "relaxed pace"
        );

        assertThat(results).hasSize(2);
        assertThat(results).extracting(KnowledgeSearchResult::getChunkId)
                .containsExactly(keywordMatch.getId(), cityMatch.getId());
        assertThat(results.get(0).getDocumentId()).isEqualTo(document.getId());
        assertThat(results.get(0).getScore()).isGreaterThan(results.get(1).getScore());
    }

    @Test
    void ignoresDisabledDocumentsAndDisabledChunks() {
        KnowledgeDocument enabledDocument = saveDocument("Enabled Chengdu Guide", true);
        KnowledgeDocument disabledDocument = saveDocument("Disabled Chengdu Guide", false);
        KnowledgeChunk enabledChunk = saveChunk(enabledDocument, 0, "Chengdu museum route", true);
        saveChunk(enabledDocument, 1, "Chengdu hidden tea house", false);
        saveChunk(disabledDocument, 0, "Chengdu old street route", true);

        List<KnowledgeSearchResult> results = service.search(
                "chengdu",
                Collections.emptyList(),
                Collections.emptyList(),
                null
        );

        assertThat(results).extracting(KnowledgeSearchResult::getChunkId)
                .containsExactly(enabledChunk.getId());
    }

    @Test
    void returnsEmptyListWhenNoTermsOrNoMatches() {
        KnowledgeDocument document = saveDocument("Chengdu Guide", true);
        saveChunk(document, 0, "Chengdu hotpot and panda route", true);

        assertThat(service.search(" ", Collections.emptyList(), null, null)).isEmpty();
        assertThat(service.search("Hangzhou", List.of("West Lake"), List.of("boating"), "")).isEmpty();
    }

    private KnowledgeDocument saveDocument(String title, boolean enabled) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setTitle(title);
        document.setOriginalFilename(title + ".md");
        document.setFileType("md");
        document.setStoragePath("target/knowledge-uploads/" + title + ".md");
        document.setStatus("ready");
        document.setEnabled(enabled);
        document.setSourceType("upload");
        return documentRepository.save(document);
    }

    private KnowledgeChunk saveChunk(KnowledgeDocument document, int chunkIndex, String content, boolean enabled) {
        KnowledgeChunk chunk = new KnowledgeChunk();
        chunk.setDocument(document);
        chunk.setChunkIndex(chunkIndex);
        chunk.setTitle(document.getTitle());
        chunk.setContent(content);
        chunk.setEnabled(enabled);
        chunk.setTokenCount(content.length());
        return chunkRepository.save(chunk);
    }
}
