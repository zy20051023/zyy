package com.travelassistant.knowledge.repository;

import com.travelassistant.knowledge.model.KnowledgeChunk;
import com.travelassistant.knowledge.model.KnowledgeDocument;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class KnowledgeRepositoryTest {
    @Autowired
    private KnowledgeDocumentRepository documentRepository;

    @Autowired
    private KnowledgeChunkRepository chunkRepository;

    @Test
    void savesDocumentAndFindsChunksByDocumentId() {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setTitle("Chengdu Guide");
        document.setOriginalFilename("chengdu.md");
        document.setFileType("md");
        document.setStoragePath("target/knowledge-uploads/chengdu.md");
        document.setStatus("ready");
        document.setEnabled(true);
        document.setSourceType("upload");
        document = documentRepository.save(document);

        KnowledgeChunk first = new KnowledgeChunk();
        first.setDocument(document);
        first.setChunkIndex(0);
        first.setTitle("Chengdu Guide");
        first.setContent("Visit Kuanzhai Alley in the morning.");
        first.setEnabled(true);
        first.setTokenCount(35);

        KnowledgeChunk second = new KnowledgeChunk();
        second.setDocument(document);
        second.setChunkIndex(1);
        second.setTitle("Chengdu Guide");
        second.setContent("Try hotpot near Chunxi Road.");
        second.setEnabled(true);
        second.setTokenCount(28);

        chunkRepository.save(first);
        chunkRepository.save(second);

        List<KnowledgeChunk> chunks = chunkRepository.findByDocumentIdOrderByChunkIndexAsc(document.getId());

        assertThat(chunks).extracting(KnowledgeChunk::getContent)
                .containsExactly("Visit Kuanzhai Alley in the morning.", "Try hotpot near Chunxi Road.");
    }
}
