package com.travelassistant.knowledge.service;

import com.travelassistant.audit.service.AuditLogService;
import com.travelassistant.knowledge.model.KnowledgeChunk;
import com.travelassistant.knowledge.model.KnowledgeDocument;
import com.travelassistant.knowledge.repository.KnowledgeChunkRepository;
import com.travelassistant.knowledge.repository.KnowledgeDocumentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class KnowledgeDocumentService {
    private static final Path UPLOAD_DIR = Paths.get("target", "knowledge-uploads");

    private final KnowledgeDocumentRepository documentRepository;
    private final KnowledgeChunkRepository chunkRepository;
    private final KnowledgeDocumentParser parser;
    private final KnowledgeChunker chunker;
    private final AuditLogService auditLogService;

    public KnowledgeDocumentService(KnowledgeDocumentRepository documentRepository,
                                    KnowledgeChunkRepository chunkRepository,
                                    KnowledgeDocumentParser parser,
                                    KnowledgeChunker chunker,
                                    AuditLogService auditLogService) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.parser = parser;
        this.chunker = chunker;
        this.auditLogService = auditLogService;
    }

    public List<KnowledgeDocument> listDocuments() {
        return documentRepository.findAllByOrderByCreatedAtDesc();
    }

    public KnowledgeDocument getDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Knowledge document not found"));
    }

    public List<KnowledgeChunk> listChunks(Long documentId) {
        if (!documentRepository.existsById(documentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Knowledge document not found");
        }
        return chunkRepository.findByDocumentIdOrderByChunkIndexAsc(documentId);
    }

    @Transactional
    public KnowledgeDocument upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Knowledge upload file is required");
        }

        String originalFilename = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename()
                : "knowledge.txt";
        String fileType = parser.extensionOf(originalFilename);
        Path storedFile = store(file, originalFilename);

        KnowledgeDocument document = new KnowledgeDocument();
        document.setTitle(stripExtension(originalFilename));
        document.setOriginalFilename(originalFilename);
        document.setFileType(fileType);
        document.setStoragePath(storedFile.toString());
        document.setSourceType("upload");
        document.setEnabled(true);
        document.setStatus("parsing");
        document = documentRepository.save(document);

        try {
            ParsedKnowledgeDocument parsed = parser.parse(storedFile, originalFilename);
            document.setTitle(parsed.getTitle());
            document.setFileType(parsed.getFileType());
            document.setSummary(summaryOf(parsed.getContent()));
            document.setStatus("ready");
            document.setErrorMessage(null);

            List<KnowledgeChunk> chunks = chunker.chunk(parsed.getTitle(), parsed.getContent());
            for (KnowledgeChunk chunk : chunks) {
                chunk.setDocument(document);
                document.getChunks().add(chunk);
            }
            KnowledgeDocument saved = documentRepository.save(document);
            auditLogService.record("knowledge_document.upload", "knowledge_document", saved.getId(), documentDetails(saved));
            return saved;
        } catch (UnsupportedKnowledgeFileTypeException ex) {
            document.setStatus("failed");
            document.setErrorMessage(ex.getMessage());
            KnowledgeDocument failed = documentRepository.save(document);
            throw new KnowledgeDocumentUploadException(failed, ex.getMessage(), ex);
        } catch (IOException | RuntimeException ex) {
            document.setStatus("failed");
            document.setErrorMessage("Failed to parse knowledge document: " + ex.getMessage());
            KnowledgeDocument failed = documentRepository.save(document);
            throw new KnowledgeDocumentUploadException(failed, failed.getErrorMessage(), ex);
        }
    }

    @Transactional
    public KnowledgeDocument setDocumentEnabled(Long id, boolean enabled) {
        KnowledgeDocument document = getDocument(id);
        document.setEnabled(enabled);
        if (!enabled) {
            document.setStatus("disabled");
        } else if ("disabled".equals(document.getStatus())) {
            document.setStatus("ready");
        }
        KnowledgeDocument saved = documentRepository.save(document);
        auditLogService.record(enabled ? "knowledge_document.enable" : "knowledge_document.disable",
                "knowledge_document", saved.getId(), documentDetails(saved));
        return saved;
    }

    @Transactional
    public void deleteDocument(Long id) {
        if (!documentRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Knowledge document not found");
        }
        auditLogService.record("knowledge_document.delete", "knowledge_document", id, "documentId=" + id);
        documentRepository.deleteById(id);
    }

    public KnowledgeChunk getChunk(Long id) {
        return chunkRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Knowledge chunk not found"));
    }

    @Transactional
    public KnowledgeChunk setChunkEnabled(Long id, boolean enabled) {
        KnowledgeChunk chunk = getChunk(id);
        chunk.setEnabled(enabled);
        KnowledgeChunk saved = chunkRepository.save(chunk);
        auditLogService.record(enabled ? "knowledge_chunk.enable" : "knowledge_chunk.disable",
                "knowledge_chunk", saved.getId(), chunkDetails(saved));
        return saved;
    }

    @Transactional
    public void deleteChunk(Long id) {
        if (!chunkRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Knowledge chunk not found");
        }
        auditLogService.record("knowledge_chunk.delete", "knowledge_chunk", id, "chunkId=" + id);
        chunkRepository.deleteById(id);
    }

    private String documentDetails(KnowledgeDocument document) {
        return "title=" + document.getTitle()
                + ", originalFilename=" + document.getOriginalFilename()
                + ", status=" + document.getStatus();
    }

    private String chunkDetails(KnowledgeChunk chunk) {
        return "title=" + chunk.getTitle()
                + ", documentId=" + (chunk.getDocument() == null ? "" : chunk.getDocument().getId());
    }

    private Path store(MultipartFile file, String originalFilename) {
        try {
            Files.createDirectories(UPLOAD_DIR);
            String safeName = Paths.get(originalFilename).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
            String prefix = java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
            Path destination = UPLOAD_DIR.resolve(prefix + "-" + safeName);
            file.transferTo(destination.toFile());
            return destination;
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to store knowledge upload", ex);
        }
    }

    private String stripExtension(String filename) {
        String cleanName = Paths.get(filename).getFileName().toString();
        int dot = cleanName.lastIndexOf('.');
        return dot > 0 ? cleanName.substring(0, dot) : cleanName;
    }

    private String summaryOf(String content) {
        String normalized = content == null ? "" : content.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 300) {
            return normalized;
        }
        return normalized.substring(0, 300);
    }
}
