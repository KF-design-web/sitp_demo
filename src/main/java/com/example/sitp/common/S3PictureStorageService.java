package com.example.sitp.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.UUID;

@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
        name = "app.storage.enabled", havingValue = "true")
public class S3PictureStorageService implements PictureStorageService {

    private static final Logger log = LoggerFactory.getLogger(S3PictureStorageService.class);

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif");

    private final S3Client client;
    private final String endpoint;
    private final String bucket;
    private final String publicBaseUrl;

    @Autowired
    public S3PictureStorageService(StorageProperties properties) {
        this(properties, buildClient(properties));
    }

    S3PictureStorageService(StorageProperties properties, S3Client client) {
        this.client = client;
        this.bucket = requireConfigured(properties.getBucket(), "app.storage.bucket");
        requireConfigured(properties.getAccessKey(), "app.storage.access-key");
        requireConfigured(properties.getSecretKey(), "app.storage.secret-key");
        this.publicBaseUrl = trimTrailingSlash(properties.getPublicBaseUrl());
        this.endpoint = properties.getEndpoint();
        boolean bucketReady = ensureBucketExists();
        log.info("PICTURE STORAGE IS ON: bucket '{}' at {}{}", bucket, endpoint,
                bucketReady ? "" : " (unreachable at boot; uploads will answer 502 until it is back)");
    }

    @Override
    public String store(MultipartFile picture) {
        String objectPath = "pictures/" + UUID.randomUUID() + "." + extensionOf(picture.getContentType());
        try {
            client.putObject(b -> b.bucket(bucket).key(objectPath)
                            .contentType(picture.getContentType()),
                    RequestBody.fromBytes(picture.getBytes()));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The picture could not be read.");
        } catch (S3Exception | SdkClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Picture storage is unavailable.");
        }
        return publicBaseUrl + "/" + objectPath;
    }

    @Override
    public byte[] read(String objectPath) {
        String key = objectPath == null ? "" : objectPath.replaceFirst("^/+", "");
        if (!key.startsWith("pictures/")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such picture.");
        }
        try {
            return client.getObjectAsBytes(b -> b.bucket(bucket).key(key)).asByteArray();
        } catch (NoSuchKeyException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such picture.");
        } catch (S3Exception | SdkClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Picture storage is unavailable.");
        }
    }

    private static S3Client buildClient(StorageProperties properties) {
        requireConfigured(properties.getAccessKey(), "app.storage.access-key");
        requireConfigured(properties.getSecretKey(), "app.storage.secret-key");
        return S3Client.builder()
                .endpointOverride(URI.create(properties.getEndpoint()))
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.getAccessKey(), properties.getSecretKey())))
                .forcePathStyle(true)
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .build();
    }

    private boolean ensureBucketExists() {
        try {
            boolean exists = client.headBucket(b -> b.bucket(bucket)).sdkHttpResponse().isSuccessful();
            if (exists) {
                return true;
            }
        } catch (S3Exception e) {
            if (e.statusCode() != HttpStatus.NOT_FOUND.value()) {
                throw new IllegalStateException("Picture storage is unreachable at "
                        + endpoint + " (HTTP " + e.statusCode() + ").", e);
            }
        } catch (SdkClientException e) {
            log.warn("PICTURE STORAGE IS ON but unreachable at {}: {}. "
                    + "The app will start; uploads will answer 502 until it is back.",
                    endpoint, e.getMessage());
            return false;
        }
        try {
            client.createBucket(b -> b.bucket(bucket));
            return true;
        } catch (BucketAlreadyOwnedByYouException ignored) {
            return true;
        } catch (S3Exception e) {
            throw new IllegalStateException("Bucket '" + bucket + "' could not be created.", e);
        } catch (SdkClientException e) {
            log.warn("PICTURE STORAGE IS ON but unreachable at {}: {}. "
                    + "The app will start; uploads will answer 502 until it is back.",
                    endpoint, e.getMessage());
            return false;
        }
    }

    private String extensionOf(String contentType) {
        String extension = EXTENSIONS.get(contentType == null ? "" : contentType.toLowerCase());
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The picture type is not supported.");
        }
        return extension;
    }

    private static String trimTrailingSlash(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private static String requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(propertyName + " is required when app.storage.enabled=true.");
        }
        return value;
    }
}
