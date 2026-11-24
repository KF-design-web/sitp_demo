package com.example.sitp.payment.service;

import com.example.sitp.common.StorageProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Component
public class ReceiptFileStore {

    private final Path receiptsDir;
    private final S3Client s3Client;
    private final String bucket;

    @Autowired
    public ReceiptFileStore(@Value("${app.receipts.dir:./receipts}") String receiptsDir,
                            StorageProperties storageProperties) {
        this(Path.of(receiptsDir).toAbsolutePath().normalize(),
                storageProperties.isEnabled() ? buildClient(storageProperties) : null,
                storageProperties.getBucket());
    }

    ReceiptFileStore(Path receiptsDir, S3Client s3Client, String bucket) {
        this.receiptsDir = receiptsDir;
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    public String save(MultipartFile receipt) {
        String original = Optional.ofNullable(receipt.getOriginalFilename()).orElse("receipt");
        String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String key = "receipts/" + UUID.randomUUID() + "-" + safeName;

        if (s3Client != null) {
            try {
                s3Client.putObject(b -> b.bucket(bucket).key(key)
                                .contentType(contentTypeOf(receipt, safeName)),
                        RequestBody.fromBytes(receipt.getBytes()));
            } catch (IOException e) {
                throw new IllegalStateException("The receipt could not be read.", e);
            } catch (S3Exception | SdkClientException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Receipt storage is unavailable.");
            }
            return key;
        }

        try {
            Files.createDirectories(receiptsDir);
            receipt.transferTo(receiptsDir.resolve(Path.of(key).getFileName().toString()).toFile());
            return key;
        } catch (IOException e) {
            throw new IllegalStateException("The receipt could not be stored.", e);
        }
    }

    public StoredReceipt open(String reference) {
        String key = normalize(reference);

        Path legacyFile = receiptsDir.resolve(Path.of(key).getFileName().toString());
        if (Files.exists(legacyFile)) {
            return new StoredReceipt(new FileSystemResource(legacyFile), probeContentType(legacyFile));
        }

        if (s3Client != null) {
            try {
                ResponseBytes<GetObjectResponse> object = s3Client.getObjectAsBytes(
                        b -> b.bucket(bucket).key(key));
                String contentType = object.response().contentType();
                return new StoredReceipt(new ByteArrayResource(object.asByteArray()),
                        contentType == null || contentType.isBlank()
                                ? contentTypeFromName(key)
                                : contentType);
            } catch (NoSuchKeyException e) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The receipt file is missing.");
            } catch (S3Exception | SdkClientException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Receipt storage is unavailable.");
            }
        }

        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The receipt file is missing.");
    }

    private static String normalize(String reference) {
        String key = reference == null ? "" : reference.trim().replaceFirst("^/+", "");
        return key.isEmpty() ? "receipts/missing" : key;
    }

    private static String contentTypeOf(MultipartFile receipt, String safeName) {
        String contentType = receipt.getContentType();
        return contentType == null || contentType.isBlank()
                ? contentTypeFromName(safeName)
                : contentType;
    }

    private static String probeContentType(Path file) {
        try {
            return Optional.ofNullable(Files.probeContentType(file)).orElse("application/octet-stream");
        } catch (IOException e) {
            return "application/octet-stream";
        }
    }

    private static String contentTypeFromName(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".pdf")) {
            return "application/pdf";
        }
        return "application/octet-stream";
    }

    private static S3Client buildClient(StorageProperties properties) {
        requireConfigured(properties.getAccessKey(), "app.storage.access-key");
        requireConfigured(properties.getSecretKey(), "app.storage.secret-key");
        requireConfigured(properties.getBucket(), "app.storage.bucket");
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

    private static String requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(propertyName + " is required when app.storage.enabled=true.");
        }
        return value;
    }

    public record StoredReceipt(Resource resource, String contentType) {
    }
}
