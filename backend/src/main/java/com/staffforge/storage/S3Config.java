package com.staffforge.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

import java.net.URI;

@Configuration
public class S3Config {

    private static final Logger log = LoggerFactory.getLogger(S3Config.class);

    @Value("${cloud.aws.s3.endpoint:http://localhost:9000}")
    private String endpoint;

    @Value("${cloud.aws.s3.region:us-east-1}")
    private String region;

    @Value("${cloud.aws.credentials.access-key:minioadmin}")
    private String accessKey;

    @Value("${cloud.aws.credentials.secret-key:minioadmin_password}")
    private String secretKey;

    @Value("${cloud.aws.s3.bucket:staffforge-resumes}")
    private String bucketName;

    @Bean
    public S3Client s3Client() {
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)
                ))
                .forcePathStyle(true)
                .build();
    }

    @Bean
    public ApplicationRunner bucketInitializer(S3Client s3Client) {
        return args -> {
            try {
                s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
                log.info("S3 bucket '{}' already exists.", bucketName);
            } catch (NoSuchBucketException e) {
                log.info("S3 bucket '{}' does not exist. Creating it...", bucketName);
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
                log.info("S3 bucket '{}' created successfully.", bucketName);
            } catch (Exception e) {
                log.warn("Could not check/create S3 bucket '{}' during startup (MinIO may be offline or uninitialized): {}",
                        bucketName, e.getMessage());
            }
        };
    }
}
