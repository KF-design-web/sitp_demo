package com.example.sitp.user.dto;

import com.example.sitp.course.dto.CourseResponse;
import com.example.sitp.user.model.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@Schema(description = "The public face of a trainer: name, photo, bio and published courses only - never email, earnings or enrolments.")
public class PublicTrainerResponse {

    @Schema(description = "The trainer's number.")
    private final Long id;

    @Schema(description = "First name.")
    private final String firstName;

    @Schema(description = "Last name.")
    private final String lastName;

    @Schema(description = "The photo link, when the trainer uploaded one.")
    private final String profilePictureUrl;

    @Schema(description = "The trainer's short self-description, when written.")
    private final String bio;

    @Schema(description = "Published (APPROVED) courses only, in catalog order.")
    private final List<CourseResponse> courses;

    public static PublicTrainerResponse from(User trainer, List<CourseResponse> courses) {
        return PublicTrainerResponse.builder()
                .id(trainer.getId())
                .firstName(trainer.getFirstName())
                .lastName(trainer.getLastName())
                .profilePictureUrl(trainer.getProfilePictureUrl())
                .bio(trainer.getBio())
                .courses(courses)
                .build();
    }
}
