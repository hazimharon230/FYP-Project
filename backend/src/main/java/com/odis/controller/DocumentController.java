package com.odis.controller;

import com.odis.entity.DocumentAttachmentEntity;
import com.odis.enums.DocumentCategory;
import com.odis.exception.ResourceNotFoundException;
import com.odis.repository.DocumentAttachmentRepository;
import com.odis.service.DocumentStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    private final DocumentStorageService storageService;
    private final DocumentAttachmentRepository attachmentRepository;

    public DocumentController(DocumentStorageService storageService,
                              DocumentAttachmentRepository attachmentRepository) {
        this.storageService = storageService;
        this.attachmentRepository = attachmentRepository;
    }

    /**
     * Upload document endpoint: saves file and returns DocumentAttachmentEntity.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentAttachmentEntity> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("category") String categoryStr) {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Fail yang dimuat naik tidak boleh kosong.");
        }

        DocumentCategory category;
        try {
            category = DocumentCategory.valueOf(categoryStr.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            category = DocumentCategory.SUPPORTING_DOCUMENT;
        }

        // Save file to disk
        String storedPath = storageService.storeFile(file);
        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        DocumentAttachmentEntity attachment = DocumentAttachmentEntity.builder()
                .fileName(originalFilename)
                .filePath(storedPath)
                .fileType(contentType)
                .fileSize(file.getSize())
                .documentCategory(category)
                .build();

        DocumentAttachmentEntity saved = attachmentRepository.save(attachment);
        log.info("Document uploaded successfully: ID {}, name: {}, category: {}", saved.getId(), saved.getFileName(), category);

        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    /**
     * Inline view endpoint: streams file with Content-Disposition: inline.
     */
    @GetMapping("/{id}/view")
    public ResponseEntity<Resource> viewDocument(@PathVariable("id") Long id) {
        DocumentAttachmentEntity attachment = attachmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document attachment not found with id: " + id));

        Resource resource = storageService.loadFileAsResource(attachment.getFilePath());
        MediaType mediaType = storageService.resolveMediaType(attachment.getFileName());

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + attachment.getFileName() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .body(resource);
    }

    /**
     * Delete document endpoint: deletes DocumentAttachmentEntity record and physical file.
     */
    @DeleteMapping("/{id}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Void> deleteDocument(@PathVariable("id") Long id) {
        DocumentAttachmentEntity attachment = attachmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document attachment not found with id: " + id));

        // Delete physical file from storage
        storageService.deleteFile(attachment.getFilePath());

        // Disassociate from application if linked
        if (attachment.getApplication() != null) {
            attachment.getApplication().getAttachments().remove(attachment);
            attachment.setApplication(null);
        }

        // Delete database record
        attachmentRepository.delete(attachment);
        log.info("Document deleted successfully: ID {}", id);

        return ResponseEntity.ok().build();
    }
}
