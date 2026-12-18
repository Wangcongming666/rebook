package com.rednote.infrastructure.storage;

import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.port.InfrastructurePorts.MediaStoragePort;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import io.minio.MinioClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Slf4j
@Component
public class MinioMediaStorageAdapter implements MediaStoragePort {

    private final MinioClient minioClient;
    private final String bucket;
    private final String publicUrl;

    public MinioMediaStorageAdapter(
            @Value("${rednote.minio.endpoint}") String endpoint,
            @Value("${rednote.minio.public-url}") String publicUrl,
            @Value("${rednote.minio.access-key}") String accessKey,
            @Value("${rednote.minio.secret-key}") String secretKey,
            @Value("${rednote.minio.bucket}") String bucket) {
        this.minioClient = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.bucket = bucket;
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    @Override
    public String upload(String objectName, InputStream inputStream, long size, String contentType) {
        try {
            ensureBucket();
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(inputStream, size, -1)
                    .contentType(contentType)
                    .build());
            return publicUrl + "/" + bucket + "/" + objectName;
        } catch (Exception e) {
            log.error("MinIO 上传对象失败 objectName={}", objectName, e);
            throw new BizException(ErrorCode.INTERNAL_ERROR, "图片上传至对象存储失败");
        }
    }

    private void ensureBucket() throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            String policy = """
                    {
                      "Version": "2012-10-17",
                      "Statement": [{
                        "Effect": "Allow",
                        "Principal": {"AWS": ["*"]},
                        "Action": ["s3:GetObject"],
                        "Resource": ["arn:aws:s3:::%s/*"]
                      }]
                    }
                    """.formatted(bucket);
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
        }
    }
}
