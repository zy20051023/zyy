package com.travelassistant.knowledge.retrieval.repository;

import com.travelassistant.knowledge.retrieval.model.AiRetrievalConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiRetrievalConfigRepository extends JpaRepository<AiRetrievalConfig, Long> {
    List<AiRetrievalConfig> findAllByOrderByPriorityAscIdAsc();
}
