package com.example.sitp.quiz.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class QuizRequest {

    private String title;

    private Integer passPercent;

    private List<QuestionRequest> questions = new ArrayList<>();
}
