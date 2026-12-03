package com.example.sitp.exam.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ExamAnswerRequest {

    private Long questionId;

    private List<Long> optionIds = new ArrayList<>();
}
