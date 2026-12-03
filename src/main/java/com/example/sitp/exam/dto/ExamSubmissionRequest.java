package com.example.sitp.exam.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ExamSubmissionRequest {

    private List<ExamAnswerRequest> answers = new ArrayList<>();
}
