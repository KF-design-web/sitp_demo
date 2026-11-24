package com.example.sitp.course;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public final class VideoLink {

    private VideoLink() {
    }

    public static boolean isSupported(String raw) {
        if (raw == null || raw.isBlank()) {
            return true;
        }
        String value = raw.trim();
        if (value.contains("<") || value.contains(">")) {
            return false;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            return false;
        }
        try {
            URI uri = new URI(value);
            return uri.getHost() != null && !uri.getHost().isBlank();
        } catch (URISyntaxException ex) {
            return false;
        }
    }
}
