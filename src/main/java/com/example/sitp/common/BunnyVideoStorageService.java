package com.example.sitp.common;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;

@Service
@ConditionalOnProperty(name = "app.bunny.enabled", havingValue = "true")
public class BunnyVideoStorageService implements VideoStorageService {

    private static final String EMBED_HOST_SUFFIX = "mediadelivery.net";
    private static final String EMBED_PATH_MARKER = "/embed/";

    private final BunnyProperties properties;
    private final Clock clock;

    @Autowired
    public BunnyVideoStorageService(BunnyProperties properties) {
        this(properties, Clock.systemUTC());
    }

    BunnyVideoStorageService(BunnyProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        requireConfigured(properties.getStreamLibraryId(), "app.bunny.stream-library-id");
        requireConfigured(properties.getStreamTokenKey(), "app.bunny.stream-token-key");
        Duration ttl = properties.getTokenTtl();
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalStateException("app.bunny.token-ttl must be a positive duration.");
        }
    }

    @Override
    public String resolvePlayableUrl(String reference) {
        if (reference == null || reference.isBlank()) {
            return reference;
        }
        if (!isBunnyEmbed(reference)) {
            return reference;
        }
        String videoId = videoIdOf(reference);
        if (videoId == null) {
            return reference;
        }
        long expires = clock.instant().plus(properties.getTokenTtl()).getEpochSecond();
        return withSignature(reference, sign(videoId, expires), expires);
    }

    private String sign(String videoId, long expires) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    (properties.getStreamTokenKey() + videoId + expires).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable.", e);
        }
    }

    private boolean isBunnyEmbed(String reference) {
        try {
            URI uri = new URI(reference);
            String host = uri.getHost();
            String path = uri.getPath();
            return host != null
                    && host.endsWith(EMBED_HOST_SUFFIX)
                    && path != null
                    && path.contains(EMBED_PATH_MARKER);
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private String videoIdOf(String reference) {
        try {
            String path = new URI(reference).getPath();
            if (path == null) {
                return null;
            }
            String[] segments = path.split("/");
            for (int i = segments.length - 1; i >= 0; i--) {
                if (!segments[i].isBlank()) {
                    return segments[i];
                }
            }
        } catch (URISyntaxException e) {
            return null;
        }
        return null;
    }

    private String withSignature(String reference, String token, long expires) {
        String withoutFragment = reference.split("#", 2)[0];
        int queryStart = withoutFragment.indexOf('?');
        String base = queryStart >= 0 ? withoutFragment.substring(0, queryStart) : withoutFragment;

        StringBuilder query = new StringBuilder();
        if (queryStart >= 0) {
            for (String pair : withoutFragment.substring(queryStart + 1).split("&")) {
                if (pair.isBlank()) {
                    continue;
                }
                String name = pair.split("=", 2)[0];
                if (name.equals("token") || name.equals("expires")) {
                    continue;
                }
                if (query.length() > 0) {
                    query.append('&');
                }
                query.append(pair);
            }
        }
        if (query.length() > 0) {
            query.append('&');
        }
        query.append("token=").append(token).append("&expires=").append(expires);
        return base + "?" + query;
    }

    private void requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(propertyName + " is required when app.bunny.enabled=true.");
        }
    }
}
