package com.team9.studentplacementportalbackend.student.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResumeStorageServiceTest {
    private static final String SUPABASE_URL = "https://project.supabase.co";
    private static final String BUCKET = "Student_Placement_Portal_resume";
    private static final String SECRET_KEY = "sb_secret_server-only-test-key";

    @Test
    void storesAndFindsResumeInConfiguredSupabaseBucket() throws IOException {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ResumeStorageService storage = new ResumeStorageService(
                "supabase", SUPABASE_URL, SECRET_KEY, BUCKET,
                "target/test-resumes", builder);
        byte[] pdf = "%PDF-1.4\nResume".getBytes(StandardCharsets.US_ASCII);

        server.expect(MockRestRequestMatchers.requestTo(
                        org.hamcrest.Matchers.startsWith(
                                SUPABASE_URL + "/storage/v1/object/" + BUCKET + "/")))
                .andExpect(MockRestRequestMatchers.method(HttpMethod.POST))
                .andExpect(MockRestRequestMatchers.header("apikey", SECRET_KEY))
                .andExpect(MockRestRequestMatchers.content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(MockRestRequestMatchers.content().bytes(pdf))
                .andRespond(MockRestResponseCreators.withSuccess());

        server.expect(MockRestRequestMatchers.requestTo(
                        org.hamcrest.Matchers.startsWith(
                                SUPABASE_URL + "/storage/v1/object/" + BUCKET + "/")))
                .andExpect(MockRestRequestMatchers.method(HttpMethod.GET))
                .andExpect(MockRestRequestMatchers.header("apikey", SECRET_KEY))
                .andRespond(MockRestResponseCreators.withSuccess(pdf, MediaType.APPLICATION_PDF));

        UUID fileId = storage.store(new MockMultipartFile("file", "resume.pdf",
                MediaType.APPLICATION_PDF_VALUE, pdf));

        assertArrayEquals(pdf, storage.find(fileId));
        server.verify();
    }

    @Test
    void translatesMissingSupabaseObjectToFileNotFound() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ResumeStorageService storage = new ResumeStorageService(
                "supabase", SUPABASE_URL, SECRET_KEY, BUCKET,
                "target/test-resumes", builder);
        UUID fileId = UUID.randomUUID();

        server.expect(MockRestRequestMatchers.requestTo(
                        SUPABASE_URL + "/storage/v1/object/" + BUCKET + "/" + fileId + ".pdf"))
                .andRespond(MockRestResponseCreators.withResourceNotFound());

        assertThrows(NoSuchFileException.class, () -> storage.find(fileId));
        server.verify();
    }

    @Test
    void rejectsSupabaseConfigurationWithoutServerKey() {
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> new ResumeStorageService(
                        "supabase", SUPABASE_URL, "", BUCKET,
                        "target/test-resumes", RestClient.builder()));

        assertTrue(exception.getMessage().contains("SUPABASE_SECRET_KEY"));
    }
}
