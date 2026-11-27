package com.example.sitp.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "The form a Boss posts to create or rename a category.")
public class CategoryRequest {

    @Schema(description = "The display name, e.g. \"Logistics\".")
    @NotBlank(message = "Name is required.")
    @Size(max = 80, message = "Name is at most 80 characters.")
    private String name;

    @Schema(description = "The French display name, when it differs (optional).")
    @Size(max = 80, message = "French name is at most 80 characters.")
    private String nameFr;

    public void setName(String name) {
        this.name = name == null ? null : name.trim();
    }

    public void setNameFr(String nameFr) {
        this.nameFr = nameFr == null || nameFr.isBlank() ? null : nameFr.trim();
    }
}
