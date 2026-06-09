package com.travelassistant.knowledge.service;

import com.travelassistant.knowledge.model.KnowledgeChunk;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgeChunker {
    private static final int TARGET_CHARS = 900;
    private static final int MAX_CHARS = 1200;

    public List<KnowledgeChunk> chunk(String title, String content) {
        List<KnowledgeChunk> chunks = new ArrayList<>();
        if (!StringUtils.hasText(content)) {
            return chunks;
        }

        String[] paragraphs = content.replace("\r\n", "\n").split("\\n\\s*\\n");
        StringBuilder current = new StringBuilder();
        for (String paragraph : paragraphs) {
            String normalized = paragraph.trim();
            if (!StringUtils.hasText(normalized)) {
                continue;
            }
            if (current.length() > 0 && current.length() + normalized.length() + 2 > TARGET_CHARS) {
                addChunk(chunks, title, current.toString());
                current.setLength(0);
            }
            while (normalized.length() > MAX_CHARS) {
                int take = Math.min(MAX_CHARS, normalized.length());
                addChunk(chunks, title, normalized.substring(0, take));
                normalized = normalized.substring(take).trim();
            }
            if (StringUtils.hasText(normalized)) {
                if (current.length() > 0) {
                    current.append("\n\n");
                }
                current.append(normalized);
            }
        }
        if (current.length() > 0) {
            addChunk(chunks, title, current.toString());
        }
        return chunks;
    }

    private void addChunk(List<KnowledgeChunk> chunks, String title, String content) {
        KnowledgeChunk chunk = new KnowledgeChunk();
        chunk.setChunkIndex(chunks.size());
        chunk.setTitle(title);
        chunk.setContent(content.trim());
        chunk.setEnabled(true);
        chunk.setTokenCount(estimateTokenCount(content));
        chunks.add(chunk);
    }

    private int estimateTokenCount(String content) {
        return Math.max(1, content.trim().length());
    }
}
