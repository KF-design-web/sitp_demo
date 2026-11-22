package com.example.sitp.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "A reviewer's refusal: the reason is required and is shown to the course's trainer.")
public class RejectCourseRequest {

    @NotBlank(message = "A rejection reason is required.")
    private String reason;

}
