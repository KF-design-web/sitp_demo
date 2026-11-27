package com.example.sitp.user.controller;

import com.example.sitp.user.dto.PublicTrainerResponse;
import com.example.sitp.user.service.PublicTrainerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trainers")
@Tag(name = "Instructors", description = "Public instructor profiles - no email, no earnings, no enrolments.")
public class PublicTrainerController {

    private final PublicTrainerService publicTrainerService;

    public PublicTrainerController(PublicTrainerService publicTrainerService) {
        this.publicTrainerService = publicTrainerService;
    }

    @Operation(summary = "One trainer's public profile with their published courses")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Name, photo, bio and published courses."),
            @ApiResponse(responseCode = "404", description = "No enabled trainer carries this number.")
    })
    @GetMapping("/{id}")
    public PublicTrainerResponse profile(@PathVariable Long id) {
        return publicTrainerService.profile(id);
    }
}
