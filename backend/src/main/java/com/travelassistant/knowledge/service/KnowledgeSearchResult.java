package com.travelassistant.knowledge.service;

public class KnowledgeSearchResult {
    private final String title;
    private final String content;
    private final int score;
    private final Long chunkId;
    private final Long documentId;

    public KnowledgeSearchResult(String title, String content, int score, Long chunkId, Long documentId) {
        this.title = title;
        this.content = content;
        this.score = score;
        this.chunkId = chunkId;
        this.documentId = documentId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public int getScore() {
        return score;
    }

    public Long getChunkId() {
        return chunkId;
    }

    public Long getDocumentId() {
        return documentId;
    }
}
