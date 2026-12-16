package com.team9.studentplacementportalbackend.student.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class ResumeStorageService {
    private final Path storageDirectory;
    private final String provider;
    private final String bucket;
    private final RestClient supabaseStorage;

    @Autowired
    public ResumeStorageService(
            @Value("${app.student.resume-storage-provider:local}") String provider,
            @Value("${app.student.supabase.url:}") String supabaseUrl,
            @Value("${app.student.supabase.secret-key:}") String secretKey,
            @Value("${app.student.supabase.resume-bucket:Student_Placement_Portal_resume}") String bucket,
            @Value("${app.student.resume-storage-directory:uploads/resumes}") String storageDirectory) {
        this(provider, supabaseUrl, secretKey, bucket, storageDirectory, RestClient.builder());
    }

    ResumeStorageService(
            String provider,
            String supabaseUrl,
            String secretKey,
            String bucket,
            String storageDirectory,
            RestClient.Builder restClientBuilder) {
        this.provider = provider.trim().toLowerCase(Locale.ROOT);
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
        this.bucket = bucket;

        if ("supabase".equals(this.provider)) {
            if (supabaseUrl.isBlank() || secretKey.isBlank() || bucket.isBlank()) {
                throw new IllegalStateException(
                        "Supabase resume storage requires SUPABASE_URL, "
                                + "SUPABASE_SECRET_KEY, and SUPABASE_RESUME_BUCKET");
            }
            this.supabaseStorage = restClientBuilder.clone()
                    .baseUrl(supabaseUrl.replaceAll("/+$", "") + "/storage/v1")
                    .defaultHeader("apikey", secretKey)
                    .build();
        } else if ("local".equals(this.provider)) {
            this.supabaseStorage = null;
        } else {
            throw new IllegalStateException("RESUME_STORAGE_PROVIDER must be 'local' or 'supabase'");
        }
    }

    public UUID store(MultipartFile file) throws IOException {
        try (InputStream input = file.getInputStream()) {
            byte[] signature = input.readNBytes(5);
            if (!new String(signature, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) {
                throw new IllegalArgumentException("The uploaded file is not a valid PDF");
            }
        }

        UUID fileId = UUID.randomUUID();
        if ("supabase".equals(provider)) {
            try {
                supabaseStorage.post()
                        .uri("/object/{bucket}/{objectName}", bucket, objectName(fileId))
                        .contentType(MediaType.APPLICATION_PDF)
                        .header("x-upsert", "false")
                        .body(file.getBytes())
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientException exception) {
                throw new IOException("Supabase Storage could not store the resume", exception);
            }
        } else {
            Files.createDirectories(storageDirectory);
            file.transferTo(storageDirectory.resolve(objectName(fileId)).toFile());
        }
        return fileId;
    }

    public byte[] find(UUID fileId) throws IOException {
        if ("supabase".equals(provider)) {
            try {
                byte[] content = supabaseStorage.get()
                        .uri("/object/{bucket}/{objectName}", bucket, objectName(fileId))
                        .retrieve()
                        .body(byte[].class);
                if (content == null) {
                    throw new IOException("Supabase Storage returned an empty resume");
                }
                return content;
            } catch (RestClientResponseException exception) {
                if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                    throw new NoSuchFileException(objectName(fileId));
                }
                throw new IOException("Supabase Storage could not read the resume", exception);
            } catch (RestClientException exception) {
                throw new IOException("Supabase Storage could not read the resume", exception);
            }
        }

        Path resume = storageDirectory.resolve(objectName(fileId)).normalize();
        if (!resume.startsWith(storageDirectory) || !Files.isRegularFile(resume)) {
            throw new NoSuchFileException(resume.toString());
        }
        return Files.readAllBytes(resume);
    }

    private String objectName(UUID fileId) {
        return fileId + ".pdf";
    }
}
