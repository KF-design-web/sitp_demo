package com.example.sitp.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateProfileRequest {

    @NotBlank
    @Size(min = 3, max = 30)
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$")
    private String username;

    private String profilePictureUrl;

    @Size(max = 1000, message = "Bio is at most 1000 characters.")
    private String bio;

    public void setUsername(String username) {
        this.username = username == null ? null : username.trim().toLowerCase();
    }

    public void setBio(String bio) {
        this.bio = bio == null || bio.isBlank() ? null : bio.trim();
    }
}
