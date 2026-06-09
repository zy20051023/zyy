package com.travelassistant.knowledge.service;

import com.travelassistant.knowledge.model.KnowledgeDocument;

public class KnowledgeDocumentUploadException extends RuntimeException {
    private final KnowledgeDocument document;

    public KnowledgeDocumentUploadException(KnowledgeDocument document, String message, Throwable cause) {
        super(message, cause);
        this.document = document;
    }

    public KnowledgeDocument getDocument() {
        return document;
    }
}
