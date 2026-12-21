package com.streamforge.catalog.artwork;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/** Only active when streamforge.artwork.enabled=true, so the catalog runs fine without AWS access. */
@Configuration
@ConditionalOnProperty(name = "streamforge.artwork.enabled", havingValue = "true")
public class ArtworkConfig {

    /** Credentials come from the standard AWS provider chain (environment, profile, or an IAM role in EKS). */
    @Bean(destroyMethod = "close")
    S3Client s3Client(@Value("${streamforge.artwork.region}") String region,
                      @Value("${streamforge.artwork.endpoint:}") String endpoint) {
        S3ClientBuilder builder = S3Client.builder().region(Region.of(region));
        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint)).forcePathStyle(true);
        }
        return builder.build();
    }

    /** The URL a browser will use can differ from the one the service uses (e.g. localhost vs the minio container). */
    @Bean(destroyMethod = "close")
    S3Presigner s3Presigner(@Value("${streamforge.artwork.region}") String region,
                            @Value("${streamforge.artwork.endpoint:}") String endpoint,
                            @Value("${streamforge.artwork.presign-endpoint:}") String presignEndpoint) {
        String publicEndpoint = presignEndpoint.isBlank() ? endpoint : presignEndpoint;
        S3Presigner.Builder builder = S3Presigner.builder().region(Region.of(region));
        if (!publicEndpoint.isBlank()) {
            builder.endpointOverride(URI.create(publicEndpoint))
                    .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }
        return builder.build();
    }

    @Bean
    ArtworkStorage artworkStorage(S3Client s3, S3Presigner presigner,
                                  @Value("${streamforge.artwork.bucket}") String bucket,
                                  @Value("${streamforge.artwork.create-bucket:false}") boolean createBucket) {
        return new S3ArtworkStorage(s3, presigner, bucket, createBucket);
    }
}
