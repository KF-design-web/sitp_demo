package com.example.sitp.media.controller;

import com.example.sitp.media.dto.PictureResponse;
import com.example.sitp.media.service.PictureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/media")
@Tag(name = "Media", description = "Picture uploads for avatars and course thumbnails.")
public class PictureController {

    private static final Map<String, MediaType> TYPES = Map.of(
            "jpg", MediaType.IMAGE_JPEG,
            "png", MediaType.IMAGE_PNG,
            "webp", MediaType.parseMediaType("image/webp"),
            "gif", MediaType.IMAGE_GIF);

    private final PictureService pictureService;

    public PictureController(PictureService pictureService) {
        this.pictureService = pictureService;
    }

    @Operation(summary = "Upload a picture (any authenticated member).")
    @PostMapping(value = "/pictures", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PictureResponse> upload(
            @RequestParam(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pictureService.store(file));
    }

    @Operation(summary = "Read a stored picture back (public: thumbnails show to logged-out visitors).")
    @GetMapping("/pictures/{*objectPath}")
    public ResponseEntity<byte[]> read(@PathVariable String objectPath) {
        byte[] picture = pictureService.read(objectPath);
        return ResponseEntity.ok()
                .contentType(typeOf(objectPath))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(picture);
    }

    private MediaType typeOf(String objectPath) {
        int dot = objectPath == null ? -1 : objectPath.lastIndexOf('.');
        String extension = dot < 0 ? "" : objectPath.substring(dot + 1).toLowerCase();
        return TYPES.getOrDefault(extension, MediaType.APPLICATION_OCTET_STREAM);
    }
}
