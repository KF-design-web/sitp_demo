package com.example.sitp.media.service.impl;

import com.example.sitp.media.service.PictureService;
import com.example.sitp.common.PictureStorageService;
import com.example.sitp.media.dto.PictureResponse;
import com.example.sitp.media.exception.InvalidPictureException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@Service
public class PictureServiceImpl implements PictureService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif");

    private final PictureStorageService pictureStorageService;

    public PictureServiceImpl(PictureStorageService pictureStorageService) {
        this.pictureStorageService = pictureStorageService;
    }

    public PictureResponse store(MultipartFile picture) {
        if (picture == null || picture.isEmpty()) {
            throw new InvalidPictureException();
        }
        String contentType = picture.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new InvalidPictureException();
        }
        if (picture.getSize() > MAX_BYTES) {
            throw new InvalidPictureException();
        }
        return new PictureResponse(pictureStorageService.store(picture));
    }

    public byte[] read(String objectPath) {
        return pictureStorageService.read(objectPath);
    }
}
