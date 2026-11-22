package com.example.sitp.common;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface VideoStorageService {

    String store(MultipartFile video);

    VideoRead open(String objectPath, String rangeHeader);

    record VideoRead(long total, long start, long end, boolean partial, InputStream stream) {

        public long length() {
            return end - start + 1;
        }
    }
}
