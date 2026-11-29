package com.staffforge.storage;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.InputStream;

public interface StorageService {
    String uploadResume(Long userId, InputStream inputStream, long contentLength, String contentType);
    ResponseInputStream<GetObjectResponse> getResume(String objectKey);
    String getResumeKey(Long userId);
    String extractObjectKey(String resumeUrl, Long userId);
}
