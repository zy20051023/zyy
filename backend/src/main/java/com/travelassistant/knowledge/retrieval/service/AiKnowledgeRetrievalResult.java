package com.travelassistant.knowledge.retrieval.service;

public class AiKnowledgeRetrievalResult {
    private final String title;
    private final String content;
    private final String provider;

    public AiKnowledgeRetrievalResult(String title, String content, String provider) {
        this.title = title;
        this.content = content;
        this.provider = provider;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getProvider() {
        return provider;
    }
}
