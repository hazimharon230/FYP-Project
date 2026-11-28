package com.odis.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.odis.entity.DocumentAttachmentEntity;
import com.odis.enums.DocumentCategory;
import com.odis.repository.DocumentAttachmentRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class AiSummarizationService {

    private static final Logger log = LoggerFactory.getLogger(AiSummarizationService.class);

    public static final String STATUS_GENERATING = "GENERATING";
    public static final String SUMMARY_UNAVAILABLE = "Summary temporarily unavailable";

    private static final int MAX_EXTRACTED_CHARS = 12_000;
    private static final Duration API_TIMEOUT = Duration.ofSeconds(30);

    private static final String SUMMARY_PROMPT =
            "Summarize this external duty supporting document concisely in 3-5 bullet points for the UUM Integrity Unit "
                    + "and Vice-Chancellor Office. Highlight: (1) External organization & appointed role, "
                    + "(2) Duration & time commitment, (3) Remuneration/financial terms, and "
                    + "(4) Any potential conflict of interest with university duties.";

    private final DocumentAttachmentRepository documentAttachmentRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.model:gemini-3.5-flash-lite}")
    private String geminiModel;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @Autowired
    public AiSummarizationService(DocumentAttachmentRepository documentAttachmentRepository,
                                  ObjectMapper objectMapper) {
        this.documentAttachmentRepository = documentAttachmentRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(API_TIMEOUT)
                .build();
    }

    AiSummarizationService(DocumentAttachmentRepository documentAttachmentRepository,
                           ObjectMapper objectMapper,
                           HttpClient httpClient,
                           String geminiApiKey,
                           String geminiModel,
                           String uploadDir) {
        this.documentAttachmentRepository = documentAttachmentRepository;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
        this.geminiApiKey = geminiApiKey;
        this.geminiModel = geminiModel;
        this.uploadDir = uploadDir;
    }

    public String extractTextFromFile(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return "";
        }

        try {
            Path path = Paths.get(filePath).normalize();
            if (!path.isAbsolute() && uploadDir != null && !uploadDir.isBlank()) {
                Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
                if (!Files.exists(path)) {
                    path = baseDir.resolve(path).normalize();
                }
            }

            if (!Files.exists(path) || !Files.isReadable(path)) {
                log.warn("Document file not found or unreadable for summarization: {}", filePath);
                return "";
            }

            String lowerPath = filePath.toLowerCase();
            String extracted;

            if (lowerPath.endsWith(".pdf")) {
                try (PDDocument document = Loader.loadPDF(path.toFile())) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    extracted = stripper.getText(document);
                }
            } else if (lowerPath.endsWith(".docx")) {
                try (InputStream is = Files.newInputStream(path);
                     XWPFDocument doc = new XWPFDocument(is);
                     XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                    extracted = extractor.getText();
                }
            } else {
                return "";
            }

            if (extracted == null) {
                return "";
            }

            String trimmed = extracted.trim();
            if (trimmed.isEmpty()) {
                return "";
            }

            if (trimmed.length() > MAX_EXTRACTED_CHARS) {
                return trimmed.substring(0, MAX_EXTRACTED_CHARS);
            }
            return trimmed;
        } catch (Exception e) {
            log.warn("Failed to extract text from document '{}': {}", filePath, e.getMessage());
            return "";
        }
    }

    @Async
    public void summarizeApplicationDocuments(Long applicationId) {
        if (applicationId == null) {
            return;
        }

        List<DocumentAttachmentEntity> allDocs = documentAttachmentRepository.findByApplicationId(applicationId);
        if (allDocs == null || allDocs.isEmpty()) {
            log.info("No document attachments found for application ID {} to summarize.", applicationId);
            return;
        }

        List<DocumentAttachmentEntity> supportingDocs = allDocs.stream()
                .filter(d -> d.getDocumentCategory() == DocumentCategory.SUPPORTING_DOCUMENT)
                .toList();

        List<DocumentAttachmentEntity> targetDocs = supportingDocs.isEmpty() ? allDocs : supportingDocs;

        for (DocumentAttachmentEntity doc : targetDocs) {
            summarizeSingleDocument(doc);
        }
    }

    private void summarizeSingleDocument(DocumentAttachmentEntity doc) {
        try {
            doc.setAiSummary(STATUS_GENERATING);
            documentAttachmentRepository.save(doc);

            String extractedText = extractTextFromFile(doc.getFilePath());
            if (extractedText.isBlank()) {
                log.error("Extracted text is empty (charCount={}) for document ID {} ('{}'). Marking summary unavailable.",
                        extractedText.length(), doc.getId(), doc.getFileName());
                doc.setAiSummary(SUMMARY_UNAVAILABLE);
                documentAttachmentRepository.save(doc);
                return;
            }
            log.info("Extracted {} characters from document ID {} ('{}').",
                    extractedText.length(), doc.getId(), doc.getFileName());

            if (geminiApiKey == null || geminiApiKey.isBlank()) {
                log.error("Gemini API key is not configured. Extracted charCount={}. Marking summary unavailable for document ID {}.",
                        extractedText.length(), doc.getId());
                doc.setAiSummary(SUMMARY_UNAVAILABLE);
                documentAttachmentRepository.save(doc);
                return;
            }

            String summary = callGeminiApi(extractedText);
            if (summary != null && !summary.isBlank()) {
                doc.setAiSummary(summary.trim());
            } else {
                log.error("Gemini API returned empty summary text for document ID {} ('{}').",
                        doc.getId(), doc.getFileName());
                doc.setAiSummary(SUMMARY_UNAVAILABLE);
            }
            documentAttachmentRepository.save(doc);
            log.info("Completed AI summarization for document ID {} ('{}').", doc.getId(), doc.getFileName());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            log.error("AI summarization interrupted for document ID {}", doc.getId(), ie);
            saveUnavailableGracefully(doc);
        } catch (Exception e) {
            log.error("AI summarization failed for document ID {}: {}", doc.getId(), e.getMessage());
            saveUnavailableGracefully(doc);
        }
    }

    private String callGeminiApi(String extractedText) throws Exception {
        String modelName = (geminiModel != null && !geminiModel.isBlank()) ? geminiModel.trim() : "gemini-3.5-flash-lite";
        String encodedModel = URLEncoder.encode(modelName, StandardCharsets.UTF_8);
        String url = String.format(
                "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent",
                encodedModel
        );

        String fullPrompt = SUMMARY_PROMPT + "\n\nDocument Content:\n" + extractedText;
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", fullPrompt)))
                )
        );
        String jsonPayload = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(API_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", geminiApiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            log.error("Gemini API error: status={}, responseBody={}", response.statusCode(), response.body());
            throw new IllegalStateException("Gemini API returned HTTP status " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            return "";
        }

        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (JsonNode part : parts) {
            String text = part.path("text").asText("");
            if (!text.isBlank()) {
                if (!sb.isEmpty()) {
                    sb.append("\n");
                }
                sb.append(text);
            }
        }
        return sb.toString();
    }

    private void saveUnavailableGracefully(DocumentAttachmentEntity doc) {
        try {
            doc.setAiSummary(SUMMARY_UNAVAILABLE);
            documentAttachmentRepository.save(doc);
        } catch (Exception saveEx) {
            log.error("Failed to save fallback summary status for document ID {}: {}", doc.getId(), saveEx.getMessage());
        }
    }
}
