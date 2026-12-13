package com.team9.studentplacementportalbackend.student.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class ResumeStorageService {
    private final Path storageDirectory;

    public ResumeStorageService(
            @Value("${app.student.resume-storage-directory:uploads/resumes}") String storageDirectory) {
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    public UUID store(MultipartFile file) throws IOException {
        try (InputStream input = file.getInputStream()) {
            byte[] signature = input.readNBytes(5);
            if (!new String(signature, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) {
                throw new IllegalArgumentException("The uploaded file is not a valid PDF");
            }
        }

        Files.createDirectories(storageDirectory);
        UUID fileId = UUID.randomUUID();
        file.transferTo(storageDirectory.resolve(fileId + ".pdf").toFile());
        return fileId;
    }

    public Path find(UUID fileId) throws IOException {
        Path resume = storageDirectory.resolve(fileId + ".pdf").normalize();
        if (!resume.startsWith(storageDirectory) || !Files.isRegularFile(resume)) {
            throw new java.nio.file.NoSuchFileException(resume.toString());
        }
        return resume;
    }
}
