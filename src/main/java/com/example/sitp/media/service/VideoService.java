package com.example.sitp.media.service;

import com.example.sitp.common.VideoStorageService;
import com.example.sitp.media.dto.VideoResponse;
import org.springframework.web.multipart.MultipartFile;

public interface VideoService {

    VideoResponse store(MultipartFile video);
    VideoStorageService.VideoRead open(String objectPath, String rangeHeader);
}
