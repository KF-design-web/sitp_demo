package com.example.sitp.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "One private learner note on an episode.")
public class NoteRequest {

    @Schema(description = "What the learner wants to remember.")
    @NotBlank(message = "Note text is required.")
    @Size(max = 2000, message = "A note is at most 2000 characters.")
    private String body;

    @Schema(description = "The video position in whole seconds when the note was taken.")
    @Min(value = 0, message = "The timestamp cannot be negative.")
    private Integer timestampSeconds;
}
