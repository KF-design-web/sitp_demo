package com.example.sitp.common;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "app.storage.enabled", havingValue = "false", matchIfMissing = true)
public class UnavailableVideoStorageService implements VideoStorageService {

    @Override
    public String store(MultipartFile video) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Video upload is not configured.");
    }

    @Override
    public VideoRead open(String objectPath, String rangeHeader) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such video.");
    }
}
