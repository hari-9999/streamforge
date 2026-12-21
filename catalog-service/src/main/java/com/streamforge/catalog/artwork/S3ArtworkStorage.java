package com.streamforge.catalog.artwork;

import java.time.Duration;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

public class S3ArtworkStorage implements ArtworkStorage {
    private final S3Client s3;
    private final S3Presigner presigner;
    private final String bucket;

    public S3ArtworkStorage(S3Client s3, S3Presigner presigner, String bucket, boolean createBucketIfMissing) {
        this.s3 = s3;
        this.presigner = presigner;
        this.bucket = bucket;
        if (createBucketIfMissing) {
            ensureBucket();
        }
    }

    /** Convenience for local development. In production the bucket is created by infrastructure code. */
    private void ensureBucket() {
        try {
            s3.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (NoSuchBucketException e) {
            s3.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
        }
    }

    @Override
    public void store(String key, byte[] data, String contentType) {
        s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
                RequestBody.fromBytes(data));
    }

    @Override
    public String presignedGetUrl(String key, Duration validFor) {
        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(validFor)
                .getObjectRequest(get -> get.bucket(bucket).key(key))
                .build();
        return presigner.presignGetObject(request).url().toString();
    }
}
