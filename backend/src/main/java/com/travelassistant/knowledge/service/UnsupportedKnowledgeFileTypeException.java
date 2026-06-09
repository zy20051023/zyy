package com.travelassistant.knowledge.service;

public class UnsupportedKnowledgeFileTypeException extends RuntimeException {
    public UnsupportedKnowledgeFileTypeException(String fileType) {
        super("Unsupported knowledge file type: " + fileType + ". First version supports .txt and .md only.");
    }
}
