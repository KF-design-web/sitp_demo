package com.example.sitp.media.service.impl;

import com.example.sitp.media.service.VideoService;
import com.example.sitp.common.VideoStorageService;
import com.example.sitp.media.dto.VideoResponse;
import com.example.sitp.media.exception.InvalidVideoException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@Service
public class VideoServiceImpl implements VideoService {

    private static final long MAX_BYTES = 200L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "video/mp4",
            "video/webm",
            "video/ogg",
            "video/quicktime");

    private final VideoStorageService videoStorageService;

    public VideoServiceImpl(VideoStorageService videoStorageService) {
        this.videoStorageService = videoStorageService;
    }

    public VideoResponse store(MultipartFile video) {
        if (video == null || video.isEmpty()) {
            throw new InvalidVideoException();
        }
        String contentType = video.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new InvalidVideoException();
        }
        if (video.getSize() > MAX_BYTES) {
            throw new InvalidVideoException();
        }
        return new VideoResponse(videoStorageService.store(video));
    }

    public VideoStorageService.VideoRead open(String objectPath, String rangeHeader) {
        return videoStorageService.open(objectPath, rangeHeader);
    }
}
