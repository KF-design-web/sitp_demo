package com.example.sitp.media.service;

import com.example.sitp.media.dto.PictureResponse;
import org.springframework.web.multipart.MultipartFile;

public interface PictureService {

    PictureResponse store(MultipartFile picture);
    byte[] read(String objectPath);
}
