package com.example.sitp.common;

import org.springframework.web.multipart.MultipartFile;

public interface PictureStorageService {

    String store(MultipartFile picture);

    byte[] read(String objectPath);
}
