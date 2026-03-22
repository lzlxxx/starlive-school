package com.starlive.org.config;

import lombok.Data;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Data
@Component
public class MinioConfigInfo {
    @Value(("${minio.endpoint}"))
    private String endpoint;
    @Value(("${minio.accessKey}"))
    private String accessKey;
    @Value(("${minio.secretKey}"))
    private String secretKey;
    @Value(("${minio.bucketName}"))
    private String bucket;
    @Value("${minio.coverBucketName}")
    private String coverBucket;
    @Value(("${minio.expiry}"))
    private Integer expiry;
    @Value(("${minio.breakpointTime}"))
    private Integer breakpointTime;
}
