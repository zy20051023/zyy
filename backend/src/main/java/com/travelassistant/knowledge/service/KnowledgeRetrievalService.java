package com.travelassistant.knowledge.service;

import com.travelassistant.knowledge.model.KnowledgeChunk;
import com.travelassistant.knowledge.model.KnowledgeDocument;
import com.travelassistant.knowledge.repository.KnowledgeChunkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class KnowledgeRetrievalService {
    private static final int MAX_RESULTS = 5;

    private final KnowledgeChunkRepository chunkRepository;

    public KnowledgeRetrievalService(KnowledgeChunkRepository chunkRepository) {
        this.chunkRepository = chunkRepository;
    }

    @Transactional(readOnly = true)
    public List<KnowledgeSearchResult> search(String city,
                                              List<String> scenicNames,
                                              List<String> preferences,
                                              String specialNeeds) {
        Set<String> terms = normalizedTerms(city, scenicNames, preferences, specialNeeds);
        if (terms.isEmpty()) {
            return List.of();
        }

        return chunkRepository.findEnabledChunksWithEnabledDocument().stream()
                .map(chunk -> toResult(chunk, terms))
                .filter(result -> result.getScore() > 0)
                .sorted(Comparator.comparingInt(KnowledgeSearchResult::getScore).reversed()
                        .thenComparing(KnowledgeSearchResult::getChunkId))
                .limit(MAX_RESULTS)
                .collect(Collectors.toList());
    }

    private Set<String> normalizedTerms(String city,
                                        List<String> scenicNames,
                                        List<String> preferences,
                                        String specialNeeds) {
        Set<String> terms = new LinkedHashSet<>();
        addTerm(terms, city);
        addTerms(terms, scenicNames);
        addTerms(terms, preferences);
        addTerm(terms, specialNeeds);
        return terms;
    }

    private void addTerms(Set<String> terms, List<String> values) {
        if (values == null) {
            return;
        }
        values.forEach(value -> addTerm(terms, value));
    }

    private void addTerm(Set<String> terms, String value) {
        if (value == null) {
            return;
        }
        String term = value.trim().toLowerCase(Locale.ROOT);
        if (!term.isEmpty()) {
            terms.add(term);
        }
    }

    private KnowledgeSearchResult toResult(KnowledgeChunk chunk, Set<String> terms) {
        KnowledgeDocument document = chunk.getDocument();
        String title = valueOrEmpty(chunk.getTitle());
        if (title.isEmpty()) {
            title = valueOrEmpty(document.getTitle());
        }
        String content = valueOrEmpty(chunk.getContent());
        String haystack = (title + " " + content).toLowerCase(Locale.ROOT);
        int score = terms.stream()
                .mapToInt(term -> countOccurrences(haystack, term))
                .sum();

        return new KnowledgeSearchResult(title, content, score, chunk.getId(), document.getId());
    }

    private int countOccurrences(String haystack, String needle) {
        int count = 0;
        int fromIndex = 0;
        while (fromIndex < haystack.length()) {
            int index = haystack.indexOf(needle, fromIndex);
            if (index < 0) {
                return count;
            }
            count++;
            fromIndex = index + needle.length();
        }
        return count;
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
