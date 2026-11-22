package com.example.sitp.media.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "The in-app address of an uploaded episode video.")
public record VideoResponse(
        @Schema(description = "Streaming URL served by this application, range requests supported.") String url) {
}
