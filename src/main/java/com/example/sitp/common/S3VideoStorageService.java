package com.example.sitp.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Map;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.enabled", havingValue = "true")
public class S3VideoStorageService implements VideoStorageService {

    private static final Logger log = LoggerFactory.getLogger(S3VideoStorageService.class);

    private static final Map<String, String> EXTENSIONS = Map.of(
            "video/mp4", "mp4",
            "video/webm", "webm",
            "video/ogg", "ogg",
            "video/quicktime", "mov");

    private final S3Client client;
    private final String bucket;

    @Autowired
    public S3VideoStorageService(StorageProperties properties) {
        this(properties, buildClient(properties));
    }

    S3VideoStorageService(StorageProperties properties, S3Client client) {
        this.client = client;
        this.bucket = properties.getBucket();
        log.info("VIDEO STORAGE IS ON: bucket '{}'", bucket);
    }

    @Override
    public String store(MultipartFile video) {
        String objectPath = "videos/" + UUID.randomUUID() + "." + extensionOf(video.getContentType());
        try {
            client.putObject(b -> b.bucket(bucket).key(objectPath)
                            .contentType(video.getContentType()),
                    RequestBody.fromBytes(video.getBytes()));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The video could not be read.");
        } catch (S3Exception | SdkClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Video storage is unavailable.");
        }
        return "/api/media/videos/" + objectPath;
    }

    @Override
    public VideoRead open(String objectPath, String rangeHeader) {
        String key = objectPath == null ? "" : objectPath.replaceFirst("^/+", "");
        if (!key.startsWith("videos/")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such video.");
        }
        try {
            HeadObjectResponse head = client.headObject(b -> b.bucket(bucket).key(key));
            long total = head.contentLength();
            if (total <= 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such video.");
            }

            long start = 0;
            long end = total - 1;
            boolean partial = false;
            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                String spec = rangeHeader.substring(6).split(",")[0].trim();
                int dash = spec.indexOf('-');
                if (dash >= 0) {
                    String from = spec.substring(0, dash);
                    String to = spec.substring(dash + 1);
                    if (from.isEmpty() && !to.isEmpty()) {
                        long suffix = Long.parseLong(to);
                        start = Math.max(0, total - suffix);
                    } else if (!from.isEmpty()) {
                        start = Long.parseLong(from);
                        if (!to.isEmpty()) {
                            end = Math.min(total - 1, Long.parseLong(to));
                        }
                    }
                    if (start > end || start >= total) {
                        start = 0;
                        end = total - 1;
                    } else {
                        partial = true;
                    }
                }
            }

            GetObjectRequest.Builder request = GetObjectRequest.builder().bucket(bucket).key(key);
            if (partial) {
                request.range("bytes=" + start + "-" + end);
            }
            InputStream stream = client.getObject(request.build());
            return new VideoRead(total, start, end, partial, stream);
        } catch (NoSuchKeyException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such video.");
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The range is not readable.");
        } catch (S3Exception e) {
            throw new ResponseStatusException(
                    e.statusCode() == HttpStatus.NOT_FOUND.value() ? HttpStatus.NOT_FOUND : HttpStatus.BAD_GATEWAY,
                    e.statusCode() == HttpStatus.NOT_FOUND.value() ? "No such video." : "Video storage is unavailable.");
        } catch (SdkClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Video storage is unavailable.");
        }
    }

    private static S3Client buildClient(StorageProperties properties) {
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

    private String extensionOf(String contentType) {
        String extension = EXTENSIONS.get(contentType == null ? "" : contentType.toLowerCase());
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The video type is not supported.");
        }
        return extension;
    }
}
