package com.example.sitp.quiz.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class QuestionRequest {

    private String prompt;

    private String type;

    private List<OptionRequest> options = new ArrayList<>();
}
