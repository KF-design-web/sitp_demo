package com.example.sitp.exam.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ExamQuestionRequest {

    private String prompt;

    private String type;

    private List<ExamOptionRequest> options = new ArrayList<>();
}
