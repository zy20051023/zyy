package com.travelassistant.knowledge.service;

public class ParsedKnowledgeDocument {
    private final String title;
    private final String content;
    private final String fileType;

    public ParsedKnowledgeDocument(String title, String content, String fileType) {
        this.title = title;
        this.content = content;
        this.fileType = fileType;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getFileType() {
        return fileType;
    }
}
