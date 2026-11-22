package com.example.sitp.media.controller;

import com.example.sitp.common.VideoStorageService.VideoRead;
import com.example.sitp.media.dto.VideoResponse;
import com.example.sitp.media.service.VideoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/media")
@Tag(name = "Media", description = "Picture and episode-video storage.")
public class VideoController {

    private static final Map<String, MediaType> TYPES = Map.of(
            "mp4", MediaType.parseMediaType("video/mp4"),
            "webm", MediaType.parseMediaType("video/webm"),
            "ogg", MediaType.parseMediaType("video/ogg"),
            "mov", MediaType.parseMediaType("video/quicktime"));

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @Operation(summary = "Upload an episode video (any authenticated member).")
    @PostMapping(value = "/videos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VideoResponse> upload(
            @RequestParam(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(videoService.store(file));
    }

    @Operation(summary = "Play a stored episode video (public, range-capable).")
    @GetMapping("/videos/{*objectPath}")
    public ResponseEntity<StreamingResponseBody> read(
            @PathVariable String objectPath,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String range) {
        VideoRead read = videoService.open(objectPath, range);
        ResponseEntity.BodyBuilder builder = ResponseEntity
                .status(read.partial() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(typeOf(objectPath))
                .contentLength(read.length())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic());
        if (read.partial()) {
            builder.header(HttpHeaders.CONTENT_RANGE,
                    "bytes " + read.start() + "-" + read.end() + "/" + read.total());
        }
        return builder.body(out -> {
            try (var stream = read.stream()) {
                stream.transferTo(out);
            }
        });
    }

    private MediaType typeOf(String objectPath) {
        int dot = objectPath == null ? -1 : objectPath.lastIndexOf('.');
        String extension = dot < 0 ? "" : objectPath.substring(dot + 1).toLowerCase();
        return TYPES.getOrDefault(extension, MediaType.APPLICATION_OCTET_STREAM);
    }
}
