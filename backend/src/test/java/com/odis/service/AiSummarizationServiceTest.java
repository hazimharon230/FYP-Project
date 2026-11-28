package com.odis.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.odis.entity.DocumentAttachmentEntity;
import com.odis.enums.DocumentCategory;
import com.odis.repository.DocumentAttachmentRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.OutputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiSummarizationServiceTest {

    @TempDir
    Path tempDir;

    @Mock
    private DocumentAttachmentRepository documentAttachmentRepository;

    @Mock
    private HttpClient httpClient;

    @Mock
    private HttpResponse<String> httpResponse;

    private ObjectMapper objectMapper;
    private AiSummarizationService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new AiSummarizationService(
                documentAttachmentRepository,
                objectMapper,
                httpClient,
                "test-api-key",
                "gemini-3.5-flash-lite",
                tempDir.toString()
        );
    }

    @Test
    void testExtractTextFromFile_ExtractsPdfAndDocxAndHandlesMissing() throws Exception {
        // Create sample PDF via PDFBox 3.0.3
        Path pdfPath = tempDir.resolve("offer-letter.pdf");
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(doc, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(50, 700);
                content.showText("Telekom Malaysia Consultancy Offer RM5000");
                content.endText();
            }
            doc.save(pdfPath.toFile());
        }

        String pdfText = service.extractTextFromFile(pdfPath.toString());
        assertTrue(pdfText.contains("Telekom Malaysia Consultancy Offer RM5000"));

        // Create sample DOCX via Apache POI 5.3.0
        Path docxPath = tempDir.resolve("tor.docx");
        try (XWPFDocument xwpf = new XWPFDocument();
             OutputStream os = Files.newOutputStream(docxPath)) {
            XWPFParagraph p = xwpf.createParagraph();
            XWPFRun run = p.createRun();
            run.setText("External Technical Advisory Role for 6 Months");
            xwpf.write(os);
        }

        String docxText = service.extractTextFromFile(docxPath.toString());
        assertTrue(docxText.contains("External Technical Advisory Role for 6 Months"));

        // Missing file returns empty string
        assertEquals("", service.extractTextFromFile(tempDir.resolve("missing.pdf").toString()));
    }

    @Test
    void testExtractTextFromFile_TruncatesAt12000Chars() throws Exception {
        Path docxPath = tempDir.resolve("large.docx");
        String longText = "A".repeat(13_500);
        try (XWPFDocument xwpf = new XWPFDocument();
             OutputStream os = Files.newOutputStream(docxPath)) {
            XWPFParagraph p = xwpf.createParagraph();
            p.createRun().setText(longText);
            xwpf.write(os);
        }

        String extracted = service.extractTextFromFile(docxPath.toString());
        assertEquals(12_000, extracted.length());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSummarizeApplicationDocuments_SuccessSavesGeneratingThenSummary() throws Exception {
        Path docxPath = tempDir.resolve("support.docx");
        try (XWPFDocument xwpf = new XWPFDocument();
             OutputStream os = Files.newOutputStream(docxPath)) {
            xwpf.createParagraph().createRun().setText("Consultancy contract RM4000 for 3 months.");
            xwpf.write(os);
        }

        DocumentAttachmentEntity supportingDoc = DocumentAttachmentEntity.builder()
                .id(15L)
                .fileName("support.docx")
                .filePath(docxPath.toString())
                .documentCategory(DocumentCategory.SUPPORTING_DOCUMENT)
                .build();

        List<String> savedStates = new ArrayList<>();
        when(documentAttachmentRepository.findByApplicationId(3L)).thenReturn(List.of(supportingDoc));
        when(documentAttachmentRepository.save(any(DocumentAttachmentEntity.class))).thenAnswer(inv -> {
            DocumentAttachmentEntity entity = inv.getArgument(0);
            savedStates.add(entity.getAiSummary());
            return entity;
        });

        String geminiResponseJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          { "text": "- External org: Telekom Malaysia\\n- Duration: 3 months" }
                        ]
                      }
                    }
                  ]
                }
                """;
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn(geminiResponseJson);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);

        service.summarizeApplicationDocuments(3L);

        ArgumentCaptor<HttpRequest> reqCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(reqCaptor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest sentReq = reqCaptor.getValue();
        assertEquals(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent",
                sentReq.uri().toString()
        );
        assertEquals("test-api-key", sentReq.headers().firstValue("x-goog-api-key").orElse(null));
        assertEquals(Duration.ofSeconds(30), sentReq.timeout().orElseThrow());

        assertEquals(List.of(
                "GENERATING",
                "- External org: Telekom Malaysia\n- Duration: 3 months"
        ), savedStates);
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSummarizeApplicationDocuments_Non200LogsAndSavesUnavailableGracefully() throws Exception {
        Path docxPath = tempDir.resolve("error-status.docx");
        try (XWPFDocument xwpf = new XWPFDocument();
             OutputStream os = Files.newOutputStream(docxPath)) {
            xwpf.createParagraph().createRun().setText("Sample supporting document content.");
            xwpf.write(os);
        }

        DocumentAttachmentEntity doc = DocumentAttachmentEntity.builder()
                .id(19L)
                .fileName("error-status.docx")
                .filePath(docxPath.toString())
                .documentCategory(DocumentCategory.SUPPORTING_DOCUMENT)
                .build();

        when(documentAttachmentRepository.findByApplicationId(4L)).thenReturn(List.of(doc));
        when(documentAttachmentRepository.save(any(DocumentAttachmentEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(httpResponse.statusCode()).thenReturn(403);
        when(httpResponse.body()).thenReturn("{\"error\":{\"message\":\"API key invalid\"}}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);

        assertDoesNotThrow(() -> service.summarizeApplicationDocuments(4L));
        assertEquals("Summary temporarily unavailable", doc.getAiSummary());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSummarizeApplicationDocuments_TimeoutSavesUnavailableGracefully() throws Exception {
        Path docxPath = tempDir.resolve("timeout.docx");
        try (XWPFDocument xwpf = new XWPFDocument();
             OutputStream os = Files.newOutputStream(docxPath)) {
            xwpf.createParagraph().createRun().setText("Sample supporting document content.");
            xwpf.write(os);
        }

        DocumentAttachmentEntity doc = DocumentAttachmentEntity.builder()
                .id(20L)
                .fileName("timeout.docx")
                .filePath(docxPath.toString())
                .documentCategory(DocumentCategory.SUPPORTING_DOCUMENT)
                .build();

        when(documentAttachmentRepository.findByApplicationId(5L)).thenReturn(List.of(doc));
        when(documentAttachmentRepository.save(any(DocumentAttachmentEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new HttpTimeoutException("request timed out"));

        assertDoesNotThrow(() -> service.summarizeApplicationDocuments(5L));
        assertEquals("Summary temporarily unavailable", doc.getAiSummary());
    }

    @Test
    void testSummarizeApplicationDocuments_BlankTextSkipsApiAndSavesUnavailable() throws Exception {
        DocumentAttachmentEntity missingFileDoc = DocumentAttachmentEntity.builder()
                .id(21L)
                .fileName("scanned.pdf")
                .filePath(tempDir.resolve("nonexistent.pdf").toString())
                .documentCategory(DocumentCategory.SUPPORTING_DOCUMENT)
                .build();

        when(documentAttachmentRepository.findByApplicationId(6L)).thenReturn(List.of(missingFileDoc));
        when(documentAttachmentRepository.save(any(DocumentAttachmentEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        service.summarizeApplicationDocuments(6L);

        verifyNoInteractions(httpClient);
        assertEquals("Summary temporarily unavailable", missingFileDoc.getAiSummary());
    }
}
