package com.example.sitp.common;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "app.storage.enabled", havingValue = "false", matchIfMissing = true)
public class UnavailablePictureStorageService implements PictureStorageService {

    @Override
    public String store(MultipartFile picture) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Picture upload is not configured.");
    }

    @Override
    public byte[] read(String objectPath) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such picture.");
    }
}
