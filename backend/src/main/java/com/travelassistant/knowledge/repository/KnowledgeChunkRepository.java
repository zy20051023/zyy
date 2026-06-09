package com.travelassistant.knowledge.repository;

import com.travelassistant.knowledge.model.KnowledgeChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {
    List<KnowledgeChunk> findByDocumentIdOrderByChunkIndexAsc(Long documentId);

    @Query("select chunk from KnowledgeChunk chunk join fetch chunk.document document " +
            "where chunk.enabled = true and document.enabled = true")
    List<KnowledgeChunk> findEnabledChunksWithEnabledDocument();

    void deleteByDocumentId(Long documentId);
}
