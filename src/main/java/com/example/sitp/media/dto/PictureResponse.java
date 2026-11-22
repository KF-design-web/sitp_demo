package com.example.sitp.media.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "The public URL of an uploaded picture.")
public record PictureResponse(
        @Schema(description = "Pull-zone URL of the stored picture.") String url) {
}
