package com.example.ssechat.service;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class RustFsStorageService implements FileStorageService {

    private final MinioClient rustFsClient;

    @Value("${rustfs.endpoint}")
    private String endpoint;

    @Value("${rustfs.bucket-name}")
    private String bucketName;

    @PostConstruct
    public void init() {
        try {
            boolean exists = rustFsClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!exists) {
                rustFsClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                // 设置公开读策略，让图片URL可直接访问
                String policy = """
                        {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},"Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}
                        """.formatted(bucketName);
                rustFsClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                        .bucket(bucketName).config(policy).build());
                log.info("Created bucket: {}", bucketName);
            }
        } catch (Exception e) {
            log.warn("RustFS init failed: {}", e.getMessage());
        }
    }

    @Override
    public String upload(String storageKey, InputStream content, long size, String contentType) {
        try {
            rustFsClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(storageKey)
                    .stream(content, size, -1)
                    .contentType(contentType)
                    .build());
            return endpoint.replaceAll("/$", "") + "/" + bucketName + "/" + storageKey;
        } catch (Exception e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            rustFsClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucketName)
                    .object(storageKey)
                    .build());
        } catch (Exception e) {
            log.error("删除文件失败: {}", storageKey, e);
        }
    }
}
