package com.staffforge.storage;

import com.staffforge.profile.exception.InvalidFileException;
import com.staffforge.storage.exception.StorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class S3StorageServiceTest {

    @Mock
    private S3Client s3Client;

    private S3StorageService storageService;

    private final String bucketName = "staffforge-resumes";
    private final String endpoint = "http://localhost:9000";

    @BeforeEach
    void setUp() {
        storageService = new S3StorageService(s3Client, bucketName, endpoint);
    }

    @Test
    @DisplayName("Should successfully upload PDF resume and return full object URL")
    void shouldUploadResumeSuccessfully() {
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());

        byte[] pdfBytes = "%PDF-1.4 sample content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(pdfBytes);

        String resultUrl = storageService.uploadResume(1L, inputStream, pdfBytes.length, "application/pdf");

        assertNotNull(resultUrl);
        assertEquals("http://localhost:9000/staffforge-resumes/resumes/1/resume.pdf", resultUrl);
        verify(s3Client, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    @DisplayName("Should reject upload when content type is not application/pdf")
    void shouldRejectNonPdfUpload() {
        byte[] txtBytes = "plain text".getBytes();
        InputStream inputStream = new ByteArrayInputStream(txtBytes);

        assertThrows(InvalidFileException.class,
                () -> storageService.uploadResume(1L, inputStream, txtBytes.length, "text/plain"));
        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    @DisplayName("Should throw StorageException when S3 putObject fails")
    void shouldThrowStorageExceptionOnUploadFailure() {
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().message("S3 connection error").build());

        byte[] pdfBytes = "%PDF-1.4 sample content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(pdfBytes);

        assertThrows(StorageException.class,
                () -> storageService.uploadResume(1L, inputStream, pdfBytes.length, "application/pdf"));
    }

    @Test
    @DisplayName("Should retrieve resume stream from S3")
    void shouldGetResumeSuccessfully() {
        @SuppressWarnings("unchecked")
        ResponseInputStream<GetObjectResponse> mockStream = mock(ResponseInputStream.class);
        when(s3Client.getObject(any(GetObjectRequest.class))).thenReturn(mockStream);

        ResponseInputStream<GetObjectResponse> result = storageService.getResume("resumes/1/resume.pdf");

        assertNotNull(result);
        verify(s3Client, times(1)).getObject(any(GetObjectRequest.class));
    }

    @Test
    @DisplayName("Should return null when resume key not found in S3")
    void shouldReturnNullWhenKeyNotFound() {
        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("Key not found").build());

        ResponseInputStream<GetObjectResponse> result = storageService.getResume("resumes/1/resume.pdf");

        assertNull(result);
    }

    @Test
    @DisplayName("Should throw StorageException when S3 getObject fails with unexpected error")
    void shouldThrowStorageExceptionOnGetFailure() {
        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenThrow(S3Exception.builder().message("Access denied").build());

        assertThrows(StorageException.class,
                () -> storageService.getResume("resumes/1/resume.pdf"));
    }

    @Test
    @DisplayName("Should extract object key from resume URL")
    void shouldExtractObjectKeyCorrectly() {
        String url = "http://localhost:9000/staffforge-resumes/resumes/42/resume.pdf";
        String extractedKey = storageService.extractObjectKey(url, 42L);
        assertEquals("resumes/42/resume.pdf", extractedKey);

        String fallbackKey = storageService.extractObjectKey(null, 42L);
        assertEquals("resumes/42/resume.pdf", fallbackKey);
    }
}
