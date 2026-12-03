package com.example.sitp.exam.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ExamOptionRequest {

    private String text;

    private Boolean correct;
}
