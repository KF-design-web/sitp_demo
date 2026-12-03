package com.example.sitp.coding.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CodingExerciseRequest {

    private String title;

    private String prompt;

    private String language;

    private String starterCode;

    private String expectedOutput;

    private String solutionCode;
}
