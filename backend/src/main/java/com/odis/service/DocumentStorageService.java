package com.odis.service;

import com.odis.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private static final Logger log = LoggerFactory.getLogger(DocumentStorageService.class);

    private final Path uploadLocation;

    public DocumentStorageService(@Value("${file.upload-dir:uploads}") String uploadDir) {
        this.uploadLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(uploadLocation);
            log.info("Initialized document storage directory at: {}", uploadLocation);
        } catch (IOException e) {
            log.error("Could not create document storage directory: {}", uploadLocation, e);
            throw new RuntimeException("Could not create upload directory!", e);
        }
    }

    /**
     * Saves a multipart file into the uploads directory with a unique filename.
     * Returns the relative/stored file path.
     */
    public String storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Cannot store an empty file.");
        }

        String rawFilename = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
        // Clean any path traversal sequences
        if (rawFilename.contains("..")) {
            throw new IllegalArgumentException("Cannot store file with relative path sequence: " + rawFilename);
        }

        String storedFileName = UUID.randomUUID() + "_" + rawFilename.replaceAll("[^a-zA-Z0-9.\\-_]", "_");
        Path targetPath = this.uploadLocation.resolve(storedFileName);

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("Stored file: {} (size: {} bytes)", storedFileName, file.getSize());
            return targetPath.toString();
        } catch (IOException e) {
            log.error("Failed to store file: {}", rawFilename, e);
            throw new RuntimeException("Failed to store file " + rawFilename, e);
        }
    }

    /**
     * Loads a file from disk as a Resource.
     */
    public Resource loadFileAsResource(String filePath) {
        try {
            Path path = Paths.get(filePath).normalize();
            Resource resource = new UrlResource(path.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new ResourceNotFoundException("File not found or unreadable: " + filePath);
            }
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("File path invalid: " + filePath);
        }
    }

    /**
     * Determines MediaType from filename extension (.pdf, .docx, .png, .jpg, etc.)
     */
    public MediaType resolveMediaType(String fileName) {
        if (fileName == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        } else if (lower.endsWith(".docx")) {
            return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        } else if (lower.endsWith(".doc")) {
            return MediaType.parseMediaType("application/msword");
        } else if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        } else if (lower.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }

        return MediaType.APPLICATION_OCTET_STREAM;
    }

    /**
     * Deletes a file from disk if it exists.
     */
    public void deleteFile(String filePath) {
        if (filePath == null || filePath.isBlank()) return;
        try {
            Path path = Paths.get(filePath).normalize();
            if (!path.isAbsolute()) {
                path = this.uploadLocation.resolve(path).normalize();
            }
            Files.deleteIfExists(path);
            log.info("Deleted file: {}", path);
        } catch (IOException e) {
            log.warn("Failed to delete file from disk: {}", filePath, e);
        }
    }
}
