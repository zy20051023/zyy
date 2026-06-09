package com.travelassistant.knowledge.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KnowledgeDocumentParserTest {
    private final KnowledgeDocumentParser parser = new KnowledgeDocumentParser();

    @TempDir
    Path tempDir;

    @Test
    void parsesUtf8TxtFiles() throws Exception {
        Path file = tempDir.resolve("tips.txt");
        Files.write(file, "Line one\nLine two".getBytes(StandardCharsets.UTF_8));

        ParsedKnowledgeDocument parsed = parser.parse(file, "tips.txt");

        assertThat(parsed.getTitle()).isEqualTo("tips");
        assertThat(parsed.getContent()).contains("Line one").contains("Line two");
        assertThat(parsed.getFileType()).isEqualTo("txt");
    }

    @Test
    void parsesMarkdownFilesAsPlainText() throws Exception {
        Path file = tempDir.resolve("guide.md");
        Files.write(file, "# Chengdu\n\nBring comfortable shoes.".getBytes(StandardCharsets.UTF_8));

        ParsedKnowledgeDocument parsed = parser.parse(file, "guide.md");

        assertThat(parsed.getTitle()).isEqualTo("guide");
        assertThat(parsed.getContent()).contains("# Chengdu").contains("comfortable shoes");
        assertThat(parsed.getFileType()).isEqualTo("md");
    }

    @Test
    void parsesPdfFiles() throws Exception {
        Path file = tempDir.resolve("guide.pdf");
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                contentStream.newLineAtOffset(100, 700);
                contentStream.showText("PDF travel guide");
                contentStream.newLineAtOffset(0, -20);
                contentStream.showText("Pack light");
                contentStream.endText();
            }
            document.save(file.toFile());
        }

        ParsedKnowledgeDocument parsed = parser.parse(file, "guide.pdf");

        assertThat(parsed.getTitle()).isEqualTo("guide");
        assertThat(parsed.getContent()).contains("PDF travel guide").contains("Pack light");
        assertThat(parsed.getFileType()).isEqualTo("pdf");
    }

    @Test
    void parsesDocxFiles() throws Exception {
        Path file = tempDir.resolve("packing.docx");
        try (XWPFDocument document = new XWPFDocument();
             OutputStream outputStream = Files.newOutputStream(file)) {
            XWPFParagraph title = document.createParagraph();
            title.createRun().setText("DOCX itinerary notes");
            XWPFParagraph body = document.createParagraph();
            body.createRun().setText("Reserve train tickets early.");
            document.write(outputStream);
        }

        ParsedKnowledgeDocument parsed = parser.parse(file, "packing.docx");

        assertThat(parsed.getTitle()).isEqualTo("packing");
        assertThat(parsed.getContent()).contains("DOCX itinerary notes").contains("Reserve train tickets early.");
        assertThat(parsed.getFileType()).isEqualTo("docx");
    }

    @Test
    void rejectsUnsupportedFileTypesClearly() throws Exception {
        Path file = tempDir.resolve("guide.xlsx");
        Files.write(file, "not supported".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> parser.parse(file, "guide.xlsx"))
                .isInstanceOf(UnsupportedKnowledgeFileTypeException.class)
                .hasMessageContaining("Unsupported knowledge file type");
    }
}
