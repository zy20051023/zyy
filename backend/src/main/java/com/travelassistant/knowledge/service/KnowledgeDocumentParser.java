package com.travelassistant.knowledge.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class KnowledgeDocumentParser {
    public ParsedKnowledgeDocument parse(Path file, String originalFilename) throws IOException {
        String fileType = extensionOf(originalFilename);
        String content;
        if ("txt".equals(fileType) || "md".equals(fileType)) {
            content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } else if ("pdf".equals(fileType)) {
            content = parsePdf(file);
        } else if ("docx".equals(fileType)) {
            content = parseDocx(file);
        } else {
            throw new UnsupportedKnowledgeFileTypeException(fileType);
        }
        return new ParsedKnowledgeDocument(titleFrom(originalFilename), content, fileType);
    }

    private String parsePdf(Path file) throws IOException {
        try (PDDocument document = PDDocument.load(file.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String parseDocx(Path file) throws IOException {
        try (InputStream inputStream = Files.newInputStream(file);
             XWPFDocument document = new XWPFDocument(inputStream)) {
            return document.getParagraphs().stream()
                    .map(XWPFParagraph::getText)
                    .collect(Collectors.joining(System.lineSeparator()));
        }
    }

    public String extensionOf(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String titleFrom(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "Untitled";
        }
        String cleanName = Path.of(filename).getFileName().toString();
        int dot = cleanName.lastIndexOf('.');
        String title = dot > 0 ? cleanName.substring(0, dot) : cleanName;
        return StringUtils.hasText(title) ? title : "Untitled";
    }
}
