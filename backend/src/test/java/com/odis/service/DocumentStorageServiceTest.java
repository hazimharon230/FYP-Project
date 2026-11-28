package com.odis.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DocumentStorageServiceTest {

    @TempDir
    Path tempDir;

    private DocumentStorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new DocumentStorageService(tempDir.toString());
        storageService.init();
    }

    @Test
    void testStoreFileAndLoadResource() throws IOException {
        byte[] content = "Sample PDF content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-document.pdf",
                "application/pdf",
                content
        );

        String storedPath = storageService.storeFile(file);
        assertNotNull(storedPath);

        Resource resource = storageService.loadFileAsResource(storedPath);
        assertTrue(resource.exists());
        assertTrue(resource.isReadable());
        assertEquals(content.length, resource.contentLength());
    }

    @Test
    void testResolveMediaType() {
        assertEquals(MediaType.APPLICATION_PDF, storageService.resolveMediaType("paper.pdf"));
        assertEquals(MediaType.IMAGE_PNG, storageService.resolveMediaType("photo.png"));
        assertEquals(MediaType.IMAGE_JPEG, storageService.resolveMediaType("scan.jpg"));
        assertEquals(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
                storageService.resolveMediaType("letter.docx"));
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, storageService.resolveMediaType("unknown.xyz"));
    }
}
