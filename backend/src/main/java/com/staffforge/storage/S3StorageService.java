package com.staffforge.storage;

import com.staffforge.profile.exception.InvalidFileException;
import com.staffforge.storage.exception.StorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;

@Service
public class S3StorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);

    private final S3Client s3Client;
    private final String bucketName;
    private final String endpoint;

    public S3StorageService(
            S3Client s3Client,
            @Value("${cloud.aws.s3.bucket:staffforge-resumes}") String bucketName,
            @Value("${cloud.aws.s3.endpoint:http://localhost:9000}") String endpoint) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
        this.endpoint = endpoint != null ? endpoint.replaceAll("/+$", "") : "http://localhost:9000";
    }

    @Override
    public String uploadResume(Long userId, InputStream inputStream, long contentLength, String contentType) {
        if (contentType == null || !contentType.equalsIgnoreCase("application/pdf")) {
            throw new InvalidFileException("Only PDF files are allowed. Given content type: " + contentType);
        }

        String key = getResumeKey(userId);
        try {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(contentType)
                    .contentLength(contentLength)
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromInputStream(inputStream, contentLength));
            log.info("Successfully uploaded resume for userId={} with key={}", userId, key);
            return String.format("%s/%s/%s", endpoint, bucketName, key);
        } catch (InvalidFileException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to upload resume for userId={} to S3: {}", userId, e.getMessage(), e);
            throw new StorageException("Failed to upload resume to storage: " + e.getMessage(), e);
        }
    }

    @Override
    public ResponseInputStream<GetObjectResponse> getResume(String objectKey) {
        try {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .build();
            return s3Client.getObject(getRequest);
        } catch (NoSuchKeyException e) {
            log.warn("Resume object not found in S3 for key={}", objectKey);
            return null;
        } catch (Exception e) {
            log.error("Failed to fetch resume from S3 for key={}: {}", objectKey, e.getMessage(), e);
            throw new StorageException("Failed to retrieve resume from storage: " + e.getMessage(), e);
        }
    }

    @Override
    public String getResumeKey(Long userId) {
        return "resumes/" + userId + "/resume.pdf";
    }

    @Override
    public String extractObjectKey(String resumeUrl, Long userId) {
        if (resumeUrl == null || resumeUrl.isBlank()) {
            return getResumeKey(userId);
        }
        String prefix = bucketName + "/";
        int index = resumeUrl.indexOf(prefix);
        if (index != -1) {
            return resumeUrl.substring(index + prefix.length());
        }
        return getResumeKey(userId);
    }
}
